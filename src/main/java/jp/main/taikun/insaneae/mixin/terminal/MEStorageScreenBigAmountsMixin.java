package jp.main.taikun.insaneae.mixin.terminal;

import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.RepoSlot;
import appeng.core.localization.ButtonToolTips;
import appeng.menu.me.common.GridInventoryEntry;
import java.math.BigInteger;
import jp.main.taikun.insaneae.terminal.TerminalBigAmounts;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * ターミナルの枠の数字と、ツールチップの「格納量」を、longを超える量に差し替える。
 *
 * <p>どちらもAE2がlongの量を文字にした後で、その文字だけを取り替える。描いている品目は
 * 引数に出てこないので、メソッドの入口で覚えておく。</p>
 */
@Mixin(value = MEStorageScreen.class, remap = false)
public abstract class MEStorageScreenBigAmountsMixin {

    @Unique
    @Nullable
    private GridInventoryEntry insaneae$entry;

    @Inject(method = "renderSlot", at = @At("HEAD"), remap = true)
    private void insaneae$rememberSlot(GuiGraphics graphics, Slot slot, CallbackInfo ci) {
        insaneae$entry = slot instanceof RepoSlot repoSlot ? repoSlot.getEntry() : null;
    }

    /** 1つ目の6引数版が在庫の量。2つ目はクラフト可能の「+」。 */
    @ModifyArg(method = "renderSlot", remap = true, index = 4, at = @At(value = "INVOKE", ordinal = 0, remap = false,
            target = "Lappeng/client/gui/me/common/StackSizeRenderer;renderSizeLabel"
                    + "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;FFLjava/lang/String;Z)V"))
    private String insaneae$bigSlotText(GuiGraphics graphics, Font font, float x, float y, String text,
                                        boolean largeFont) {
        BigInteger amount = insaneae$amount(insaneae$entry);
        return amount != null ? TerminalBigAmounts.slotText(insaneae$entry.getWhat(), amount, largeFont) : text;
    }

    @Inject(method = "renderGridInventoryEntryTooltip", at = @At("HEAD"))
    private void insaneae$rememberTooltip(GuiGraphics graphics, GridInventoryEntry entry, int x, int y,
                                          CallbackInfo ci) {
        insaneae$entry = entry;
    }

    /** 最初に足される行が格納量。量が上限に張り付いているときは必ずこの行が出る。 */
    @ModifyArg(method = "renderGridInventoryEntryTooltip", index = 0,
            at = @At(value = "INVOKE", ordinal = 0, target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private Object insaneae$bigTooltip(Object line) {
        BigInteger amount = insaneae$amount(insaneae$entry);
        if (amount == null || !(line instanceof Component component)) {
            return line;
        }
        return ButtonToolTips.StoredAmount.text(TerminalBigAmounts.fullText(insaneae$entry.getWhat(), amount))
                .withStyle(component.getStyle());
    }

    @Unique
    @Nullable
    private BigInteger insaneae$amount(@Nullable GridInventoryEntry entry) {
        if (entry == null || entry.getWhat() == null) {
            return null;
        }
        int containerId = ((AbstractContainerScreen<?>) (Object) this).getMenu().containerId;
        return TerminalBigAmounts.shown(containerId, entry.getWhat(), entry.getStoredAmount());
    }
}
