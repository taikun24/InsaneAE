package jp.main.taikun.insaneae.mixin.terminal;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.menu.me.common.MEStorageMenu;
import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.Set;
import jp.main.taikun.insaneae.terminal.TerminalBigAmounts;
import jp.main.taikun.insaneae.terminal.TerminalBigAmountsPacket;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * ターミナルがAE2の在庫を送った後に、longの上限に張り付いた品目の本当の量を送る。
 *
 * <p>AE2が在庫を読む呼び出し ({@code storage.getAvailableStacks()}) はACOが差し替えているので、
 * そこには割り込まず、送り終えた在庫 ({@code previousAvailableStacks}) を見る。</p>
 */
@Mixin(value = MEStorageMenu.class, remap = false)
public abstract class MEStorageMenuBigAmountsMixin {

    /** 数え直しはストレージを全部たどり直すので、毎tickではなくこの間隔にする。 */
    @Unique
    private static final int INSANEAE_INTERVAL = 10;

    @Shadow
    @Final
    protected MEStorage storage;

    @Shadow
    private KeyCounter previousAvailableStacks;

    @Unique
    private int insaneae$cooldown;

    @Unique
    private Map<AEKey, BigInteger> insaneae$sent = Map.of();

    @Inject(method = "broadcastChanges", at = @At("RETURN"))
    private void insaneae$sendBigAmounts(CallbackInfo ci) {
        MEStorageMenu menu = (MEStorageMenu) (Object) this;
        if (!(menu.getPlayer() instanceof ServerPlayer player) || insaneae$cooldown-- > 0) {
            return;
        }
        insaneae$cooldown = INSANEAE_INTERVAL;
        Set<AEKey> saturated = TerminalBigAmounts.saturatedKeys(previousAvailableStacks);
        Map<AEKey, BigInteger> amounts = saturated.isEmpty() ? Map.of() : insaneae$recount(saturated);
        if (!amounts.equals(insaneae$sent)) {
            insaneae$sent = amounts;
            TerminalBigAmountsPacket.send(player, menu.containerId, amounts);
        }
    }

    @Unique
    private Map<AEKey, BigInteger> insaneae$recount(Set<AEKey> keys) {
        if (!(storage instanceof NetworkStorageAccessor network)) {
            return TerminalBigAmounts.recount(List.of(storage), keys);
        }
        if (network.insaneae$mountsInUse()) {
            return insaneae$sent;
        }
        network.insaneae$setMountsInUse(true);
        try {
            return TerminalBigAmounts.recount(TerminalBigAmounts.flatten(network.insaneae$priorityInventory()), keys);
        } finally {
            network.insaneae$setMountsInUse(false);
        }
    }
}
