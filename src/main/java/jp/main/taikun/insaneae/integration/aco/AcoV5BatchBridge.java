package jp.main.taikun.insaneae.integration.aco;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import jp.main.taikun.insaneae.provider.AcoProcessingBatch;
import jp.main.taikun.insaneae.provider.AcoProcessingBatch.Payload;
import org.slf4j.LoggerFactory;

/** Registers an ACO v5 proxy without linking InsaneAE to any ACO classes. */
final class AcoV5BatchBridge implements InvocationHandler {
    private final Wire wire;
    private final Target target;

    private AcoV5BatchBridge(Wire wire, Target target) {
        this.wire = wire;
        this.target = target;
    }

    static boolean register() {
        if (!AcoV5Bridge.isAvailable()) {
            return false;
        }
        try {
            ClassLoader loader = AcoV5BatchBridge.class.getClassLoader();
            Class<?> api = Class.forName(AcoClassNames.ACO_V5_API, false, loader);
            Class<?> spi = Class.forName(AcoClassNames.ACO_V5_BATCH_TARGET, false, loader);
            register(api, spi, new ProcessingTarget());
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            LoggerFactory.getLogger("InsaneAE").warn("InsaneAE: failed to register ACO v5 batch target", failure);
            return false;
        }
    }

    static void register(Class<?> api, Class<?> spi, Target target) throws ReflectiveOperationException {
        Wire wire = Wire.bind(spi);
        Object adapter = Proxy.newProxyInstance(spi.getClassLoader(), new Class<?>[]{spi},
                new AcoV5BatchBridge(wire, target));
        api.getMethod("registerBatchTarget", spi).invoke(null, adapter);
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        return switch (method.getName()) {
            case "id", "toString" -> "insaneae:processing_bulk";
            case "priority" -> 0;
            case "accountingMode" -> wire.perLogicalExecution();
            case "resolveProviderOwnedTarget" -> target.owns(args[0]) ? Optional.of(args[0]) : Optional.empty();
            case "supports" -> args[0] == args[2] && target.supports(args[0], args[1]);
            case "limitExecutions" -> limit(wire.read(args[0]));
            case "prepare" -> prepare(wire.read(args[0]));
            case "commit" -> commit(wire.read(args[0]), args[1]);
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            default -> InvocationHandler.invokeDefault(proxy, method, args);
        };
    }

    private BigInteger limit(Request request) {
        if (!request.targetsProvider()) {
            return BigInteger.ZERO;
        }
        long offered = request.offered().min(BigInteger.valueOf(Long.MAX_VALUE)).longValueExact();
        return BigInteger.valueOf(Math.max(0, Math.min(offered,
                target.capacity(request.provider(), request.pattern(), offered))));
    }

    private Optional<Object> prepare(Request request) throws ReflectiveOperationException {
        if (!request.targetsProvider() || request.offered().compareTo(BigInteger.valueOf(Long.MAX_VALUE)) > 0) {
            return Optional.empty();
        }
        Payload payload = target.prepare(request.provider(), request.pattern(), request.offered().longValueExact());
        if (payload == null) {
            return Optional.empty();
        }
        String digest = "insaneae:processing_bulk/" + request.id() + "/" + request.offered();
        Prepared data = new Prepared(request, digest, payload);
        return Optional.of(wire.preparation().newInstance(request.id(), request.offered(), digest,
                payload.inputs(), payload.outputs(), data));
    }

    private Object commit(Request request, Object preparation) throws ReflectiveOperationException {
        String digest = (String) wire.payloadDigest().invoke(preparation);
        if (!(wire.adapterData().invoke(preparation) instanceof Prepared data)
                || !data.request.equals(request) || !data.digest.equals(digest)
                || !request.id().equals(wire.preparedId().invoke(preparation))
                || !request.offered().equals(wire.accepted().invoke(preparation))) {
            return wire.receipt().newInstance(request.id(), digest, wire.cancelled(), Map.of(), "preparation mismatch");
        }
        if (data.receipt != null) {
            return data.receipt;
        }
        // Construct both receipts before entering the provider. No reflection should follow the commit.
        Object delivered = wire.receipt().newInstance(request.id(), digest, wire.delivered(), Map.of(), "");
        Object refused = wire.receipt().newInstance(request.id(), digest, wire.cancelled(), Map.of(),
                "provider can no longer take the whole batch");
        data.receipt = target.commit(request.provider(), request.pattern(), request.offered().longValueExact(),
                data.payload) ? delivered : refused;
        return data.receipt;
    }

    interface Target {
        boolean owns(Object provider);
        boolean supports(Object provider, Object pattern);
        long capacity(Object provider, Object pattern, long offered);
        Payload prepare(Object provider, Object pattern, long offered);
        boolean commit(Object provider, Object pattern, long offered, Payload payload);
    }

    private static final class ProcessingTarget implements Target {
        public boolean owns(Object provider) {
            return AcoProcessingBatch.owns(provider);
        }

        public boolean supports(Object provider, Object pattern) {
            return AcoProcessingBatch.supports(provider, pattern);
        }

        public long capacity(Object provider, Object pattern, long offered) {
            return AcoProcessingBatch.capacity(provider, pattern, offered);
        }

        public Payload prepare(Object provider, Object pattern, long offered) {
            return AcoProcessingBatch.prepare(provider, pattern, offered);
        }

        public boolean commit(Object provider, Object pattern, long offered, Payload payload) {
            return AcoProcessingBatch.commit(provider, pattern, offered, payload);
        }
    }

    private record Request(UUID id, Object provider, Object pattern, Object target, BigInteger offered) {
        boolean targetsProvider() {
            return provider == target && offered.signum() > 0;
        }
    }

    private static final class Prepared {
        private final Request request;
        private final String digest;
        private final Payload payload;
        private Object receipt;

        private Prepared(Request request, String digest, Payload payload) {
            this.request = request;
            this.digest = digest;
            this.payload = payload;
        }
    }

    private record Wire(Method transactionId, Method provider, Method pattern, Method target, Method offered,
                        Constructor<?> preparation, Method preparedId, Method accepted, Method payloadDigest,
                        Method adapterData, Constructor<?> receipt, Object perLogicalExecution,
                        Object delivered, Object cancelled) {
        static Wire bind(Class<?> spi) throws ReflectiveOperationException {
            Method commit = Arrays.stream(spi.getMethods())
                    .filter(method -> method.getName().equals("commit") && method.getParameterCount() == 2)
                    .findFirst().orElseThrow(() -> new NoSuchMethodException("ACO batch commit"));
            Class<?> request = commit.getParameterTypes()[0];
            Class<?> preparation = commit.getParameterTypes()[1];
            Class<?> receipt = commit.getReturnType();
            Class<?> state = receipt.getMethod("state").getReturnType();
            return new Wire(request.getMethod("transactionId"), request.getMethod("provider"),
                    request.getMethod("pattern"), request.getMethod("target"), request.getMethod("offeredExecutions"),
                    preparation.getConstructor(UUID.class, BigInteger.class, String.class, Map.class, Map.class,
                            Object.class), preparation.getMethod("transactionId"), preparation.getMethod("acceptedExecutions"),
                    preparation.getMethod("payloadDigest"), preparation.getMethod("adapterData"),
                    receipt.getConstructor(UUID.class, String.class, state, Map.class, String.class),
                    constant(spi.getMethod("accountingMode").getReturnType(), "PER_LOGICAL_EXECUTION"),
                    constant(state, "DELIVERED"), constant(state, "CANCELLED"));
        }

        Request read(Object request) throws ReflectiveOperationException {
            return new Request((UUID) transactionId.invoke(request), provider.invoke(request), pattern.invoke(request),
                    target.invoke(request), (BigInteger) offered.invoke(request));
        }

        private static Object constant(Class<?> type, String name) throws ReflectiveOperationException {
            return type.getField(name).get(null);
        }
    }
}
