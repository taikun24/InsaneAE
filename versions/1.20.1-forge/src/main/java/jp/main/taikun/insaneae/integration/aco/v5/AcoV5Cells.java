package jp.main.taikun.insaneae.integration.aco.v5;

import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import java.math.BigInteger;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * ACO 3.x 向けのセルを作る。
 *
 * <p>このクラスを読み込んだ時点で ACO 3.x のインターフェイスが要るので、
 * ACO 3.x が居ると確かめてから ({@code AcoExactCells}) 呼ぶこと。</p>
 */
public final class AcoV5Cells {

    private AcoV5Cells() {
    }

    public static StorageCell meCell(ItemStack stack, @Nullable ISaveProvider host) {
        return new AcoTrackedMeCellInventory(stack, host);
    }

    public static StorageCell ultraCreativeCell(ItemStack stack) {
        return new AcoTrackedUltraCreativeCellInventory(stack);
    }

    /** AE2 の一覧に出る量。ACO はこれと {@code getAvailableStacks} の結果を突き合わせる。 */
    static long clamp(BigInteger amount) {
        if (amount.signum() <= 0) {
            return 0;
        }
        return amount.bitLength() < 64 ? amount.longValue() : Long.MAX_VALUE;
    }
}
