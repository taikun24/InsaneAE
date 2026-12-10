package jp.main.taikun.insaneae.integration.aco;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import jp.main.taikun.insaneae.provider.AcoProcessingBatch.Payload;
import org.junit.jupiter.api.Test;

public class AcoV5BatchBridgeTest {
    @Test
    void skipsRegistrationWithoutAco() {
        assertFalse(AcoV5BatchBridge.register());
    }

    @Test
    void registersAndCommitsTheWholeOfferOnce() throws ReflectiveOperationException {
        TestTarget target = new TestTarget();
        FakeSpi adapter = install(target);
        assertEquals("insaneae:processing_bulk", adapter.id());
        assertEquals(Mode.PER_LOGICAL_EXECUTION, adapter.accountingMode());
        assertSame(target, adapter.resolveProviderOwnedTarget(target).orElseThrow());
        assertTrue(adapter.resolveProviderOwnedTarget(new Object()).isEmpty());
        assertTrue(adapter.supports(target, target.pattern, target));
        assertFalse(adapter.supports(target, target.pattern, new Object()));
        assertEquals(BigInteger.valueOf(8), adapter.limitExecutions(request(target, 12)));

        Request request = request(target, 4);
        assertEquals(BigInteger.valueOf(4), adapter.limitExecutions(request));
        Preparation preparation = adapter.prepare(request).orElseThrow();
        assertEquals(request.offeredExecutions(), preparation.acceptedExecutions());
        assertEquals(Map.of("input", BigInteger.valueOf(12)), preparation.aggregateInputs());
        assertEquals(Map.of("output", BigInteger.valueOf(4)), preparation.aggregateExpectedOutputs());

        Receipt receipt = adapter.commit(request, preparation);
        assertEquals(request.transactionId(), receipt.transactionId());
        assertEquals(preparation.payloadDigest(), receipt.payloadDigest());
        assertEquals(State.DELIVERED, receipt.state());
        assertTrue(receipt.readyOutputs().isEmpty());
        assertTrue(adapter.acknowledgeReceipt(target, receipt.transactionId(), receipt.payloadDigest()));
        assertSame(receipt, adapter.commit(request, preparation));
        assertEquals(4, target.delivered);
    }

    @Test
    void refusesShortPreparationAndCancelsIfCapacityChangesBeforeCommit() throws ReflectiveOperationException {
        TestTarget target = new TestTarget();
        FakeSpi adapter = install(target);
        assertTrue(adapter.prepare(request(target, 9)).isEmpty());
        Request request = request(target, 8);
        Preparation preparation = adapter.prepare(request).orElseThrow();
        assertEquals(State.CANCELLED, adapter.commit(request(target, 8), preparation).state());
        target.capacity = 7;
        Receipt receipt = adapter.commit(request, preparation);
        assertEquals(State.CANCELLED, receipt.state());
        assertEquals(0, target.delivered);
        assertFalse(adapter.supports(target, new Object(), target));
    }

    @Test
    void staysRegisteredWhileBusyAndResumesWhenPendingItemsClear() throws ReflectiveOperationException {
        TestTarget target = new TestTarget();
        FakeSpi adapter = install(target);
        Request request = request(target, 4);
        Preparation beforeBusy = adapter.prepare(request).orElseThrow();

        target.busy = true;
        assertTrue(adapter.supports(target, target.pattern, target));
        assertEquals(BigInteger.ZERO, adapter.limitExecutions(request));
        assertTrue(adapter.prepare(request).isEmpty());
        assertEquals(State.CANCELLED, adapter.commit(request, beforeBusy).state());
        assertEquals(0, target.delivered);

        target.busy = false;
        Request retry = request(target, 4);
        assertEquals(retry.offeredExecutions(), adapter.limitExecutions(retry));
        Preparation prepared = adapter.prepare(retry).orElseThrow();
        assertEquals(State.DELIVERED, adapter.commit(retry, prepared).state());
        assertEquals(4, target.delivered);
    }

    private static FakeSpi install(TestTarget target) throws ReflectiveOperationException {
        AcoV5BatchBridge.register(FakeApi.class, FakeSpi.class, target);
        return FakeApi.registered;
    }

    private static Request request(TestTarget target, long offered) {
        return new Request(UUID.randomUUID(), target, target.pattern, target, BigInteger.valueOf(offered));
    }

    public static final class FakeApi {
        private static FakeSpi registered;

        public static void registerBatchTarget(FakeSpi adapter) {
            registered = adapter;
        }
    }

    public interface FakeSpi {
        String id();
        Mode accountingMode();
        Optional<Object> resolveProviderOwnedTarget(Object provider);
        boolean supports(Object provider, Object pattern, Object target);
        BigInteger limitExecutions(Request request);
        Optional<Preparation> prepare(Request request);
        Receipt commit(Request request, Preparation preparation);

        default boolean acknowledgeReceipt(Object target, UUID id, String digest) {
            return true;
        }
    }

    public enum Mode { PER_LOGICAL_EXECUTION }

    public enum State { DELIVERED, CANCELLED }

    public record Request(UUID transactionId, Object provider, Object pattern, Object target,
                          BigInteger offeredExecutions) {}

    public record Preparation(UUID transactionId, BigInteger acceptedExecutions, String payloadDigest,
                              Map<Object, BigInteger> aggregateInputs, Map<Object, BigInteger> aggregateExpectedOutputs,
                              Object adapterData) {}

    public record Receipt(UUID transactionId, String payloadDigest, State state,
                          Map<Object, BigInteger> readyOutputs, String diagnosticReason) {}

    private static final class TestTarget implements AcoV5BatchBridge.Target {
        private final Object pattern = new Object();
        private long capacity = 8;
        private long delivered;
        private boolean busy;

        public boolean owns(Object provider) {
            return provider == this;
        }

        public boolean supports(Object provider, Object details) {
            return owns(provider) && pattern == details;
        }

        public long capacity(Object provider, Object details, long offered) {
            return !busy && supports(provider, details) ? capacity : 0;
        }

        public Payload prepare(Object provider, Object details, long offered) {
            if (offered > capacity(provider, details, offered)) {
                return null;
            }
            return new Payload(Map.of("input", BigInteger.valueOf(3 * offered)),
                    Map.of("output", BigInteger.valueOf(offered)), Map.of());
        }

        public boolean commit(Object provider, Object details, long offered, Payload payload) {
            if (offered > capacity(provider, details, offered)) {
                return false;
            }
            delivered += offered;
            return true;
        }
    }
}
