package jp.main.taikun.insaneae.integration.aco.v5;

import appeng.api.stacks.AEKey;
import appeng.api.storage.cells.ISaveProvider;
import com.syaru.ae2craftingoptimizer.api.InfinityCellView;
import com.syaru.ae2craftingoptimizer.api.TrackedCell;
import com.syaru.ae2craftingoptimizer.runtime.TrackedCellState;
import java.math.BigInteger;
import java.util.Collections;
import java.util.Map;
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
        // 台帳は変わった品目だけ数え直すので、出し入れのたびに知らせる
        state.onMutation(what);
    }

    @Override
    public BigInteger extractBig(AEKey what, BigInteger amount) {
        BigInteger taken = super.extractBig(what, amount);
        if (taken.signum() > 0) {
            state.onMutation(what);
        }
        return taken;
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
        return live != null ? Collections.unmodifiableMap(live) : Map.of();
    }
}
