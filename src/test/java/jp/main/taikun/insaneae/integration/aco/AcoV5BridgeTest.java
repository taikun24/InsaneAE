package jp.main.taikun.insaneae.integration.aco;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigInteger;
import java.util.Optional;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class AcoV5BridgeTest {

    @Test
    void fallsBackWhenAcoIsNotInstalled() {
        // テストのクラスパスには ACO が無い。v5 は使えない扱いになり、呼び出し側は従来の経路へ戻る。
        assertFalse(AcoV5Bridge.isAvailable());
        assertFalse(AcoV5Bridge.ownsExactCalculation());
        assertEquals(Optional.empty(), AcoV5Bridge.maximumSupportedAmount());
        assertEquals(Optional.empty(), AcoV5Bridge.createOutputLedgerRaw());
        assertFalse(AcoV5Bridge.registerCapacityProvider(cpu -> BigInteger.ONE));
    }

    @Test
    void bindsToAnApiThatHasTheV5Signatures() throws ReflectiveOperationException {
        final AcoV5Bridge.Handle handle = AcoV5Bridge.bind(FakeV5.class);
        assertTrue(handle.available());
        assertEquals("createOutputLedger", handle.createOutputLedger().getName());
        assertEquals("registerCapacityProvider", handle.registerCapacityProvider().getName());
    }

    @Test
    void keepsTheFallbackForAnOlderApiVersion() throws ReflectiveOperationException {
        assertFalse(AcoV5Bridge.bind(FakeV4.class).available());
    }

    @Test
    void rejectsAnApiWithoutTheV5Methods() {
        assertThrows(NoSuchMethodException.class, () -> AcoV5Bridge.bind(FakeV5WithoutLedger.class));
    }

    /** ACO 3 の {@code com.syaru.ae2craftingoptimizer.unified.AcoV5} と同じ形の静的メソッドを持つ。 */
    public static final class FakeV5 {
        public static final int API_VERSION = 5;

        public static boolean isEnabled() {
            return true;
        }

        public static boolean ownsExactCalculation() {
            return true;
        }

        public static BigInteger maximumSupportedAmount() {
            return BigInteger.TEN.pow(1024);
        }

        public static Object createOutputLedger() {
            return new Object();
        }

        public static void registerCapacityProvider(final Function<Object, BigInteger> provider) {
        }
    }

    public static final class FakeV4 {
        public static final int API_VERSION = 4;
    }

    public static final class FakeV5WithoutLedger {
        public static final int API_VERSION = 5;

        public static boolean isEnabled() {
            return true;
        }

        public static boolean ownsExactCalculation() {
            return true;
        }

        public static BigInteger maximumSupportedAmount() {
            return BigInteger.ONE;
        }
    }
}
