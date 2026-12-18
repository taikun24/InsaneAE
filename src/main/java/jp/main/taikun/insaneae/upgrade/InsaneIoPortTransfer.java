package jp.main.taikun.insaneae.upgrade;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.IGrid;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.storage.IStorageService;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.api.storage.StorageHelper;
import appeng.api.storage.cells.StorageCell;
import appeng.me.storage.DriveWatcher;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import jp.main.taikun.insaneae.cell.InsaneMeCellInventory;
import jp.main.taikun.insaneae.mixin.terminal.NetworkStorageAccessor;
import jp.main.taikun.insaneae.terminal.TerminalBigAmounts;

/**
 * 超次元加速カードを挿したIOポートの搬入出。1 tickで動かせるだけ動かす。
 *
 * <p>IOポートのセルとネットワークのドライブのセルが両方とも超次元MEセルなら、
 * AE2のlongの出し入れを通さず、BigIntegerの量のまま1回で移す。
 * それ以外は、longの上限ずつ繰り返し移す。</p>
 */
public final class InsaneIoPortTransfer {

    /**
     * longの量で移す回数の上限。超次元MEセルの中身を普通のセルへ移すときは、
     * 1回で移せるのがlongの上限までなので、回数を抑えないと1 tickが終わらない。
     */
    private static final int MAX_LONG_MOVES = 1024;

    private InsaneIoPortTransfer() {
    }

    /** @return 何か動かせたか */
    public static boolean transfer(IGrid grid, StorageCell cell, boolean toNetwork, IActionSource source) {
        IStorageService storage = grid.getStorageService();
        IEnergyService energy = grid.getEnergyService();
        MEStorage network = storage.getInventory();
        boolean moved = false;
        if (cell instanceof InsaneMeCellInventory bigCell) {
            moved = moveBig(network, bigCell, toNetwork, energy, source);
        }

        MEStorage from = toNetwork ? cell : network;
        MEStorage to = toNetwork ? network : cell;
        KeyCounter available = toNetwork ? cell.getAvailableStacks() : storage.getCachedInventory();
        List<AEKey> keys = new ArrayList<>();
        for (Object2LongMap.Entry<AEKey> entry : available) {
            if (entry.getLongValue() > 0) {
                keys.add(entry.getKey());
            }
        }
        int moves = MAX_LONG_MOVES;
        for (AEKey key : keys) {
            while (moves > 0) {
                moves--;
                long possible = to.insert(key, Long.MAX_VALUE, Actionable.SIMULATE, source);
                if (possible <= 0) {
                    break;
                }
                long taken = from.extract(key, possible, Actionable.MODULATE, source);
                if (taken <= 0) {
                    break;
                }
                long inserted = StorageHelper.poweredInsert(energy, to, key, taken, source);
                if (inserted < taken) {
                    from.insert(key, taken - inserted, Actionable.MODULATE, source);
                }
                if (inserted <= 0) {
                    return moved;  // 電力切れ。他の品目でも同じ
                }
                moved = true;
                if (taken < possible) {
                    break;  // この品目は移し終えた
                }
            }
            if (moves <= 0) {
                break;
            }
        }
        return moved;
    }

    /**
     * ネットワークのドライブに挿さった超次元MEセルとの間で、BigIntegerのまま移す。
     * 入れるときは優先度の高いセルから、取り出すときはAE2と同じく低いセルから。
     */
    private static boolean moveBig(MEStorage network, InsaneMeCellInventory portCell, boolean toNetwork,
            IEnergyService energy, IActionSource source) {
        // 申告や出し入れの最中に呼ばれることは無いはずだが、AE2が中断中の印を立てているなら触らない
        if (!(network instanceof NetworkStorageAccessor accessor) || accessor.insaneae$mountsInUse()) {
            return false;
        }
        List<MEStorage> mounts = TerminalBigAmounts.flatten(accessor.insaneae$priorityInventory());
        if (!toNetwork) {
            Collections.reverse(mounts);
        }
        boolean moved = false;
        for (MEStorage mount : mounts) {
            if (!(mount instanceof DriveWatcher watcher)
                    || !(watcher.getCell() instanceof InsaneMeCellInventory driveCell)
                    || driveCell == portCell) {
                continue;
            }
            InsaneMeCellInventory from = toNetwork ? portCell : driveCell;
            InsaneMeCellInventory to = toNetwork ? driveCell : portCell;
            for (Map.Entry<AEKey, BigInteger> content : from.contents().entrySet()) {
                AEKey key = content.getKey();
                // ドライブ側のセルの区分けは、包んでいるAE2のクラスに1個だけ試させて確かめる
                boolean allowed = toNetwork
                        ? watcher.insert(key, 1, Actionable.SIMULATE, source) > 0
                        : watcher.extract(key, 1, Actionable.SIMULATE, source) > 0;
                if (!allowed || !to.canInsert(key)) {
                    continue;
                }
                BigInteger amount = payEnergy(energy, key, content.getValue());
                if (amount.signum() <= 0) {
                    return moved;
                }
                to.insertBig(key, from.extractBig(key, amount));
                moved = true;
            }
        }
        return moved;
    }

    /**
     * AE2の {@code StorageHelper.poweredInsert} と同じ電力 (1操作あたり1 AE) を払い、払えた分の量を返す。
     */
    private static BigInteger payEnergy(IEnergyService energy, AEKey key, BigInteger amount) {
        double factor = Math.max(1.0, key.getAmountPerOperation());
        double needed = amount.doubleValue() / factor;
        double available = energy.extractAEPower(needed, Actionable.SIMULATE, PowerMultiplier.CONFIG);
        if (!(available > 0)) {
            return BigInteger.ZERO;
        }
        BigInteger affordable = available >= needed
                ? amount
                : new BigDecimal(available * factor).toBigInteger().min(amount);
        if (affordable.signum() > 0) {
            energy.extractAEPower(affordable.doubleValue() / factor, Actionable.MODULATE, PowerMultiplier.CONFIG);
        }
        return affordable;
    }
}
