package jp.main.taikun.insaneae.integration.aco;

import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import jp.main.taikun.insaneae.cell.InsaneMeCellInventory;
import jp.main.taikun.insaneae.cell.InsaneUltraCreativeCellInventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * 922 京を超える量を持つセルを作る。ACO 3.x が居れば、ACO の台帳に正確な量を数えさせる版にする。
 *
 * <p>ACO 3.x の版は ACO のインターフェイスを実装したクラスなので、ACO 3.x が無い環境で読み込むと落ちる。
 * 居ることを確かめてから、別のクラス ({@code integration.aco.v5.AcoV5Cells}) 越しに作る。
 * ACO 3.x は 1.20.1 にしか無いので、1.21.1 では常に普通のセルになる。</p>
 */
public final class AcoExactCells {

    private static final String[] V5_CELL_TYPES = {
            "com.syaru.ae2craftingoptimizer.api.TrackedCell",
            "com.syaru.ae2craftingoptimizer.api.InfinityCellView",
            "com.syaru.ae2craftingoptimizer.runtime.TrackedCellState",
    };

    private static volatile Boolean v5Cells;

    private AcoExactCells() {
    }

    public static StorageCell meCell(ItemStack stack, @Nullable ISaveProvider host) {
        //? if <1.21 {
        /*if (v5Cells()) {
            return jp.main.taikun.insaneae.integration.aco.v5.AcoV5Cells.meCell(stack, host);
        }
        *///?}
        return new InsaneMeCellInventory(stack, host);
    }

    public static StorageCell ultraCreativeCell(ItemStack stack) {
        //? if <1.21 {
        /*if (v5Cells()) {
            return jp.main.taikun.insaneae.integration.aco.v5.AcoV5Cells.ultraCreativeCell(stack);
        }
        *///?}
        return new InsaneUltraCreativeCellInventory(stack);
    }

    private static boolean v5Cells() {
        Boolean known = v5Cells;
        if (known == null) {
            known = AcoV5Bridge.isAvailable() && typesPresent();
            v5Cells = known;
        }
        return known;
    }

    private static boolean typesPresent() {
        ClassLoader loader = AcoExactCells.class.getClassLoader();
        for (String type : V5_CELL_TYPES) {
            try {
                Class.forName(type, false, loader);
            } catch (ClassNotFoundException | LinkageError absent) {
                return false;
            }
        }
        return true;
    }
}
