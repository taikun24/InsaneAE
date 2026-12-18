package jp.main.taikun.insaneae.testplots;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.StorageCells;
import appeng.blockentity.misc.InscriberBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.blockentity.storage.IOPortBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import appeng.server.testplots.TestPlot;
import appeng.server.testworld.PlotBuilder;
import appeng.server.testworld.PlotTestHelper;
import java.math.BigInteger;
import jp.main.taikun.insaneae.cell.InsaneMeCellInventory;
import jp.main.taikun.insaneae.crafting.InsaneCraftingUnitType;
import jp.main.taikun.insaneae.registries.ModCells;
import jp.main.taikun.insaneae.registries.ModUpgrades;
import jp.main.taikun.insaneae.upgrade.InsaneSpeedCardType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//? if >=1.21 {
import appeng.server.testplots.TestPlotClass;
//?}

/**
 * 加速カードの倍率が機械に反映されているか。
 *
 * <p>走らせ方は {@link TestPlotSupport} を参照。</p>
 */
//? if >=1.21 {
@TestPlotClass
//?}
public final class SpeedCardPlots {

    private SpeedCardPlots() {
    }

    /**
     * インポートバス + 限界突破加速カードで「1 tick 1スタック」の壁が無いことの検証。
     *
     * <p>AE2のインポートバスは {@code ExternalStorageFacade} 経由で隣接インベントリの
     * 全スロットをlong量でまとめて抜くので、パイプの押し込みと違い
     * スタックサイズが速度の天井にならない。1活性化あたりの移動量は
     * {@code getOperationsPerTick} で、そこにうちの加速カードの倍率が掛かる。
     * この倍率は{@code IOBusPartMixin}で掛けている。WARPカード1枚の4096倍で20スタックが
     * まとめて動くことを見る。素のバスは1活性化1個なので、カード無しでは
     * この時間内に数個しか動かない)。</p>
     */
    @TestPlot("insaneae_import_bus_speed_card")
    public static void importBusSpeedCard(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.cable("0 0 0");
        plot.blockEntity("1 0 0", AEBlocks.DRIVE, drive -> drive.getInternalInventory().addItems(
                new ItemStack(ModCells.ITEM_CELLS.get(InsaneCraftingUnitType.STORAGE_1G).get())));
        plot.part("0 0 0", Direction.UP, AEParts.IMPORT_BUS,
                bus -> bus.getUpgrades().addItems(new ItemStack(
                        ModUpgrades.SPEED_CARDS.get(InsaneSpeedCardType.WARP).get())));

        final int stacks = 20;
        final long total = stacks * 64L;
        ItemStack[] chestContents = new ItemStack[stacks];
        for (int i = 0; i < stacks; i++) {
            chestContents[i] = new ItemStack(Items.IRON_INGOT, 64);
        }
        plot.chest("0 1 0", chestContents);

        plot.test(helper -> {
            var pos = new BlockPos(0, 0, 0);
            var sequence = helper.startSequence();

            // グリッドの起動とバスの活性化を、最短5 tick間隔で2〜3回ぶん待つ
            sequence.thenIdle(30);
            sequence.thenExecute(() -> {
                long inNetwork = countInNetwork(helper, Items.IRON_INGOT);
                helper.check(inNetwork == total,
                        stacks + " スタックがまとめて動いていない: " + inNetwork + " / " + total
                                + " (加速カードの倍率がインポートバスに効いていない)", pos);
            });

            sequence.thenSucceed();
        });
    }

    /** 刻印機の内部インベントリの枠番号。上、下、横の入力、横の出力をつないだもの。 */
    private static final int INSCRIBER_TOP = 0;
    private static final int INSCRIBER_INPUT = 2;
    private static final int INSCRIBER_OUTPUT = 3;

    /**
     * 刻印機の強制クールダウンを貫通することを確かめる。
     *
     * <p>AE2の刻印機は加工そのものが1 tickで終わっても、そのあとプレス動作の16 tickが
     * 必ず挟まる。つまり加速カードで速度値をいくら上げても16 tickに1個が上限で、
     * シリコン64個を刻むのに1000 tick以上かかる。{@code TickBoost} の追いtickが
     * 働いていれば、同じ1 tickのうちにその待ち時間ごと回してしまえる。</p>
     *
     * <p>40 tickで、グリッドの起動を含めて64個すべて刻めていれば貫通できている。</p>
     */
    @TestPlot("insaneae_inscriber_tick_burst")
    public static void inscriberTickBurst(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.cable("0 0 0");
        plot.blockEntity("1 0 0", AEBlocks.INSCRIBER, inscriber -> {
            inscriber.getUpgrades().addItems(new ItemStack(
                    ModUpgrades.SPEED_CARDS.get(InsaneSpeedCardType.WARP).get()));
            var inv = inscriber.getInternalInventory();
            inv.setItemDirect(INSCRIBER_TOP, AEItems.SILICON_PRESS.stack());
            inv.setItemDirect(INSCRIBER_INPUT, AEItems.SILICON.stack(64));
        });

        plot.test(helper -> {
            var pos = new BlockPos(1, 0, 0);
            var sequence = helper.startSequence();

            sequence.thenIdle(40);
            sequence.thenExecute(() -> {
                var inv = ((InscriberBlockEntity) helper.getBlockEntity(pos)).getInternalInventory();
                long made = inv.getStackInSlot(INSCRIBER_OUTPUT).getCount()
                        + countInNetwork(helper, AEItems.SILICON_PRINT.asItem());
                helper.check(inv.getStackInSlot(INSCRIBER_INPUT).isEmpty(),
                        "シリコンが刻み切れていない: 残り "
                                + inv.getStackInSlot(INSCRIBER_INPUT).getCount()
                                + " 個 (プレス動作の 16 tick を貫通できていない)", pos);
                helper.check(made == 64,
                        "刻印済みシリコンが 64 個できていない: " + made + " 個", pos);
            });

            sequence.thenSucceed();
        });
    }

    /**
     * 材料が少しずつ届くときも追いtickで遅くならないこと (issue #15)。
     *
     * <p>パターンプロバイダーからの搬入のように材料が1個ずつ届く場合、追いtickの途中で
     * 材料が尽きる。そのとき機械が返すSLEEP / SLOWERをそのままAE2へ返すと、
     * 仕事をした1回目のURGENTが上書きされてtick間隔が延びてしまう。</p>
     *
     * <p>毎tick、入力が空なら1個入れて出力を回収する。追いtickで1個を1 tickで
     * 刻み切れるので、200 tickあれば150個以上は刻めているはず。</p>
     */
    @TestPlot("insaneae_inscriber_trickle_feed")
    public static void inscriberTrickleFeed(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.cable("0 0 0");
        plot.blockEntity("1 0 0", AEBlocks.INSCRIBER, inscriber -> {
            inscriber.getUpgrades().addItems(new ItemStack(
                    ModUpgrades.SPEED_CARDS.get(InsaneSpeedCardType.WARP).get()));
            inscriber.getInternalInventory().setItemDirect(INSCRIBER_TOP, AEItems.SILICON_PRESS.stack());
        });

        final int feedTicks = 200;
        final int expected = 150;
        plot.test(helper -> {
            var pos = new BlockPos(1, 0, 0);
            long[] made = {0};
            var sequence = helper.startSequence();

            sequence.thenIdle(20);  // グリッドの起動
            sequence.thenExecuteFor(feedTicks, () -> {
                var inv = ((InscriberBlockEntity) helper.getBlockEntity(pos)).getInternalInventory();
                made[0] += inv.extractItem(INSCRIBER_OUTPUT, 64, false).getCount();
                if (inv.getStackInSlot(INSCRIBER_INPUT).isEmpty()) {
                    inv.insertItem(INSCRIBER_INPUT, AEItems.SILICON.stack(1), false);
                }
            });
            sequence.thenExecute(() -> helper.check(made[0] >= expected,
                    feedTicks + " tick で " + made[0] + " 個しか刻めていない (期待 " + expected
                            + " 個以上)。追い tick の戻り値で tick 間隔が延びている", pos));

            sequence.thenSucceed();
        }).maxTicks(feedTicks + 60);
    }

    /** 超次元加速カードでも、刻印機が追いtickで16 tickのプレス動作を貫通する。 */
    @TestPlot("insaneae_insane_card_inscriber")
    public static void insaneCardInscriber(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.cable("0 0 0");
        plot.blockEntity("1 0 0", AEBlocks.INSCRIBER, inscriber -> {
            inscriber.getUpgrades().addItems(new ItemStack(ModUpgrades.INSANE_ACCELERATION_CARD.get()));
            var inv = inscriber.getInternalInventory();
            inv.setItemDirect(INSCRIBER_TOP, AEItems.SILICON_PRESS.stack());
            inv.setItemDirect(INSCRIBER_INPUT, AEItems.SILICON.stack(64));
        });

        plot.test(helper -> {
            var pos = new BlockPos(1, 0, 0);
            var sequence = helper.startSequence();
            sequence.thenIdle(40);
            sequence.thenExecute(() -> {
                var inv = ((InscriberBlockEntity) helper.getBlockEntity(pos)).getInternalInventory();
                long made = inv.getStackInSlot(INSCRIBER_OUTPUT).getCount()
                        + countInNetwork(helper, AEItems.SILICON_PRINT.asItem());
                helper.check(made == 64, "刻印済みシリコンが 64 個できていない: " + made + " 個", pos);
            });
            sequence.thenSucceed();
        });
    }

    /**
     * 超次元加速カードを挿したIOポートが、超次元MEセルの中身をlongの上限を超える量のまま
     * ドライブの超次元MEセルへ移し、空になったセルを出力側へ送る。
     */
    @TestPlot("insaneae_insane_card_io_port_big")
    public static void insaneCardIoPortBig(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.blockEntity("0 0 0", AEBlocks.IO_PORT, port -> port.getUpgrades().addItems(
                new ItemStack(ModUpgrades.INSANE_ACCELERATION_CARD.get())));
        plot.blockEntity("1 0 0", AEBlocks.DRIVE, drive -> drive.getInternalInventory().addItems(
                new ItemStack(ModCells.INSANE_ME_CELL.get())));

        AEItemKey cobble = AEItemKey.of(Items.COBBLESTONE);
        BigInteger amount = BigInteger.valueOf(Long.MAX_VALUE).multiply(BigInteger.valueOf(3));
        plot.test(helper -> {
            var portPos = new BlockPos(0, 0, 0);
            var sequence = helper.startSequence();
            sequence.thenIdle(10);
            sequence.thenExecute(() -> {
                ItemStack cell = new ItemStack(ModCells.INSANE_ME_CELL.get());
                ((InsaneMeCellInventory) StorageCells.getCellInventory(cell, null)).insertBig(cobble, amount);
                IOPortBlockEntity port = (IOPortBlockEntity) helper.getBlockEntity(portPos);
                helper.check(port.getInternalInventory().insertItem(0, cell, false).isEmpty(),
                        "IO ポートにセルが入らない", portPos);
            });
            sequence.thenIdle(10);
            sequence.thenExecute(() -> {
                var drive = (DriveBlockEntity) helper.getBlockEntity(new BlockPos(1, 0, 0));
                var driveCell = (InsaneMeCellInventory) StorageCells.getCellInventory(
                        drive.getInternalInventory().getStackInSlot(0), null);
                helper.check(amount.equals(driveCell.amount(cobble)),
                        "ドライブのセルに移った量が違う: " + driveCell.amount(cobble), portPos);
                var portInv = ((IOPortBlockEntity) helper.getBlockEntity(portPos)).getInternalInventory();
                helper.check(portInv.getStackInSlot(0).isEmpty() && !portInv.getStackInSlot(6).isEmpty(),
                        "空になったセルが出力側へ移っていない", portPos);
            });
            sequence.thenSucceed();
        });
    }

    //? if >=1.21 {
    private static long countInNetwork(PlotTestHelper helper, Item item) {
    //?} else {
    /*private static long countInNetwork(PlotTestHelper helper,
            Item item) {
    *///?}
        var counter = new KeyCounter();
        helper.getGrid(BlockPos.ZERO).getStorageService().getInventory().getAvailableStacks(counter);
        return counter.get(AEItemKey.of(item));
    }
}
