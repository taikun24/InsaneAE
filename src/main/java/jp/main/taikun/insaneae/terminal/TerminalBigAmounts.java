package jp.main.taikun.insaneae.terminal;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import jp.main.taikun.insaneae.config.InsaneAEClientConfig;
import jp.main.taikun.insaneae.util.ShortAmount;
import org.jetbrains.annotations.Nullable;

/**
 * ターミナルに、longの上限を超える量をそのまま見せる。
 *
 * <p>AE2はネットワークの在庫を {@link KeyCounter} (long) で作ってクライアントへ送るので、
 * 超次元MEセルの中身は1種あたり {@code Long.MAX_VALUE} に張り付いて見える。
 * そこで、上限に張り付いた品目だけをサーバーで数え直し、別のパケットで送る。</p>
 *
 * <p>数え直しはネットワークのストレージ (ドライブの各セル、MEチェスト、ストレージバス) を1つずつ
 * 別の {@link KeyCounter} に申告させて、BigIntegerで足し合わせる。1つの申告の中で落ちた分、
 * つまりセルがlongに収まらず申告しなかった分と、{@code KeyCounter} の天井で切られた分は
 * {@link #hidden} で拾う。ネットワーク全体を1つの {@link KeyCounter} にまとめる時点で切られた分は
 * 取り戻せないので、ストレージ単位で数える。ACO導入時も、ACOはネットワーク全体の合計を
 * 天井で止めるだけなので、同じやり方で足りる。</p>
 */
public final class TerminalBigAmounts {

    private static final BigInteger LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE);
    /** 整数部がこれより長い量は、ツールチップでも桁を並べずに短く書く。 */
    private static final int MAX_FULL_DIGITS = 36;

    /** 数え直し中のストレージで、{@link KeyCounter} に載らなかった分。数え直していない間はnull。 */
    private static final ThreadLocal<Map<AEKey, BigInteger>> HIDDEN = new ThreadLocal<>();

    private static int clientContainerId = -1;
    private static Map<AEKey, BigInteger> clientAmounts = Map.of();

    private TerminalBigAmounts() {
    }

    /** 数え直しの最中か。量の計算を省くために、記録する側が先に見る。 */
    public static boolean collecting() {
        return HIDDEN.get() != null;
    }

    /** 申告しきれなかった量を記録する。数え直しの最中でなければ何もしない。 */
    public static void hidden(AEKey key, BigInteger amount) {
        Map<AEKey, BigInteger> hidden = HIDDEN.get();
        if (hidden != null && amount.signum() > 0) {
            hidden.merge(key, amount, BigInteger::add);
        }
    }

    /** {@link KeyCounter} の天井で切られた量を記録する。 */
    public static void clipped(AEKey key, long amount) {
        if (collecting()) {
            hidden(key, BigInteger.valueOf(amount));
        }
    }

    public static Set<AEKey> saturatedKeys(KeyCounter stacks) {
        Set<AEKey> keys = new HashSet<>();
        for (Object2LongMap.Entry<AEKey> entry : stacks) {
            if (entry.getLongValue() == Long.MAX_VALUE) {
                keys.add(entry.getKey());
            }
        }
        return keys;
    }

    /**
     * {@code keys} のうち、longを超える品目の本当の量。
     *
     * @param mounts ネットワークのストレージ。ネットワークでなければ、ターミナルが見ているストレージ1つ
     */
    public static Map<AEKey, BigInteger> recount(List<MEStorage> mounts, Set<AEKey> keys) {
        Map<AEKey, BigInteger> totals = new HashMap<>();
        Map<AEKey, BigInteger> hidden = new HashMap<>();
        KeyCounter stacks = new KeyCounter();
        for (MEStorage mount : mounts) {
            hidden.clear();
            stacks.clear();
            HIDDEN.set(hidden);
            try {
                mount.getAvailableStacks(stacks);
            } finally {
                HIDDEN.remove();
            }
            for (AEKey key : keys) {
                long reported = Math.max(stacks.get(key), 0L);
                BigInteger extra = hidden.get(key);
                if (reported > 0 || extra != null) {
                    BigInteger amount = BigInteger.valueOf(reported);
                    totals.merge(key, extra != null ? amount.add(extra) : amount, BigInteger::add);
                }
            }
        }
        totals.values().removeIf(amount -> amount.compareTo(LONG_MAX) <= 0);
        return totals;
    }

    /** ネットワークのストレージを並べる。並びは写しなので、申告中にストレージが増減しても構わない。 */
    public static List<MEStorage> flatten(Map<Integer, List<MEStorage>> priorityInventory) {
        List<MEStorage> mounts = new ArrayList<>();
        priorityInventory.values().forEach(mounts::addAll);
        return mounts;
    }

    /** サーバーから届いた量。パケットの受け手が呼ぶ。 */
    public static void accept(int containerId, Map<AEKey, BigInteger> amounts) {
        clientContainerId = containerId;
        clientAmounts = Map.copyOf(amounts);
    }

    /**
     * ターミナルに出す量。差し替えないならnull。
     *
     * <p>AE2から届いた量が上限に張り付いているときだけ差し替える。張り付いていなければ
     * こちらの値の方が古いので、AE2の値を見せる。</p>
     */
    @Nullable
    public static BigInteger shown(int containerId, AEKey key, long storedAmount) {
        if (storedAmount != Long.MAX_VALUE || containerId != clientContainerId
                || !InsaneAEClientConfig.terminalBigAmounts()) {
            return null;
        }
        return clientAmounts.get(key);
    }

    /** 枠の右下に書く量。AE2の {@code AmountFormat.SLOT} と同じ幅に収める。 */
    public static String slotText(AEKey key, BigInteger amount, boolean largeFont) {
        return ShortAmount.compact(units(key, amount).toBigInteger(), largeFont ? 3 : 4);
    }

    /** ツールチップに書く量。AE2の {@code AmountFormat.FULL} と同じく、単位があれば付ける。 */
    public static String fullText(AEKey key, BigInteger amount) {
        BigDecimal units = units(key, amount);
        BigInteger integer = units.toBigInteger();
        String text = integer.toString().length() > MAX_FULL_DIGITS
                ? ShortAmount.format(integer)
                : NumberFormat.getNumberInstance().format(units);
        String unit = key.getType().getUnitSymbol();
        return unit != null ? text + " " + unit : text;
    }

    private static BigDecimal units(AEKey key, BigInteger amount) {
        int perUnit = key.getAmountPerUnit();
        BigDecimal value = new BigDecimal(amount);
        return perUnit > 1 ? value.divide(BigDecimal.valueOf(perUnit), 3, RoundingMode.DOWN) : value;
    }
}
