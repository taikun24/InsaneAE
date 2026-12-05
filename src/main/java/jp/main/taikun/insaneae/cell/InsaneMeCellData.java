package jp.main.taikun.insaneae.cell;

import java.util.UUID;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
//? if >=1.21 {
import jp.main.taikun.insaneae.registries.ModDataComponents;
//?}
//? if <1.21 {
/*import jp.main.taikun.insaneae.cell.storage.CellNbt;
import java.math.BigInteger;
import net.minecraft.nbt.CompoundTag;
*///?}

/**
 * 超次元MEセルのアイテムに残す分。中身は {@code CellContentStore} にあり、アイテムはUUIDと
 * ツールチップ用の {@link InsaneMeCellSummary} だけを持つ。
 *
 * <p>ほかのUUIDセルと同じ鍵を使うので、{@code /insaneae cells recover} がそのまま使える。
 * 空のセルにはUUIDを付けない。付いたままだと新品と重ならない。</p>
 */
public final class InsaneMeCellData {
    //? if <1.21 {
    /*private static final String SUMMARY = "insaneae_big_cell_summary";
    private static final String TYPES = "types";
    private static final String TOTAL = "total";
    *///?}

    private InsaneMeCellData() {
    }

    @Nullable
    public static UUID id(ItemStack stack) {
        //? if >=1.21 {
        return stack.get(ModDataComponents.CELL_ID.get());
        //?} else {
        /*return CellNbt.id(stack);
        *///?}
    }

    public static void setId(ItemStack stack, UUID id) {
        //? if >=1.21 {
        stack.set(ModDataComponents.CELL_ID.get(), id);
        //?} else {
        /*stack.getOrCreateTag().putUUID(CellNbt.ID, id);
        *///?}
    }

    @Nullable
    public static InsaneMeCellSummary summary(ItemStack stack) {
        //? if >=1.21 {
        return stack.get(ModDataComponents.BIG_CELL_SUMMARY.get());
        //?} else {
        /*CompoundTag tag = stack.getTagElement(SUMMARY);
        if (tag == null) {
            return null;
        }
        try {
            return new InsaneMeCellSummary(tag.getInt(TYPES), new BigInteger(tag.getString(TOTAL)));
        } catch (NumberFormatException e) {
            return null;
        }
        *///?}
    }

    /** 中身が変わらなければ書かない。持ち物の同期パケットを増やさないため。 */
    public static void setSummary(ItemStack stack, InsaneMeCellSummary summary) {
        if (summary.equals(summary(stack))) {
            return;
        }
        //? if >=1.21 {
        stack.set(ModDataComponents.BIG_CELL_SUMMARY.get(), summary);
        //?} else {
        /*CompoundTag tag = stack.getOrCreateTagElement(SUMMARY);
        tag.putInt(TYPES, summary.types());
        tag.putString(TOTAL, summary.total().toString());
        *///?}
    }

    /** UUIDと要約をまとめて外す。 */
    public static void clearId(ItemStack stack) {
        //? if >=1.21 {
        stack.remove(ModDataComponents.CELL_ID.get());
        stack.remove(ModDataComponents.BIG_CELL_SUMMARY.get());
        //?} else {
        /*var tag = stack.getTag();
        if (tag != null) {
            tag.remove(CellNbt.ID);
            tag.remove(SUMMARY);
            if (tag.isEmpty()) {
                stack.setTag(null);
            }
        }
        *///?}
    }
}
