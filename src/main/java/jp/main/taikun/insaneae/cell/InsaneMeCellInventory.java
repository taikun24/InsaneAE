package jp.main.taikun.insaneae.cell;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jp.main.taikun.insaneae.cell.storage.CellContentStore;
import jp.main.taikun.insaneae.terminal.TerminalBigAmounts;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * 超次元MEセルの在庫。中身は {@link CellContentStore} の表を直接読み書きする。
 *
 * <p>表は保存データと同じものなので、出し入れのたびにアイテムへ書き戻す必要が無い。
 * 書き出しはワールドの保存時にまとめて行われる。</p>
 *
 * <p>AE2のキーの在庫はlongなので、1種あたり {@code Long.MAX_VALUE} までしか見せない。
 * 同じキーを申告する別のセルとの合計が負に折り返さないよう、
 * 自分の申告で天井を越える分は足さない。</p>
 *
 * <p>ほかの Mod がまとめたアイテムの組 ({@link CellKeyForms}) は、元のキーの量だけを持つ。
 * 一覧には組のすべての形で出し、どの形で出し入れしても元のキーの量が増減する。</p>
 *
 * <p>保存データに届かない場所、つまりクライアントでは読み取り専用になり、何も見せない。</p>
 */
public class InsaneMeCellInventory implements StorageCell {

    private static final BigInteger LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE);

    private final ItemStack stack;
    @Nullable
    private final ISaveProvider host;
    @Nullable
    private final CellContentStore store;
    @Nullable
    private CellContentStore.BigEntry entry;
    /** 中身の総数。出し入れのたびに全部を足し直さずに済むよう、差分で持つ。 */
    private BigInteger total = BigInteger.ZERO;

    public InsaneMeCellInventory(ItemStack stack, @Nullable ISaveProvider host) {
        this.stack = stack;
        this.host = host;
        this.store = CellContentStore.get();
        UUID id = InsaneMeCellData.id(stack);
        this.entry = store != null && id != null ? store.getBig(id) : null;
        if (entry != null) {
            mergeForms(entry.amounts());
            // 要約を持たない前の版のセルにも、ドライブに挿した時点でツールチップを出す
            InsaneMeCellSummary summary = InsaneMeCellSummary.of(entry.amounts());
            total = summary.total();
            InsaneMeCellData.setSummary(stack, summary);
        }
    }

    /** 組を登録する Mod を入れる前に、まとめた形のまま保存した分を元のキーに直す。 */
    private void mergeForms(Map<AEKey, BigInteger> amounts) {
        if (CellKeyForms.isEmpty()) {
            return;
        }
        for (AEKey key : List.copyOf(amounts.keySet())) {
            CellKeyForms.Form form = CellKeyForms.of(key);
            if (!form.base().equals(key)) {
                amounts.merge(form.base(), amounts.remove(key).multiply(form.unit()), BigInteger::add);
                store.setDirty();
            }
        }
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        if (amount <= 0 || !canInsert(what)) {
            return 0;
        }
        if (mode == Actionable.MODULATE) {
            insertBig(what, BigInteger.valueOf(amount));
        }
        return amount;
    }

    public boolean canInsert(AEKey what) {
        return store != null && accepts(what);
    }

    /** longに収まらない量のまま入れる。入れられない品目なら何もしない ({@link #canInsert} で先に確かめること)。 */
    public void insertBig(AEKey what, BigInteger amount) {
        if (amount.signum() <= 0 || !canInsert(what)) {
            return;
        }
        if (entry == null) {
            UUID id = UUID.randomUUID();
            entry = store.createBig(id, stack.getItem());
            InsaneMeCellData.setId(stack, id);
        }
        CellKeyForms.Form form = CellKeyForms.of(what);
        BigInteger added = amount.multiply(form.unit());
        entry.amounts().merge(form.base(), added, BigInteger::add);
        total = total.add(added);
        changed();
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        if (amount <= 0) {
            return 0;
        }
        BigInteger take = amount(what).min(BigInteger.valueOf(amount));
        if (mode == Actionable.MODULATE) {
            extractBig(what, take);
        }
        return take.longValue();
    }

    public BigInteger amount(AEKey what) {
        if (entry == null) {
            return BigInteger.ZERO;
        }
        CellKeyForms.Form form = CellKeyForms.of(what);
        return entry.amounts().getOrDefault(form.base(), BigInteger.ZERO).divide(form.unit());
    }

    /**
     * 保存データの表そのもの。空のセルではnull。
     *
     * <p>ACO 3.x は表の同一性で「同じ中身を別のドライブが二重に数えていないか」を見るので、写しではなく実物を返す。
     * 書き換えには使わないこと。</p>
     */
    @Nullable
    public Map<AEKey, BigInteger> liveAmounts() {
        return entry != null ? entry.amounts() : null;
    }

    /** 中身の写し。出し入れしながら回しても壊れない。 */
    public Map<AEKey, BigInteger> contents() {
        return entry != null ? new LinkedHashMap<>(entry.amounts()) : Map.of();
    }

    /** longに収まらない量のまま取り出す。 */
    public BigInteger extractBig(AEKey what, BigInteger amount) {
        BigInteger take = amount(what).min(amount);
        if (take.signum() <= 0) {
            return BigInteger.ZERO;
        }
        Map<AEKey, BigInteger> amounts = entry.amounts();
        CellKeyForms.Form form = CellKeyForms.of(what);
        BigInteger removed = take.multiply(form.unit());
        BigInteger left = amounts.get(form.base()).subtract(removed);
        if (left.signum() == 0) {
            amounts.remove(form.base());
        } else {
            amounts.put(form.base(), left);
        }
        total = total.subtract(removed);
        if (amounts.isEmpty()) {
            forget();
        }
        changed();
        return take;
    }

    /**
     * 中身の入ったセルは入れさせない。AE2のセルと同じ決まりで、入れ子にすると
     * 中のセルごと復元できなくなる。
     */
    private static boolean accepts(AEKey what) {
        if (what instanceof AEItemKey itemKey) {
            StorageCell inner = StorageCells.getCellInventory(itemKey.toStack(), null);
            return inner == null || inner.canFitInsideCell();
        }
        return true;
    }

    /** 空になったら保存データからもアイテムからも消す。UUIDが残ると新品と重ならない。 */
    private void forget() {
        UUID id = InsaneMeCellData.id(stack);
        if (id != null && store != null) {
            store.removeBig(id);
        }
        InsaneMeCellData.clearId(stack);
        entry = null;
        total = BigInteger.ZERO;
    }

    private void changed() {
        if (entry != null) {
            InsaneMeCellData.setSummary(stack, new InsaneMeCellSummary(entry.amounts().size(), total));
        }
        if (store != null) {
            store.setDirty();
        }
        if (host != null) {
            host.saveChanges();
        }
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        if (entry == null) {
            return;
        }
        for (Map.Entry<AEKey, BigInteger> content : entry.amounts().entrySet()) {
            if (CellKeyForms.isEmpty()) {
                report(out, content.getKey(), content.getValue());
                continue;
            }
            CellKeyForms.of(content.getKey()).all().forEach((key, unit) ->
                    report(out, key, content.getValue().divide(unit)));
        }
    }

    private static void report(KeyCounter out, AEKey key, BigInteger amount) {
        long reported = amount.min(LONG_MAX).longValue();
        long headroom = Long.MAX_VALUE - Math.max(out.get(key), 0L);
        long add = Math.min(reported, headroom);
        if (add > 0) {
            out.add(key, add);
        }
        if (TerminalBigAmounts.collecting() && amount.compareTo(BigInteger.valueOf(add)) > 0) {
            TerminalBigAmounts.hidden(key, amount.subtract(BigInteger.valueOf(add)));
        }
    }

    @Override
    public boolean isPreferredStorageFor(AEKey what, IActionSource source) {
        return entry != null && entry.amounts().containsKey(CellKeyForms.of(what).base());
    }

    @Override
    public CellState getStatus() {
        return InsaneMeCellData.id(stack) == null ? CellState.EMPTY : CellState.NOT_EMPTY;
    }

    @Override
    public double getIdleDrain() {
        return 0;
    }

    @Override
    public boolean canFitInsideCell() {
        return InsaneMeCellData.id(stack) == null;
    }

    @Override
    public Component getDescription() {
        return stack.getHoverName();
    }

    @Override
    public void persist() {
        // 中身は保存データの表そのものなので、書き戻す物が無い
    }
}
