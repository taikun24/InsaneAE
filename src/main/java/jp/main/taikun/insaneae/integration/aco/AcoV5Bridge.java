package jp.main.taikun.insaneae.integration.aco;

import java.lang.reflect.Method;
import java.math.BigInteger;
import java.util.Optional;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * ACO 3.x の公開API v5 ({@link AcoClassNames#ACO_V5_API}) を反射だけで引く。
 *
 * <p>ACOへコンパイル依存しない。v5が無い環境 (ACO未導入・ACO 1.x/2.x) では
 * {@link #isAvailable()} がfalseになり、呼び出し側は従来の経路へ戻る。
 * クラスが無ければModListにもログにも触らないので、単体テストからも安全に呼べる。</p>
 */
public final class AcoV5Bridge {

    private static final int MIN_API_VERSION = 5;

    private static volatile Handle cached;

    private AcoV5Bridge() {
    }

    // マイクラ本体のクラス (LogUtils) は単体テストのクラスパスに無い版があるので、slf4j を直接使う。
    private static Logger logger() {
        return LoggerFactory.getLogger("InsaneAE");
    }

    public static boolean isAvailable() {
        return handle() != null;
    }

    private static boolean isUnifiedEngineActive() {
        final Handle h = handle();
        if (h == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(h.isEnabled().invoke(null));
        } catch (final ReflectiveOperationException | RuntimeException failure) {
            return false;
        }
    }

    public static boolean ownsExactCalculation() {
        final Handle h = handle();
        if (h == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(h.ownsExactCalculation().invoke(null));
        } catch (final ReflectiveOperationException | RuntimeException failure) {
            return false;
        }
    }

    public static Optional<BigInteger> maximumSupportedAmount() {
        final Handle h = handle();
        if (h == null || !isUnifiedEngineActive()) {
            return Optional.empty();
        }
        try {
            final Object value = h.maximumSupportedAmount().invoke(null);
            if (value instanceof BigInteger big && big.signum() > 0) {
                return Optional.of(big);
            }
            return Optional.empty();
        } catch (final ReflectiveOperationException | RuntimeException failure) {
            return Optional.empty();
        }
    }

    public static Optional<Object> createOutputLedgerRaw() {
        final Handle h = handle();
        if (h == null || !isUnifiedEngineActive()) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(h.createOutputLedger().invoke(null));
        } catch (final ReflectiveOperationException | RuntimeException failure) {
            return Optional.empty();
        }
    }

    public static boolean registerCapacityProvider(final Function<Object, BigInteger> provider) {
        final Handle h = handle();
        if (h == null || provider == null) {
            return false;
        }
        try {
            h.registerCapacityProvider().invoke(null, provider);
            return true;
        } catch (final ReflectiveOperationException | RuntimeException failure) {
            logger().warn("InsaneAE: failed to register IBigCraftingCapacity with ACO v5", failure);
            return false;
        }
    }

    private static Handle handle() {
        Handle h = cached;
        if (h != null) {
            return h.available() ? h : null;
        }
        synchronized (AcoV5Bridge.class) {
            if (cached != null) {
                return cached.available() ? cached : null;
            }
            cached = resolve();
            return cached.available() ? cached : null;
        }
    }

    private static Handle resolve() {
        try {
            final ClassLoader loader = AcoV5Bridge.class.getClassLoader();
            return bind(Class.forName(AcoClassNames.ACO_V5_API, false, loader));
        } catch (final ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            // ACO未導入・ACO 1.x/2.x。ログ基盤に触らずに従来経路へ戻る
            return Handle.UNAVAILABLE;
        }
    }

    /** v5 の窓口クラスからメソッドを引く。版が足りなければ使えない扱いにする (単体テスト用に分けてある)。 */
    static Handle bind(final Class<?> api) throws ReflectiveOperationException {
        final int version = api.getField("API_VERSION").getInt(null);
        if (version < MIN_API_VERSION) {
            logger().info("InsaneAE: ACO API v{} is older than v{}; keeping local fallback", version, MIN_API_VERSION);
            return Handle.UNAVAILABLE;
        }
        return new Handle(
                true,
                api.getMethod("isEnabled"),
                api.getMethod("ownsExactCalculation"),
                api.getMethod("maximumSupportedAmount"),
                api.getMethod("createOutputLedger"),
                api.getMethod("registerCapacityProvider", Function.class));
    }

    record Handle(
            boolean available,
            Method isEnabled,
            Method ownsExactCalculation,
            Method maximumSupportedAmount,
            Method createOutputLedger,
            Method registerCapacityProvider) {
        static final Handle UNAVAILABLE = new Handle(false, null, null, null, null, null);
    }
}
