package jp.main.taikun.insaneae.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigInteger;
import org.junit.jupiter.api.Test;

class ShortAmountTest {

    private static String format(String amount) {
        return ShortAmount.format(new BigInteger(amount));
    }

    @Test
    void keepsSmallAmountsAsIs() {
        assertEquals("0", format("0"));
        assertEquals("999", format("999"));
    }

    @Test
    void addsUnitWithThreeSignificantDigitsTruncated() {
        assertEquals("1K", format("1000"));
        assertEquals("1.99K", format("1999"));
        assertEquals("12.3M", format("12345678"));
        assertEquals("123G", format("123999999999"));
        assertEquals("1.5T", format("1500000000000"));
        assertEquals("9.22E", format(Long.toString(Long.MAX_VALUE)));
    }

    @Test
    void usesExponentBeyondQ() {
        assertEquals("999Q", format("9".repeat(33)));
        assertEquals("1.23×10^33", format("123" + "0".repeat(31)));
    }
}
