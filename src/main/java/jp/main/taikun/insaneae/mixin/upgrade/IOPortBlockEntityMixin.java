package jp.main.taikun.insaneae.mixin.upgrade;

import appeng.api.config.OperationMode;
import appeng.api.config.Settings;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.StorageCell;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.util.IConfigManager;
import appeng.blockentity.storage.IOPortBlockEntity;
import appeng.util.inv.AppEngInternalInventory;
import jp.main.taikun.insaneae.upgrade.InsaneIoPortTransfer;
import jp.main.taikun.insaneae.upgrade.SpeedBoost;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * IOポートが1回のtickで動かす量に加速カードの倍率を掛ける。
 *
 * <p>AE2は基準値256に対して加速カード枚数で ×2/×4/×8しているので、
 * その基準値そのものを倍にする。AE2の加速カードとは掛け算で併用できる。</p>
 *
 * <p>超次元加速カードでは量の上限そのものを外すので、tickの処理ごと {@link InsaneIoPortTransfer} に任せる。
 * AE2の処理は量を使い切ると残りの枠を見ないが、こちらは6枠すべてを毎tick動かす。</p>
 */
@Mixin(value = IOPortBlockEntity.class, remap = false, priority = SpeedBoost.MIXIN_PRIORITY)
public abstract class IOPortBlockEntityMixin {

    @Shadow
    @Final
    private AppEngInternalInventory inputCells;

    @Shadow
    @Final
    private IActionSource mySrc;

    @Shadow
    public abstract IUpgradeInventory getUpgrades();

    @Shadow
    public abstract IConfigManager getConfigManager();

    @Shadow
    public abstract boolean matchesFullnessMode(StorageCell cell);

    @Shadow
    private boolean moveSlot(int x) {
        throw new AssertionError();
    }

    @ModifyConstant(method = "tickingRequest(Lappeng/api/networking/IGridNode;I)"
            + "Lappeng/api/networking/ticking/TickRateModulation;",
            constant = @Constant(longValue = 256L), require = 0)
    private long insaneae$boostItemsToMove(long original) {
        return SpeedBoost.saturatingMultiply(original, SpeedBoost.multiplier(getUpgrades()));
    }

    @Inject(method = "tickingRequest(Lappeng/api/networking/IGridNode;I)"
            + "Lappeng/api/networking/ticking/TickRateModulation;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void insaneae$insaneTick(IGridNode node, int ticksSinceLastCall,
            CallbackInfoReturnable<TickRateModulation> cir) {
        IGrid grid = node.getGrid();
        if (!node.isActive() || grid == null || !SpeedBoost.isInsane(getUpgrades())) {
            return;
        }
        boolean toNetwork = getConfigManager().getSetting(Settings.OPERATION_MODE) == OperationMode.EMPTY;
        TickRateModulation result = TickRateModulation.SLEEP;
        for (int x = 0; x < inputCells.size(); x++) {
            StorageCell cell = StorageCells.getCellInventory(inputCells.getStackInSlot(x), null);
            if (cell == null) {
                moveSlot(x);
                continue;
            }
            if (InsaneIoPortTransfer.transfer(grid, cell, toNetwork, mySrc)) {
                result = TickRateModulation.URGENT;
            } else if (result == TickRateModulation.SLEEP) {
                result = TickRateModulation.IDLE;
            }
            if (matchesFullnessMode(cell) && moveSlot(x)) {
                result = TickRateModulation.URGENT;
            }
        }
        cir.setReturnValue(result);
    }
}
