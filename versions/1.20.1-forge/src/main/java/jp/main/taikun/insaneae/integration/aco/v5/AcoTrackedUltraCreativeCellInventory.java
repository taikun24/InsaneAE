package jp.main.taikun.insaneae.integration.aco.v5;

import appeng.api.stacks.AEKey;
import com.syaru.ae2craftingoptimizer.api.InfinityCellView;
import com.syaru.ae2craftingoptimizer.api.TrackedCell;
import com.syaru.ae2craftingoptimizer.runtime.TrackedCellState;
import java.math.BigInteger;
import java.util.Collections;
import java.util.Map;
import jp.main.taikun.insaneae.cell.InsaneUltraCreativeCellInventory;
import net.minecraft.world.item.ItemStack;

/**
 * ACO 3.x に、名乗っている BigInteger の在庫を数えさせる超強化クリエイティブセル。
 * {@link AcoTrackedMeCellInventory} と同じ理由でサブクラスにしている。
 *
 * <p>クリエイティブなので出し入れで量が変わらず、台帳へ変化を知らせる必要も無い。</p>
 */
final class AcoTrackedUltraCreativeCellInventory extends InsaneUltraCreativeCellInventory
        implements TrackedCell, InfinityCellView {

    private final TrackedCellState state = new TrackedCellState();

    AcoTrackedUltraCreativeCellInventory(ItemStack stack) {
        super(stack);
    }

    @Override
    public TrackedCellState aco$trackState() {
        return state;
    }

    @Override
    public long aco$listedAmount(AEKey key) {
        return configured.contains(key) ? Long.MAX_VALUE : 0;
    }

    @Override
    public Object aco$storeIdentity() {
        return this;
    }

    @Override
    public boolean aco$holds(AEKey key) {
        return configured.contains(key);
    }

    @Override
    public BigInteger aco$exactAmount(AEKey key) {
        return configured.contains(key) ? exactAmount() : BigInteger.ZERO;
    }

    @Override
    public Map<AEKey, BigInteger> aco$uncachedRows() {
        return Collections.unmodifiableMap(insaneae$exactAmounts());
    }
}
