package jp.main.taikun.insaneae.testplots;

import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.CraftingSubmitErrorCode;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.StorageCell;
import appeng.core.definitions.AEBlocks;
import appeng.server.testplots.TestPlot;
import appeng.server.testworld.PlotBuilder;
import jp.main.taikun.insaneae.cell.CellKeyForms;
import jp.main.taikun.insaneae.cell.InsaneMeCellData;
import jp.main.taikun.insaneae.cell.InsaneMeCellInventory;
import jp.main.taikun.insaneae.cell.storage.CellContentStore;
import jp.main.taikun.insaneae.registries.ModCells;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Future;
//? if >=1.21 {
import appeng.server.testplots.TestPlotClass;
import java.util.List;
//?}

/** ほかの Mod がまとめたアイテムを、超次元 ME セルが元のアイテムと同じ中身として扱う仕組みの検証。 */
//? if >=1.21 {
@TestPlotClass
//?}
public final class CellKeyFormsPlots {

    private static final AEItemKey BASE = AEItemKey.of(Items.CLAY_BALL);
    private static final AEItemKey PACKED = AEItemKey.of(Items.CLAY);
    private static final AEItemKey PACKED_TWICE = AEItemKey.of(Items.TERRACOTTA);
    private static final BigInteger UNIT = BigInteger.valueOf(Integer.MAX_VALUE);
    private static final Map<AEKey, BigInteger> FORMS = new LinkedHashMap<>();
    private static final IActionSource SOURCE = IActionSource.empty();

    static {
        FORMS.put(BASE, BigInteger.ONE);
        FORMS.put(PACKED, UNIT);
        FORMS.put(PACKED_TWICE, UNIT.pow(2));
    }

    private static boolean registered;

    private CellKeyFormsPlots() {
    }

    private static void registerForms() {
        if (!registered) {
            registered = true;
            CellKeyForms.register(key -> FORMS.containsKey(key) ? FORMS : null);
        }
    }

    private static InsaneMeCellInventory open(ItemStack cell) {
        StorageCell inventory = StorageCells.getCellInventory(cell, null);
        return (InsaneMeCellInventory) inventory;
    }

    /** どの形で出し入れしても、保存されるのは元のキーの量だけになる。 */
    @TestPlot("insaneae_cell_key_forms")
    public static void forms(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.test(helper -> helper.succeedIf(() -> {
            registerForms();
            ItemStack stack = new ItemStack(ModCells.INSANE_ME_CELL.get());
            InsaneMeCellInventory cell = open(stack);
            cell.insert(PACKED_TWICE, 3, Actionable.MODULATE, SOURCE);
            cell.insert(BASE, 5, Actionable.MODULATE, SOURCE);
            BigInteger total = UNIT.pow(2).multiply(BigInteger.valueOf(3)).add(BigInteger.valueOf(5));
            helper.check(cell.contents().equals(Map.of(BASE, total)), "元のキーの量になっていない: " + cell.contents());

            KeyCounter shown = open(stack).getAvailableStacks();
            helper.check(shown.get(BASE) == Long.MAX_VALUE, "元のキーの表示: " + shown.get(BASE));
            helper.check(shown.get(PACKED) == 3L * Integer.MAX_VALUE, "1 段目の表示: " + shown.get(PACKED));
            helper.check(shown.get(PACKED_TWICE) == 3, "2 段目の表示: " + shown.get(PACKED_TWICE));

            long taken = cell.extract(PACKED, 7, Actionable.MODULATE, SOURCE);
            total = total.subtract(UNIT.multiply(BigInteger.valueOf(7)));
            helper.check(taken == 7 && cell.amount(BASE).equals(total), "1 段目で取り出した分だけ減っていない");
            helper.check(open(stack).getAvailableStacks().get(PACKED_TWICE) == 2, "2 段目が減っていない");
            helper.check(total.equals(InsaneMeCellData.summary(stack).total()), "要約の総数が違う");

            cell.extractBig(PACKED, total);
            helper.check(cell.amount(BASE).equals(BigInteger.valueOf(5)), "端数が残らない: " + cell.amount(BASE));
            helper.check(cell.extract(PACKED, 1, Actionable.MODULATE, SOURCE) == 0, "足りないのに取り出せた");
            cell.extract(BASE, 5, Actionable.MODULATE, SOURCE);
            helper.check(InsaneMeCellData.id(stack) == null, "空にしても UUID が残る");
        }));
    }

    /** 組が登録される前に、まとめた形のまま保存された分も、開いたときに元のキーに直る。 */
    @TestPlot("insaneae_cell_key_forms_migration")
    public static void migration(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.test(helper -> helper.succeedIf(() -> {
            registerForms();
            ItemStack stack = new ItemStack(ModCells.INSANE_ME_CELL.get());
            open(stack).insert(BASE, 10, Actionable.MODULATE, SOURCE);
            CellContentStore.get().getBig(InsaneMeCellData.id(stack)).amounts().put(PACKED, BigInteger.TWO);
            InsaneMeCellInventory cell = open(stack);
            BigInteger expected = UNIT.multiply(BigInteger.TWO).add(BigInteger.TEN);
            helper.check(cell.contents().equals(Map.of(BASE, expected)), "直っていない: " + cell.contents());
        }));
    }

    /**
     * 元のアイテムとまとめたアイテムの両方が要るクラフト。在庫は同じ中身なので、計算は足りると見るが
     * 実際には片方しか取り出せない。開始に失敗して、取り出した分が全部戻ること。
     */
    @TestPlot("insaneae_cell_key_forms_failed_craft")
    public static void failedCraft(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.cable("[0,3] 0 0");
        plot.blockEntity("1 0 1", AEBlocks.DRIVE, drive ->
                drive.getInternalInventory().addItems(new ItemStack(ModCells.INSANE_ME_CELL.get())));
        plot.block("2 0 1", AEBlocks.CRAFTING_STORAGE_1K);
        plot.blockEntity("3 0 1", AEBlocks.PATTERN_PROVIDER, provider ->
                provider.getLogic().getPatternInv().addItems(PatternDetailsHelper.encodeProcessingPattern(
                        //? if >=1.21 {
                        List.of(new GenericStack(BASE, 1), new GenericStack(PACKED, 1)),
                        List.of(new GenericStack(AEItemKey.of(Items.HEART_OF_THE_SEA), 1)))));
                        //?} else {
                        /*new GenericStack[] {new GenericStack(BASE, 1), new GenericStack(PACKED, 1)},
                        new GenericStack[] {new GenericStack(AEItemKey.of(Items.HEART_OF_THE_SEA), 1)})));
                        *///?}

        plot.test(helper -> {
            registerForms();
            AEItemKey output = AEItemKey.of(Items.HEART_OF_THE_SEA);
            var state = new Object() {
                Future<ICraftingPlan> plan;
            };
            // 計算は別のスレッドで動くので、ワールドを読む処理は先に済ませておく
            var requester = IActionSource.ofMachine((IActionHost) helper.getBlockEntity(new BlockPos(3, 0, 1)));
            var sequence = helper.startSequence();
            sequence.thenWaitUntil(() -> {
                IGrid grid = helper.getGrid(BlockPos.ZERO);
                helper.check(grid.getCraftingService().isCraftable(output)
                        && !grid.getCraftingService().getCpus().isEmpty(), "クラフトの準備が終わらない");
            });
            sequence.thenExecute(() -> helper.getGrid(BlockPos.ZERO).getStorageService().getInventory()
                    .insert(BASE, Integer.MAX_VALUE, Actionable.MODULATE, SOURCE));
            sequence.thenIdle(5);
            sequence.thenExecute(() -> state.plan = helper.getGrid(BlockPos.ZERO).getCraftingService()
                    .beginCraftingCalculation(helper.getLevel(), () -> requester, output, 1,
                            CalculationStrategy.REPORT_MISSING_ITEMS));
            sequence.thenWaitUntil(() -> helper.check(state.plan.isDone(), "計算が終わらない"));
            sequence.thenExecute(() -> {
                ICraftingPlan plan;
                try {
                    plan = state.plan.get();
                } catch (Exception failure) {
                    throw new GameTestAssertException("計算が例外で終わった: " + failure);
                }
                IGrid grid = helper.getGrid(BlockPos.ZERO);
                helper.check(!plan.simulation(), "計算の時点で足りないと分かった");
                var submitted = grid.getCraftingService().submitJob(plan, null, null, false, SOURCE);
                helper.check(submitted.errorCode() == CraftingSubmitErrorCode.MISSING_INGREDIENT,
                        "開始の結果が違う: " + submitted.errorCode());
                KeyCounter left = grid.getStorageService().getInventory().getAvailableStacks();
                helper.check(left.get(BASE) == Integer.MAX_VALUE && left.get(PACKED) == 1,
                        "取り出した分が戻っていない: " + left.get(BASE) + ", " + left.get(PACKED));
            });
            sequence.thenSucceed();
        });
    }
}
