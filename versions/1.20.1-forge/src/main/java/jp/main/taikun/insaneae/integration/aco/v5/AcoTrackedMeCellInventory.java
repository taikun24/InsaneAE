package jp.main.taikun.insaneae.integration.aco.v5;

import appeng.api.stacks.AEKey;
import appeng.api.storage.cells.ISaveProvider;
import com.syaru.ae2craftingoptimizer.api.InfinityCellView;
import com.syaru.ae2craftingoptimizer.api.TrackedCell;
import com.syaru.ae2craftingoptimizer.runtime.TrackedCellState;
import java.math.BigInteger;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import jp.main.taikun.insaneae.cell.CellKeyForms;
import jp.main.taikun.insaneae.cell.InsaneMeCellInventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * ACO 3.x に 922 京を超える中身を数えさせる超次元 ME セル。ACO 3.x が居るときだけ {@link AcoV5Cells} が作る。
 *
 * <p>Mixin で生やさずにサブクラスにしているのは、ACO 3.x がよその Mixin の当たったセルを
 * 台帳から外す ({@code ForeignMixins.ledgerVetoed}) ため。</p>
 */
final class AcoTrackedMeCellInventory extends InsaneMeCellInventory implements TrackedCell, InfinityCellView {

    private final TrackedCellState state = new TrackedCellState();

    AcoTrackedMeCellInventory(ItemStack stack, @Nullable ISaveProvider host) {
        super(stack, host);
    }

    @Override
    public void insertBig(AEKey what, BigInteger amount) {
        super.insertBig(what, amount);
        changed(what);
    }

    @Override
    public BigInteger extractBig(AEKey what, BigInteger amount) {
        BigInteger taken = super.extractBig(what, amount);
        if (taken.signum() > 0) {
            changed(what);
        }
        return taken;
    }

    /** 台帳は変わった品目だけ数え直すので、出し入れのたびに、同じ中身を表すキーをすべて知らせる。 */
    private void changed(AEKey what) {
        CellKeyForms.of(what).all().keySet().forEach(state::onMutation);
    }

    @Override
    public TrackedCellState aco$trackState() {
        return state;
    }

    @Override
    public long aco$listedAmount(AEKey key) {
        return AcoV5Cells.clamp(amount(key));
    }

    @Override
    public Object aco$storeIdentity() {
        Map<AEKey, BigInteger> live = liveAmounts();
        return live != null ? live : this;
    }

    @Override
    public boolean aco$holds(AEKey key) {
        return amount(key).signum() > 0;
    }

    @Override
    public BigInteger aco$exactAmount(AEKey key) {
        return amount(key);
    }

    @Override
    public Map<AEKey, BigInteger> aco$uncachedRows() {
        Map<AEKey, BigInteger> live = liveAmounts();
        if (live == null) {
            return Map.of();
        }
        if (CellKeyForms.isEmpty()) {
            return Collections.unmodifiableMap(live);
        }
        Map<AEKey, BigInteger> rows = new LinkedHashMap<>();
        live.forEach((base, amount) -> CellKeyForms.of(base).all().forEach((key, unit) -> {
            BigInteger count = amount.divide(unit);
            if (count.signum() > 0) {
                rows.put(key, count);
            }
        }));
        return rows;
    }
}
