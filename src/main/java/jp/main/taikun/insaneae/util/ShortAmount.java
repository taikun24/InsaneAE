package jp.main.taikun.insaneae.util;

import java.math.BigInteger;

/** 量を {@code 1.23K} のように、3桁ごとの単位を付けて短く書く。 */
public final class ShortAmount {
    /** 3桁ごとの単位。Qを超える量は単位が無いので指数で出す。 */
    private static final String[] UNITS = {"", "K", "M", "G", "T", "P", "E", "Z", "Y", "R", "Q"};
    private static final int SIGNIFICANT_DIGITS = 3;

    private ShortAmount() {
    }

    /** 有効数字3桁。端数は切り捨て、入っていない量を見せない。 */
    public static String format(BigInteger amount) {
        String digits = amount.toString();
        int unit = (digits.length() - 1) / 3;
        if (unit == 0) {
            return digits;
        }
        if (unit >= UNITS.length) {
            return mantissa(digits, 1) + "×10^" + (digits.length() - 1);
        }
        return mantissa(digits, digits.length() - unit * 3) + UNITS[unit];
    }

    /**
     * AE2のターミナルの枠に書く量。{@code width} 文字に収まるよう単位を選び、
     * 余裕があれば小数を1桁付ける。AE2の {@code ReadableNumberConverter} と同じ形で、
     * Eより上の単位も使う。Qを超えると収まらないので指数で書く。
     */
    public static String compact(BigInteger amount, int width) {
        String digits = amount.toString();
        if (digits.length() <= width) {
            return digits;
        }
        // 単位の文字の分を残して、整数部が width - 1 文字に収まる最小の単位
        int unit = (digits.length() + 1 - width + 2) / 3;
        if (unit >= UNITS.length) {
            return digits.charAt(0) + "e" + (digits.length() - 1);
        }
        int integerDigits = digits.length() - unit * 3;
        String integer = digits.substring(0, integerDigits);
        char tenth = digits.charAt(integerDigits);
        if (integerDigits + 3 <= width && tenth != '0') {
            return integer + "." + tenth + UNITS[unit];
        }
        return integer + UNITS[unit];
    }

    /** 先頭の有効数字を、整数部 {@code integerDigits} 桁の小数にする。末尾の0は落とす。 */
    private static String mantissa(String digits, int integerDigits) {
        String integer = digits.substring(0, integerDigits);
        String fraction = digits.substring(integerDigits, Math.max(integerDigits, SIGNIFICANT_DIGITS))
                .replaceAll("0+$", "");
        return fraction.isEmpty() ? integer : integer + "." + fraction;
    }
}
