package jp.main.taikun.insaneae.testplots;

import static jp.main.taikun.insaneae.testplots.TestPlotSupport.processingPattern;

import appeng.api.config.Actionable;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.pathing.ChannelMode;
import appeng.api.parts.BusSupport;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.upgrades.Upgrades;
import appeng.api.util.AECableType;
import appeng.api.util.AEColor;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import appeng.core.definitions.ItemDefinition;
import appeng.me.service.PathingService;
import appeng.parts.p2p.MEP2PTunnelPart;
import appeng.parts.storagebus.StorageBusPart;
import appeng.server.testplots.CraftingPatternHelper;
import appeng.server.testplots.P2PPlotHelper;
import appeng.server.testplots.TestPlot;
import appeng.server.testworld.PlotBuilder;
import appeng.server.testworld.PlotTestHelper;
import jp.main.taikun.insaneae.crafting.InsaneCraftingUnitType;
import jp.main.taikun.insaneae.iface.InsaneInterfaceBlockEntity;
import jp.main.taikun.insaneae.iface.InsaneInterfacePart;
import jp.main.taikun.insaneae.network.CompressedCablePart;
import jp.main.taikun.insaneae.network.HyperCablePart;
import jp.main.taikun.insaneae.network.HyperNetwork;
import jp.main.taikun.insaneae.provider.InsanePatternProviderBlockEntity;
import jp.main.taikun.insaneae.provider.InsanePatternProviderLogic;
import jp.main.taikun.insaneae.provider.InsanePatternProviderPart;
import jp.main.taikun.insaneae.quantum.QuantumCpuBlockEntity;
import jp.main.taikun.insaneae.registries.ModBlocks;
import jp.main.taikun.insaneae.registries.ModCells;
import jp.main.taikun.insaneae.registries.ModParts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.List;
import java.util.function.ToIntFunction;
//? if >=1.21 {
import appeng.api.AECapabilities;
import appeng.server.testplots.TestPlotClass;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.registries.DeferredItem;
//?}
//? if <1.21 {
/*import appeng.api.behaviors.GenericInternalInventory;
import appeng.api.networking.GridHelper;
import appeng.capabilities.Capabilities;
import appeng.me.helpers.IGridConnectedBlockEntity;
import appeng.menu.locator.MenuLocators;
import gripe._90.megacells.definition.MEGAItems;
import jp.main.taikun.insaneae.menu.InsaneInterfaceMenu;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.registries.ForgeRegistries;
import net.neoforged.neoforge.registries.RegistryObject;
*///?}

/**
 * ケーブル・部品・インターフェイス・チャンネルなど、グリッドまわりの検証。
 *
 * <p>走らせ方は {@link TestPlotSupport} を参照。</p>
 */
//? if >=1.21 {
@TestPlotClass
//?}
public final class NetworkPlots {

    private NetworkPlots() {
    //? if >=1.21 {
    }

    /**
     * 自作のMEストレージセルにアップグレードカードが挿せることを確かめる。
     *
     * <p>どのカードを挿せるかは {@code Upgrades.add} での登録がすべてで、
     * 登録が無いとセルワークベンチが何も受け付けない
     * 「追加されたセルに拡張カードを挿せない」不具合の回帰テスト。
     * ワールドは使わないが、他のプロットと同じ場所で走らせる。</p>
     */
    @TestPlot("insaneae_cell_upgrades")
    public static void cellUpgrades(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.test(helper -> helper.succeedIf(() -> {
            var itemCell = ModCells.ITEM_CELLS.get(InsaneCraftingUnitType.STORAGE_1G).get();
            var fluidCell = ModCells.FLUID_CELLS.get(InsaneCraftingUnitType.STORAGE_1G).get();
            var portable = ModCells.PORTABLE_ITEM_CELLS.get(InsaneCraftingUnitType.STORAGE_1G).get();

            helper.check(Upgrades.getMaxInstallable(
                            AEItems.FUZZY_CARD, itemCell) > 0,
                    "アイテムセルにあいまいカードを登録していない");
            helper.check(Upgrades.getMaxInstallable(
                            AEItems.VOID_CARD, itemCell) > 0,
                    "アイテムセルに超過破棄カードを登録していない");
            helper.check(Upgrades.getMaxInstallable(
                            AEItems.INVERTER_CARD, fluidCell) > 0,
                    "液体セルに白黒リストカードを登録していない");
            helper.check(Upgrades.getMaxInstallable(
                            AEItems.EQUAL_DISTRIBUTION_CARD, fluidCell) > 0,
                    "液体セルに均等配分カードを登録していない");
            helper.check(Upgrades.getMaxInstallable(
                            AEItems.ENERGY_CARD, portable) == 2,
                    "ポータブルセルにエネルギーカード ×2 を登録していない");
            // MEGA CellsのGreater Energy Card。MEGAが自分のポータブルセルにしているのと同じ ×2
            helper.check(Upgrades.getMaxInstallable(
                            gripe._90.megacells.definition.MEGAItems.GREATER_ENERGY_CARD, portable) == 2,
                    "ポータブルセルに Greater Energy Card ×2 を登録していない");
            var portableFluid = ModCells.PORTABLE_FLUID_CELLS.get(InsaneCraftingUnitType.STORAGE_1G).get();
            helper.check(Upgrades.getMaxInstallable(
                            gripe._90.megacells.definition.MEGAItems.GREATER_ENERGY_CARD, portableFluid) == 2,
                    "ポータブル液体セルに Greater Energy Card ×2 を登録していない");
        }));
    //?}
    }

    /**
     * パターンの受け入れルールを確かめる。
     *
     * <ol>
     *   <li>特大パターンプロバイダーはQuantum CPUと同じ1620枠あること。</li>
     *   <li>特大パターンプロバイダーは加工・クラフト両方のパターンを受けること。</li>
     *   <li>Quantum CPUは加工パターンを受け付けないこと
     *       {@code QuantumCpuLogic}のフィルタによる。クラフトパターンは受ける。</li>
     * </ol>
     */
    @TestPlot("insaneae_pattern_acceptance")
    public static void patternAcceptance(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.cable("[0,2] 0 0");
        plot.blockState("1 0 0", ModBlocks.QUANTUM_CPU.get().defaultBlockState());
        plot.blockState("2 0 0", ModBlocks.INSANE_PATTERN_PROVIDER.get().defaultBlockState());

        plot.test(helper -> {
            var sequence = helper.startSequence();

            sequence.thenExecute(() -> {
                var level = helper.getLevel();
                ItemStack processing = processingPattern(Items.IRON_INGOT, 2, Items.COPPER_INGOT, 1);
                // 原木 → 板材 (shapeless)。Quantum CPUが自分で組めるパターンの代表
                ItemStack crafting = CraftingPatternHelper.encodeShapelessCraftingRecipe(level,
                        new ItemStack(Items.OAK_LOG));

                var provider = (InsanePatternProviderBlockEntity) helper.getBlockEntity(new BlockPos(2, 0, 0));
                var providerPatterns = provider.getLogic().getPatternInv();
                helper.check(providerPatterns.size() == QuantumCpuBlockEntity.PATTERN_SLOTS,
                        "特大パターンプロバイダーの枠数が " + QuantumCpuBlockEntity.PATTERN_SLOTS
                                + " ではない: " + providerPatterns.size());
                helper.check(providerPatterns.addItems(processing.copy()).isEmpty(),
                        "特大パターンプロバイダーが加工パターンを受け付けない");
                helper.check(providerPatterns.addItems(crafting.copy()).isEmpty(),
                        "特大パターンプロバイダーがクラフトパターンを受け付けない");

                var cpu = (QuantumCpuBlockEntity) helper.getBlockEntity(new BlockPos(1, 0, 0));
                var cpuPatterns = cpu.getLogic().getPatternInv();
                helper.check(!cpuPatterns.addItems(processing.copy()).isEmpty(),
                        "Quantum CPU が加工パターンを受け付けてしまった");
                helper.check(cpuPatterns.addItems(crafting.copy()).isEmpty(),
                        "Quantum CPU がクラフトパターンまで弾いている");
            });

            sequence.thenSucceed();
        });
    }

    /**
     * 自前のブロックがMEネットワークに繋がることを確かめる。
     *
     * <p>NeoForgeのcapabilityはBlockEntityTypeごとの登録制で、AE2のクラス
     * {@code CraftingBlockEntity}などをそのまま使っていても
     * 型が自前ならAE2の一括登録には入らない。
     * {@code AECapabilities.IN_WORLD_GRID_NODE_HOST} を登録し忘れると
     * {@code GridHelper.getNodeHost}は{@code Level#getCapability}を一度引くだけなので、ノードを見つけられず、
     * 周りから見てただの石ころになる。{@code ModCapabilities} が抜けたときの回帰テスト。</p>
     */
    //? if >=1.21 {
    @TestPlot("insaneae_grid_connection")
    public static void gridConnection(PlotBuilder plot) {
    //?} else {
    /*@TestPlot("insaneae_cell_upgrades")
    public static void cellUpgrades(PlotBuilder plot) {
    *///?}
        plot.creativeEnergyCell("0 -1 0");
    //? if >=1.21 {
        plot.cable("[0,6] 0 0");
        // ケーブルの上に自前のブロックを1つずつ載せる。階層があるものは最下段で代表させる
        plot.blockState(new BlockPos(0, 1, 0), ModBlocks.allCraftingBlocks().get(0).defaultBlockState());
        plot.blockState(new BlockPos(1, 1, 0), ModBlocks.QUANTUM_CPU.get().defaultBlockState());
        plot.blockState(new BlockPos(2, 1, 0), ModBlocks.allEnergyCells().get(0).defaultBlockState());
        plot.blockState(new BlockPos(3, 1, 0), ModBlocks.allSolarPanels().get(0).defaultBlockState());
        plot.blockState(new BlockPos(4, 1, 0), ModBlocks.IMPROVED_CHARGER.get().defaultBlockState());
        plot.blockState(new BlockPos(5, 1, 0), ModBlocks.INSANE_INTERFACE.get().defaultBlockState());
        plot.blockState(new BlockPos(6, 1, 0), ModBlocks.INSANE_PATTERN_PROVIDER.get().defaultBlockState());

        plot.test(helper -> {
            var sequence = helper.startSequence();

            // グリッドが組み上がるまで少し待つ
            sequence.thenIdle(5);
            sequence.thenExecute(() -> {
                IGrid grid = helper.getGrid(new BlockPos(0, 0, 0));
                for (int x = 0; x <= 6; x++) {
                    checkOnGrid(helper, new BlockPos(x, 1, 0), grid);
                }
            });

            sequence.thenSucceed();
        });
    //?} else {
        /*plot.test(helper -> helper.succeedIf(() -> {
            var itemCell = ModCells.ITEM_CELLS.get(InsaneCraftingUnitType.STORAGE_1G).get();
            var fluidCell = ModCells.FLUID_CELLS.get(InsaneCraftingUnitType.STORAGE_1G).get();
            var portable = ModCells.PORTABLE_ITEM_CELLS.get(InsaneCraftingUnitType.STORAGE_1G).get();

            helper.check(Upgrades.getMaxInstallable(
                            AEItems.FUZZY_CARD, itemCell) > 0,
                    "アイテムセルにあいまいカードを登録していない");
            helper.check(Upgrades.getMaxInstallable(
                            AEItems.VOID_CARD, itemCell) > 0,
                    "アイテムセルに超過破棄カードを登録していない");
            helper.check(Upgrades.getMaxInstallable(
                            AEItems.INVERTER_CARD, fluidCell) > 0,
                    "液体セルに白黒リストカードを登録していない");
            helper.check(Upgrades.getMaxInstallable(
                            AEItems.EQUAL_DISTRIBUTION_CARD, fluidCell) > 0,
                    "液体セルに均等配分カードを登録していない");
            helper.check(Upgrades.getMaxInstallable(
                            AEItems.ENERGY_CARD, portable) == 2,
                    "ポータブルセルにエネルギーカード ×2 を登録していない");
            // MEGA CellsのGreater Energy Card。MEGAが自分のポータブルセルにしているのと同じ ×2
            helper.check(Upgrades.getMaxInstallable(
                            MEGAItems.GREATER_ENERGY_CARD, portable) == 2,
                    "ポータブルセルに Greater Energy Card ×2 を登録していない");
            var portableFluid = ModCells.PORTABLE_FLUID_CELLS.get(InsaneCraftingUnitType.STORAGE_1G).get();
            helper.check(Upgrades.getMaxInstallable(
                            MEGAItems.GREATER_ENERGY_CARD, portableFluid) == 2,
                    "ポータブル液体セルに Greater Energy Card ×2 を登録していない");
        }));
    }

    /^*
     * 超特大インターフェイスの画面が開くこと。「開けない」報告の再現テスト。
     *
     * <p>FakePlayerはパケットを捨てるだけの接続を持つので、サーバ側の
     * メニュー構築を、{@code NetworkHooks.openScreen}からコンストラクタでのスロット構築まで
     * ヘッドレスで検証できる。クライアント側の画面クラスと
     * スタイルJSONは、ここでは検証できない。</p>
     ^/
    @TestPlot("insaneae_interface_menu_opens")
    public static void interfaceMenuOpens(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.cable("0 0 0");
        plot.blockState("1 0 0", ModBlocks.INSANE_INTERFACE.get().defaultBlockState());

        plot.test(helper -> helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    var be = (InsaneInterfaceBlockEntity) helper.getBlockEntity(new BlockPos(1, 0, 0));
                    var player = FakePlayerFactory
                            .getMinecraft(helper.getLevel());
                    be.openMenu(player, MenuLocators.forBlockEntity(be));
                    helper.check(
                            player.containerMenu instanceof InsaneInterfaceMenu,
                            "画面が開かなかった: containerMenu = "
                                    + player.containerMenu.getClass().getName());
                    player.closeContainer();
                })
                .thenSucceed());
    *///?}
    }

    /**
     * 超特大インターフェイスの枠数・1枠の上限・longのまとめ受けを確かめる。
     *
     * <p>見ているのは3点。</p>
     * <ol>
     *   <li>{@code GENERIC_INTERNAL_INV} が出ていて81枠あること
     *       出ていないと、外の機械から中身が見えない。</li>
     *   <li>1枠の上限が {@code Integer.MAX_VALUE} = 21億であること。
     *       容量を上げるだけではアイテムはスタック数 (64) で頭打ちになるので、
     *       {@code ConfigInventoryAccessor} (allowOverstacking) が反映されているかの回帰テストでもある。</li>
     *   <li>1枠に入り切らない量を1回で入れても取りこぼさないこと。
     *       Mekanism系の化学物質はlongで来るので、ここで頭打ちにすると
     *       溢れたぶんが機械側に押し戻されるので、{@code InterfaceOverflowInventory} で受ける。</li>
     * </ol>
     */
    @TestPlot("insaneae_insane_interface")
    public static void insaneInterface(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.cable("[0,2] 0 0");
        // 21億を超える量を受け止められる在庫が要るので、自前の1Gセルを1枚積む
        plot.blockEntity("1 0 0", AEBlocks.DRIVE, drive -> drive.getInternalInventory().addItems(
                new ItemStack(ModCells.ITEM_CELLS.get(InsaneCraftingUnitType.STORAGE_1G).get())));
        plot.blockState("2 0 0", ModBlocks.INSANE_INTERFACE.get().defaultBlockState());

        // intに収まらない量を1回で流し込む
        final long inserted = 3_000_000_000L;

        plot.test(helper -> {
            var pos = new BlockPos(2, 0, 0);
            var state = new Object() {
                long accepted;
            };
            var sequence = helper.startSequence();

            // グリッドの起動を待つ。チャネル割り当てまで
            sequence.thenIdle(10);

            sequence.thenExecute(() -> {
                //? if >=1.21 {
                var inv = helper.getCapability(pos, AECapabilities.GENERIC_INTERNAL_INV, null);
                //?} else {
                /*var inv = genericInv(helper, pos);
                *///?}
                helper.check(inv != null,
                        "超特大インターフェイスが GENERIC_INTERNAL_INV を公開していない", pos);
                helper.check(inv.size() == InsaneInterfaceBlockEntity.SLOTS,
                        "枠数が " + InsaneInterfaceBlockEntity.SLOTS + " ではない: " + inv.size(), pos);
                helper.check(inv.getCapacity(AEKeyType.items()) == InsaneInterfaceBlockEntity.MAX_PER_SLOT,
                        "1 枠の容量が違う: " + inv.getCapacity(AEKeyType.items()), pos);
                helper.check(inv.getMaxAmount(AEItemKey.of(Items.IRON_INGOT))
                                == InsaneInterfaceBlockEntity.MAX_PER_SLOT,
                        "1 枠に入るアイテム数がスタック数で頭打ちになっている: "
                                + inv.getMaxAmount(AEItemKey.of(Items.IRON_INGOT))
                                + " (allowOverstacking が効いていない)", pos);
                //? if >=1.21 {
                helper.check(helper.getCapability(pos, AECapabilities.ME_STORAGE, null) != null,
                        "超特大インターフェイスが ME_STORAGE を公開していない", pos);
                //?} else {
                /*helper.check(helper.getBlockEntity(pos)
                                .getCapability(Capabilities.STORAGE).isPresent(),
                        "超特大インターフェイスが STORAGE (MEStorage) を公開していない", pos);
                *///?}
            });

            sequence.thenExecute(() -> {
                //? if >=1.21 {
                var inv = helper.getCapability(pos, AECapabilities.GENERIC_INTERNAL_INV, null);
                //?} else {
                /*var inv = genericInv(helper, pos);
                *///?}
                state.accepted = inv.insert(0, AEItemKey.of(Items.IRON_INGOT), inserted,
                        Actionable.MODULATE);
            });

            sequence.thenExecute(() -> {
                helper.check(state.accepted == inserted,
                        "1 枠の上限 (" + InsaneInterfaceBlockEntity.MAX_PER_SLOT + ") を超えるぶんが"
                                + "押し戻された: " + state.accepted + " / " + inserted, pos);

                // 未設定の枠なので、ネットワーク側に入っているはず。枠には残らない
                var counter = new KeyCounter();
                helper.getGrid(BlockPos.ZERO).getStorageService().getInventory()
                        .getAvailableStacks(counter);
                long inNetwork = counter.get(AEItemKey.of(Items.IRON_INGOT));
                //? if >=1.21 {
                var inv = helper.getCapability(pos, AECapabilities.GENERIC_INTERNAL_INV, null);
                long inSlot = inv.getAmount(0);
                //?} else {
                /*long inSlot = genericInv(helper, pos).getAmount(0);
                *///?}
                helper.check(inNetwork + inSlot == inserted,
                        "入れた数と行き先が合わない: ネットワーク " + inNetwork + " + 枠 " + inSlot
                                + " ≠ " + inserted, pos);
                helper.check(inNetwork == inserted,
                        "未設定の枠なのにネットワークへ直接入っていない (枠に " + inSlot + " 残っている)", pos);
            });

            // 壊したときに中身がネットワークへ戻ること
            // AEItemKey#addDropsは1000スタックを超えたぶんを黙って捨てるので、
            // ドロップ任せにすると1枠ぶんでも大半が消える
            final long parked = 1_000_000_000L;
            sequence.thenExecute(() -> {
                var be = (InsaneInterfaceBlockEntity) helper.getBlockEntity(pos);
                be.getInterfaceLogic().getStorage().setStack(5,
                        new GenericStack(AEItemKey.of(Items.GOLD_INGOT), parked));
            });
            sequence.thenExecute(() -> helper.destroyBlock(pos));
            sequence.thenIdle(5);
            sequence.thenExecute(() -> {
                var counter = new KeyCounter();
                helper.getGrid(BlockPos.ZERO).getStorageService().getInventory()
                        .getAvailableStacks(counter);
                long gold = counter.get(AEItemKey.of(Items.GOLD_INGOT));
                helper.check(gold == parked,
                        "壊したときに中身がネットワークへ戻っていない: " + gold + " / " + parked, pos);
            });

            sequence.thenSucceed();
        });
    }

    /**
     * ケーブル版のプレートがブロック版と同じ中身を持ち、グリッドにも入ることの検証。
     *
     * <p>部品はAE2の {@code InterfacePart} / {@code PatternProviderPart} を継承して
     * {@code createLogic()} だけ差し替えている。差し替えが反映されていないと
     * 静かにAE2の既定の9枠と36枠に戻るので、枠数と1枠の上限をここで押さえる。</p>
     *
     * <p>あわせて「ケーブルに貼れて、チャネルが通り、電力が来ている」ことも見る。
     * 部品はブロックと違って {@code IInWorldGridNodeHost} の登録が要らない
     * ケーブルバスがまとめて面倒を見るが、そこを取り違えていれば
     * {@code isActive()} が落ちる。</p>
     */
    @TestPlot("insaneae_cable_parts")
    public static void cableParts(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.cable("0 0 0");
        plot.part("0 0 0", Direction.UP, partDefinition(
                "Insane ME Interface", ModParts.INSANE_INTERFACE));
        plot.part("0 0 0", Direction.NORTH, partDefinition(
                "Insane Pattern Provider", ModParts.INSANE_PATTERN_PROVIDER));

        plot.test(helper -> {
            var pos = new BlockPos(0, 0, 0);
            var sequence = helper.startSequence();

            // グリッドの起動を待つ。チャネル割り当てまで
            sequence.thenIdle(10);

            sequence.thenExecute(() -> {
                var iface = helper.<InsaneInterfacePart>getPart(pos,
                        Direction.UP, InsaneInterfacePart.class);
                helper.check(iface != null, "超特大インターフェイスのケーブル版が置けていない", pos);

                var storage = iface.getInterfaceLogic().getStorage();
                helper.check(storage.size() == InsaneInterfaceBlockEntity.SLOTS,
                        "枠数が " + InsaneInterfaceBlockEntity.SLOTS + " ではない: " + storage.size()
                                + " (createLogic() の差し替えが効いていない)", pos);
                helper.check(storage.getMaxAmount(AEItemKey.of(Items.IRON_INGOT))
                                == InsaneInterfaceBlockEntity.MAX_PER_SLOT,
                        "1 枠に入るアイテム数が違う: "
                                + storage.getMaxAmount(AEItemKey.of(Items.IRON_INGOT))
                                + " (allowOverstacking / capacity が効いていない)", pos);
                helper.check(iface.isActive(),
                        "ケーブル版インターフェイスがグリッドに入っていない", pos);
            });

            sequence.thenExecute(() -> {
                var provider = helper.<InsanePatternProviderPart>getPart(pos,
                        Direction.NORTH, InsanePatternProviderPart.class);
                helper.check(provider != null, "特大パターンプロバイダーのケーブル版が置けていない", pos);

                int slots = provider.getLogic().getPatternInv().size();
                helper.check(slots == QuantumCpuBlockEntity.PATTERN_SLOTS,
                        "パターン枠が " + QuantumCpuBlockEntity.PATTERN_SLOTS + " ではない: " + slots
                                + " (createLogic() の差し替えが効いていない)", pos);
                helper.check(provider.getLogic() instanceof InsanePatternProviderLogic,
                        "まとめ更新版の PatternProviderLogic になっていない: "
                                + provider.getLogic().getClass().getName(), pos);
                helper.check(provider.isActive(),
                        "ケーブル版パターンプロバイダーがグリッドに入っていない", pos);
            });

            // 部品の中身が外から見えること。AE2は部品のcapabilityをクラスの完全一致で引くので、
            // ModCapabilities#registerPartsが抜けるとAE2のInterfacePart向けの登録も効かず、
            // パイプや他Modの機械から何も見えなくなる
            sequence.thenExecute(() -> {
                //? if >=1.21 {
                var ifaceInv = helper.getCapability(pos, AECapabilities.GENERIC_INTERNAL_INV, Direction.UP);
                //?} else {
                /*var cableBus = helper.getBlockEntity(pos);
                var ifaceInv = cableBus.getCapability(Capabilities.GENERIC_INTERNAL_INV, Direction.UP).orElse(null);
                *///?}
                helper.check(ifaceInv != null,
                        "ケーブル版インターフェイスが GENERIC_INTERNAL_INV を公開していない", pos);
                helper.check(ifaceInv.size() == InsaneInterfaceBlockEntity.SLOTS,
                        "ケーブル版インターフェイスの外向きの枠数が違う: " + ifaceInv.size(), pos);
                //? if >=1.21 {
                helper.check(helper.getCapability(pos, AECapabilities.ME_STORAGE, Direction.UP) != null,
                        "ケーブル版インターフェイスが ME_STORAGE を公開していない", pos);
                helper.check(helper.getCapability(pos, Capabilities.ItemHandler.BLOCK, Direction.UP) != null,
                //?} else {
                /*helper.check(cableBus.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).isPresent(),
                *///?}
                        "ケーブル版インターフェイスに IItemHandler のアダプタが付いていない", pos);
                //? if >=1.21 {
                helper.check(helper.getCapability(pos, AECapabilities.GENERIC_INTERNAL_INV, Direction.NORTH) != null,
                //?} else {
                /*helper.check(cableBus.getCapability(Capabilities.GENERIC_INTERNAL_INV, Direction.NORTH).isPresent(),
                *///?}
                        "ケーブル版パターンプロバイダーが返却インベントリを公開していない", pos);

                // 未設定の枠に入れたぶんは、ブロック版と同じくネットワークへ直送される
                long inserted = ifaceInv.insert(0, AEItemKey.of(Items.IRON_INGOT), 100, Actionable.MODULATE);
                helper.check(inserted == 100, "ケーブル版インターフェイスに入らない: " + inserted, pos);
            });

            sequence.thenSucceed();
        });
    }

    /**
     * AE2の機械に登録されたアップグレードカードが、超次元版にも同じ枚数で登録されていること
     * {@code UpgradeMirrors}と{@code UpgradesMixin}の回帰テスト。
     *
     * <p>AE2自身のカード、つまりインターフェイスのクラフトカードとあいまいカードに加えて、
     * 他アドオンがAE2の機械に登録したカード、たとえばAppliedFluxの誘導カードも全部見る。
     * 実際にインターフェイスのアップグレード枠へ挿せるところまで確かめる。</p>
     */
    @TestPlot("insaneae_insane_machine_upgrades")
    public static void insaneMachineUpgrades(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.blockState("0 0 0", ModBlocks.INSANE_INTERFACE.get().defaultBlockState());
        plot.test(helper -> helper.succeedIf(() -> {
            var pairs = List.<ItemLike[]>of(
                    new ItemLike[] {AEBlocks.INTERFACE, ModBlocks.INSANE_INTERFACE.get()},
                    new ItemLike[] {AEParts.INTERFACE, ModParts.INSANE_INTERFACE.get()},
                    new ItemLike[] {AEBlocks.PATTERN_PROVIDER, ModBlocks.INSANE_PATTERN_PROVIDER.get()},
                    new ItemLike[] {AEParts.PATTERN_PROVIDER, ModParts.INSANE_PATTERN_PROVIDER.get()});
            for (ItemLike[] pair : pairs) {
                //? if >=1.21 {
                for (Item card : BuiltInRegistries.ITEM) {
                //?} else {
                /*for (Item card : ForgeRegistries.ITEMS) {
                *///?}
                    int original = Upgrades.getMaxInstallable(card, pair[0]);
                    if (original > 0) {
                        int mirrored = Upgrades.getMaxInstallable(card, pair[1]);
                        helper.check(mirrored == original,
                                //? if >=1.21 {
                                BuiltInRegistries.ITEM.getKey(card) + " が "
                                        + BuiltInRegistries.ITEM.getKey(pair[1].asItem()) + " に "
                                        + mirrored + " 枚 (" + BuiltInRegistries.ITEM.getKey(pair[0].asItem())
                                //?} else {
                                /*ForgeRegistries.ITEMS.getKey(card) + " が "
                                        + ForgeRegistries.ITEMS.getKey(pair[1].asItem()) + " に "
                                        + mirrored + " 枚 (" + ForgeRegistries.ITEMS.getKey(pair[0].asItem())
                                *///?}
                                        + " は " + original + " 枚)");
                    }
                }
            }
            // AE2自身のカードは必ずある。写す仕組みが丸ごと動いていない場合に気付けるように
            helper.check(Upgrades.getMaxInstallable(AEItems.CRAFTING_CARD, ModBlocks.INSANE_INTERFACE.get()) > 0,
                    "超特大インターフェイスにクラフトカードが登録されていない (UpgradesMixin が当たっていない?)");
            helper.check(Upgrades.getMaxInstallable(AEItems.FUZZY_CARD, ModParts.INSANE_INTERFACE.get()) > 0,
                    "ケーブル版インターフェイスにあいまいカードが登録されていない");

            var be = (InsaneInterfaceBlockEntity) helper.getBlockEntity(BlockPos.ZERO);
            ItemStack rest = be.getInterfaceLogic().getUpgrades().addItems(new ItemStack(AEItems.FUZZY_CARD));
            helper.check(rest.isEmpty(), "超特大インターフェイスのアップグレード枠にあいまいカードが挿さらない");
            helper.check(be.getInterfaceLogic().getUpgrades().isInstalled(AEItems.FUZZY_CARD),
                    "挿したあいまいカードが認識されない");
        }));
    }

    /**
     * {@code PlotBuilder#part} はAE2の {@code ItemDefinition} しか受け付けないので、
     * こちらの {@code DeferredItem} を包んで渡す。表示名はテストの出力にしか出ない。
     */
    private static <I extends Item> ItemDefinition<I> partDefinition(
        //? if >=1.21 {
            String englishName, DeferredItem<I> item) {
        return new ItemDefinition<>(englishName, item);
        //?} else {
            /*String englishName, RegistryObject<I> item) {
        return new ItemDefinition<>(englishName, item.getId(), item.get());
        *///?}
    }

    /** その位置のブロックがcapabilityを公開していて、かつ同じグリッドに入っていること。 */
    //? if >=1.21 {
    private static void checkOnGrid(PlotTestHelper helper, BlockPos pos, IGrid grid) {
        String name = helper.getBlockState(pos).getBlock().getName().getString();
        var host = helper.getCapability(pos, AECapabilities.IN_WORLD_GRID_NODE_HOST, null);
        helper.check(host != null,
                name + " が IN_WORLD_GRID_NODE_HOST を公開していない (ModCapabilities の登録漏れ)", pos);
        IGridNode node = helper.getGridNode(pos);
        helper.check(node != null && node.getGrid() == grid,
                name + " がケーブルと同じネットワークに入っていない", pos);
    //?} else {
    /*private static GenericInternalInventory genericInv(PlotTestHelper helper,
            BlockPos pos) {
        return helper.getBlockEntity(pos)
                .getCapability(Capabilities.GENERIC_INTERNAL_INV).orElse(null);
    *///?}
    }

    /**
     * 超次元MEケーブルの細さ・部品の可否・チャンネル本数を確かめる。
     *
     * <p>見ているのは3点。</p>
     * <ol>
     *   <li>接続の型が{@code SMART}、つまり細いこと。高密度は太くて部品が貼れない。</li>
     *   <li>{@code supportsBuses()}が{@code CABLE}、つまり部品が貼れること。
     *       実際にAE2のストレージバスを貼って、グリッドに入るところまで見る。</li>
     *   <li>上限が高密度の32ではなく、設定値の既定128になっていること。
     *       解錠の条件は無く、置いた時点でこの本数になる。上限は
     *       {@code GridNode#getMaxChannels()} が全部の起点なので、そこだけを見れば
     *       経路計算も表示も追従する ({@link HyperNetwork})。</li>
     * </ol>
     */
    @TestPlot("insaneae_hyper_channels")
    public static void hyperChannels(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.cable("[0,3] 0 0", ModParts.hyperCable(AEColor.TRANSPARENT));
        // 高密度ケーブルには貼れない部品を、細い超次元ケーブルに貼る
        plot.part("3 0 0", Direction.NORTH, AEParts.STORAGE_BUS);

        plot.test(helper -> {
            var cablePos = new BlockPos(0, 0, 0);
            var sequence = helper.startSequence();

            sequence.thenIdle(10);

            sequence.thenExecute(() -> {
                var cable = helper.getPart(cablePos, null, HyperCablePart.class);
                helper.check(cable != null, "超次元 ME ケーブルが置けていない", cablePos);
                helper.check(cable.getCableConnectionType() == AECableType.SMART,
                        "接続の型が SMART ではない: " + cable.getCableConnectionType()
                                + " (太くなって部品が貼れなくなる)", cablePos);
                helper.check(cable.supportsBuses() == BusSupport.CABLE,
                        "部品を受け付けない: " + cable.supportsBuses(), cablePos);

                var bus = helper.getPart(new BlockPos(3, 0, 0), Direction.NORTH,
                        StorageBusPart.class);
                helper.check(bus != null,
                        "ストレージバスが超次元ケーブルに貼れていない", new BlockPos(3, 0, 0));
                helper.check(bus.isActive(),
                        "ストレージバスがグリッドに入っていない", new BlockPos(3, 0, 0));

                // 色塗りで普通のスマートケーブルに化けないこと
                // CablePart#changeColorは接続の型で分岐してAE2のケーブルに差し替えるので、
                // overrideを外すとここが黙って壊れる
                helper.check(cable.changeColor(AEColor.LIME, null),
                        "色塗りを受け付けない (changeColor が false を返した)", cablePos);
                var recolored = helper.getPart(cablePos, null, HyperCablePart.class);
                helper.check(recolored != null,
                        "色を塗ったら超次元ケーブルでなくなった "
                                + "(AE2 のスマートケーブルに差し替わっている)", cablePos);
                helper.check(recolored.getCableColor() == AEColor.LIME,
                        "塗った色になっていない: " + recolored.getCableColor(), cablePos);
                helper.check(recolored.getGridNode() != null
                                && recolored.getGridNode().getGridColor() == AEColor.LIME,
                        "ノードの色が塗った色になっていない (接続の互換が元の色のまま残る)", cablePos);
                // 以降の判定に影響しないようfluixに戻す
                recolored.changeColor(AEColor.TRANSPARENT, null);

                IGrid grid = helper.getGrid(cablePos);
                helper.check(maxChannels(helper, cablePos) > denseChannels(helper, cablePos),
                        "上限が高密度 (32) のまま: " + maxChannels(helper, cablePos)
                                + " (GridNodeChannelMixin が当たっていない可能性)", cablePos);
                int expected = HyperNetwork.channelCapacity(
                        grid.getPathingService().getChannelMode());
                helper.check(maxChannels(helper, cablePos) == expected,
                        "上限が " + expected + " ではない: " + maxChannels(helper, cablePos), cablePos);
            });

            sequence.thenSucceed();
        });
    }

    /**
     * 圧縮ME高密度スマートケーブルの細さ・部品の可否・チャンネル本数を確かめる。
     *
     * <p>超次元ケーブルとの違いは本数だけなので、ここで見るのは
     * 上限が高密度と同じ32本のままであること。ここが128になっていたら
     * {@code GridNodeChannelMixin} が種類を見分けられていない
     * 2本とも{@code ThinDenseCablePart}を継承しているため、
     * {@code instanceof}の相手を親クラスに広げると黙ってこうなる。</p>
     */
    @TestPlot("insaneae_compressed_dense_cable")
    public static void compressedDenseCable(PlotBuilder plot) {
        plot.creativeEnergyCell("0 -1 0");
        plot.cable("[0,3] 0 0", ModParts.compressedCable(AEColor.TRANSPARENT));
        // 高密度ケーブルには貼れない部品を、細い圧縮ケーブルに貼る
        plot.part("3 0 0", Direction.NORTH, AEParts.STORAGE_BUS);

        plot.test(helper -> {
            var cablePos = new BlockPos(0, 0, 0);
            var sequence = helper.startSequence();

            sequence.thenIdle(10);

            sequence.thenExecute(() -> {
                var cable = helper.getPart(cablePos, null, CompressedCablePart.class);
                helper.check(cable != null, "圧縮ケーブルが置けていない", cablePos);
                helper.check(cable.getCableConnectionType() == AECableType.SMART,
                        "接続の型が SMART ではない: " + cable.getCableConnectionType()
                                + " (太くなって部品が貼れなくなる)", cablePos);
                helper.check(cable.supportsBuses() == BusSupport.CABLE,
                        "部品を受け付けない: " + cable.supportsBuses(), cablePos);

                var bus = helper.getPart(new BlockPos(3, 0, 0), Direction.NORTH,
                        StorageBusPart.class);
                helper.check(bus != null,
                        "ストレージバスが圧縮ケーブルに貼れていない", new BlockPos(3, 0, 0));
                helper.check(bus.isActive(),
                        "ストレージバスがグリッドに入っていない", new BlockPos(3, 0, 0));

                // 色塗りで普通のスマートケーブルにも超次元ケーブルにも化けないこと
                helper.check(cable.changeColor(AEColor.LIME, null),
                        "色塗りを受け付けない (changeColor が false を返した)", cablePos);
                var recolored = helper.getPart(cablePos, null, CompressedCablePart.class);
                helper.check(recolored != null,
                        "色を塗ったら圧縮ケーブルでなくなった", cablePos);
                helper.check(recolored.getCableColor() == AEColor.LIME,
                        "塗った色になっていない: " + recolored.getCableColor(), cablePos);
                recolored.changeColor(AEColor.TRANSPARENT, null);

                helper.check(maxChannels(helper, cablePos) == denseChannels(helper, cablePos),
                        "上限が高密度 (32) ではない: " + maxChannels(helper, cablePos)
                                + " (超次元ケーブル用の上書きが圧縮ケーブルにも効いている)", cablePos);
            });

            sequence.thenSucceed();
        });
    }

    /** 超次元ケーブルだけでコントローラとつないだとき、設定どおりの本数が実際に通ること。 */
    @TestPlot("insaneae_hyper_channel_load")
    public static void hyperChannelLoad(PlotBuilder plot) {
        controllerAt(plot, 0);
        plot.cable("[1,4] 0 0", ModParts.hyperCable(AEColor.TRANSPARENT));
        channelLoad(plot);
        plot.test(helper -> checkChannelLoad(helper, false, HyperNetwork::channelCapacity));
    }

    /** ME P2Pトンネルを挟んでも、両端の超次元ケーブルと同じ本数が通ること。 */
    @TestPlot("insaneae_hyper_channel_p2p")
    public static void hyperChannelP2P(PlotBuilder plot) {
        controllerAt(plot, 0);
        plot.cable("1 0 0", ModParts.hyperCable(AEColor.TRANSPARENT));
        meTunnel(plot);
        plot.cable("4 0 0", ModParts.hyperCable(AEColor.TRANSPARENT));
        channelLoad(plot);
        plot.test(helper -> checkChannelLoad(helper, true, HyperNetwork::channelCapacity));
    }

    /** 入力側のトンネルをコントローラに直接向けても、出力側の超次元ケーブルの本数が通ること。 */
    @TestPlot("insaneae_hyper_channel_p2p_on_controller")
    public static void hyperChannelP2POnController(PlotBuilder plot) {
        controllerAt(plot, 1);
        meTunnel(plot);
        plot.cable("4 0 0", ModParts.hyperCable(AEColor.TRANSPARENT));
        channelLoad(plot);
        plot.test(helper -> checkChannelLoad(helper, true, HyperNetwork::channelCapacity));
    }

    /** トンネルの両端がAE2の高密度ケーブルなら、AE2本来の本数のままであること。 */
    @TestPlot("insaneae_dense_channel_p2p")
    public static void denseChannelP2P(PlotBuilder plot) {
        controllerAt(plot, 0);
        plot.denseCable("1 0 0");
        meTunnel(plot);
        plot.denseCable("4 0 0");
        channelLoad(plot);
        plot.test(helper -> checkChannelLoad(helper, true, mode -> 32 * mode.getCableCapacityFactor()));
    }

    private static final int LOAD_SIZE = 12;
    private static final int LOAD_BUSES = LOAD_SIZE * LOAD_SIZE * 2;

    /**
     * 電源は上に置く。下に置くと、トンネルを通す側のグリッドの電源と隣り合ってつながる。
     * x=0から並べるのは、1.21.1では配置がx=0から始まらないと反対の端の列が欠けるため。
     */
    private static void controllerAt(PlotBuilder plot, int x) {
        plot.block(new BlockPos(x, 0, 0), AEBlocks.CONTROLLER);
        plot.creativeEnergyCell("[0," + x + "] 1 0");
    }

    /** x=2が入力、x=3が出力のME P2Pトンネル。 */
    private static void meTunnel(PlotBuilder plot) {
        plot.creativeEnergyCell("3 -1 0");
        plot.cable("[2,3] 0 0");
        plot.part("2 0 0", Direction.WEST, AEParts.ME_P2P_TUNNEL);
        plot.part("3 0 0", Direction.EAST, AEParts.ME_P2P_TUNNEL);
    }

    /** x=5から先に、x4設定の高密度ケーブル (128本) でも足りない数のストレージバスを並べる。 */
    private static void channelLoad(PlotBuilder plot) {
        String area = "[5," + (4 + LOAD_SIZE) + "] 0 [0," + (LOAD_SIZE - 1) + "]";
        plot.cable(area, ModParts.hyperCable(AEColor.TRANSPARENT));
        plot.part(area, Direction.UP, AEParts.STORAGE_BUS);
        plot.part(area, Direction.DOWN, AEParts.STORAGE_BUS);
    }

    /** 上限の表示ではなく、実際にチャンネルを得た機器の数を、通常とx4の両方で数える。 */
    private static void checkChannelLoad(PlotTestHelper helper, boolean tunnel,
            ToIntFunction<ChannelMode> capacity) {
        var loadPos = new BlockPos(5, 0, 0);
        var sequence = helper.startSequence().thenIdle(10);
        if (tunnel) {
            sequence.thenExecute(() -> P2PPlotHelper.linkTunnels(helper.getGrid(new BlockPos(2, 0, 0)),
                    MEP2PTunnelPart.class, helper.absolutePos(new BlockPos(2, 0, 0)),
                    helper.absolutePos(new BlockPos(3, 0, 0))));
            sequence.thenIdle(15);
        }
        for (ChannelMode mode : List.of(ChannelMode.DEFAULT, ChannelMode.X4)) {
            sequence.thenExecute(() -> ((PathingService) helper.getGrid(loadPos).getPathingService())
                    .setForcedChannelMode(mode));
            sequence.thenIdle(25);
            sequence.thenExecute(() -> {
                var buses = helper.getGrid(loadPos).getMachines(StorageBusPart.class);
                int active = 0;
                for (StorageBusPart bus : buses) {
                    if (bus.isActive()) {
                        active++;
                    }
                }
                helper.check(buses.size() == LOAD_BUSES,
                        "機器が " + LOAD_BUSES + " 台そろっていない: " + buses.size(), loadPos);
                int expected = Math.min(LOAD_BUSES, capacity.applyAsInt(mode));
                helper.check(active == expected,
                        mode + " で動いている機器が " + expected + " 台ではない: " + active, loadPos);
            });
        }
        sequence.thenSucceed();
    }

    /** その位置のノードのチャンネル上限。 */
    private static int maxChannels(PlotTestHelper helper, BlockPos pos) {
        //? if >=1.21 {
        IGridNode node = helper.getGridNode(pos);
        //?} else {
        /*IGridNode node = null;
        if (helper.getBlockEntity(pos) instanceof IGridConnectedBlockEntity connected) {
            node = connected.getMainNode().getNode();
        } else {
            var host = GridHelper.getNodeHost(helper.getLevel(), helper.absolutePos(pos));
            for (var side : Direction.values()) {
                if (host != null && node == null) {
                    node = host.getGridNode(side);
                }
            }
        }
        *///?}
        return node == null ? -1 : node.getMaxChannels();
    }

    /** 高密度ケーブル相当の上限。ChannelModeの倍率込み。 */
    private static int denseChannels(PlotTestHelper helper, BlockPos pos) {
        ChannelMode mode = helper.getGrid(pos).getPathingService().getChannelMode();
        return 32 * mode.getCableCapacityFactor();
    }
}
