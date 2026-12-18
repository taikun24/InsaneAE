package jp.main.taikun.insaneae.upgrade;

import appeng.items.materials.UpgradeCardItem;
import jp.main.taikun.insaneae.util.StatTooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
//? if >=1.21 {
import net.minecraft.world.item.Item;
//?}
//? if <1.21 {
/*import net.minecraft.world.level.Level;
*///?}

/**
 * 超次元加速カード。倍率ではなく、機械ごとに出せる限りの速さにする。中身は {@link SpeedBoost} を参照。
 */
public class InsaneAccelerationCardItem extends UpgradeCardItem {

    public InsaneAccelerationCardItem(Properties props) {
        super(props);
    }

    @Override
    //? if >=1.21 {
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines,
            TooltipFlag flag) {
    //?} else {
    /*public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
    *///?}
        StatTooltip.add(lines, Component.translatable("item.insaneae.insane_acceleration_card.tooltip"));
        //? if >=1.21 {
        super.appendHoverText(stack, context, lines, flag);
        //?} else {
        /*super.appendHoverText(stack, level, lines, flag);
        *///?}
    }
}
