package jp.main.taikun.insaneae.mixin.upgrade;

import appeng.api.behaviors.StackTransferContext;
import appeng.api.networking.crafting.ICraftingService;
import appeng.api.stacks.AEKey;
import appeng.parts.automation.ExportBusPart;
import jp.main.taikun.insaneae.upgrade.SpeedBoost;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * エクスポートバスの自動クラフト要求で、操作数の掛け算が int で溢れないようにする。
 *
 * <p>AE2は {@code int maxAmount = 残り操作数 * getAmountPerOperation()} を int のまま計算する。
 * 超次元加速カードで操作数をintの上限にすると、液体などで溢れて負の量を要求してしまう。
 * 操作数の方を、掛けても溢れない数に抑える。</p>
 */
@Mixin(value = ExportBusPart.class, remap = false, priority = SpeedBoost.MIXIN_PRIORITY)
public abstract class ExportBusCraftingMixin {

    @Unique
    private int insaneae$amountPerOperation = 1;

    @Inject(method = "attemptCrafting", at = @At("HEAD"), require = 0)
    private void insaneae$rememberKey(StackTransferContext context, ICraftingService craftingService,
            int slotToExport, AEKey what, CallbackInfo ci) {
        insaneae$amountPerOperation = Math.max(1, what.getAmountPerOperation());
    }

    @Redirect(method = "attemptCrafting",
            at = @At(value = "INVOKE",
                    target = "Lappeng/api/behaviors/StackTransferContext;getOperationsRemaining()I"),
            require = 0)
    private int insaneae$limitOperations(StackTransferContext context) {
        return Math.min(context.getOperationsRemaining(), Integer.MAX_VALUE / insaneae$amountPerOperation);
    }
}
