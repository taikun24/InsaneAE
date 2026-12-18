package jp.main.taikun.insaneae.menu;

import appeng.api.inventories.InternalInventory;
import net.minecraft.world.item.ItemStack;

/**
 * パターン枠の空きを詰める (issue #23)。
 *
 * <p>並べ替え Mod はメニューのスロットしか触れないので、ページ分割された枠では
 * 表示中の 1 ページしか詰められない。こちらは全ページぶんのインベントリを直接動かす。</p>
 */
public final class PatternCompaction {

    private PatternCompaction() {
    }

    /**
     * 中身の順序を保ったまま前に詰め、動かした枠の数を返す。
     *
     * <p>スタックは複製せず同じものを移す。{@code InsanePatternProviderLogic} のデコード結果の表は
     * スタックの同一性で引くので、複製するとパターンを全部デコードし直すことになる。</p>
     */
    public static int compact(InternalInventory inventory) {
        int next = 0;
        int moved = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (slot != next) {
                // 移す先を先に埋める。逆にすると、その間だけパターンが一覧から消える
                inventory.setItemDirect(next, stack);
                inventory.setItemDirect(slot, ItemStack.EMPTY);
                moved++;
            }
            next++;
        }
        return moved;
    }
}
