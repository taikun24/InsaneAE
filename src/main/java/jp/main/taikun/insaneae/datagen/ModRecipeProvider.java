package jp.main.taikun.insaneae.datagen;

import java.util.List;
import appeng.recipes.handlers.InscriberProcessType;
import appeng.recipes.handlers.InscriberRecipeBuilder;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import appeng.api.util.AEColor;
import gripe._90.megacells.definition.MEGABlocks;
import gripe._90.megacells.definition.MEGAItems;
import jp.main.taikun.insaneae.InsaneAE;
import jp.main.taikun.insaneae.crafting.InsaneAcceleratorType;
import jp.main.taikun.insaneae.energy.InsaneEnergyCellTier;
import jp.main.taikun.insaneae.energy.SolarPanelTier;
import jp.main.taikun.insaneae.upgrade.InsaneSpeedCardType;
import jp.main.taikun.insaneae.crafting.InsaneCraftingUnitType;
import jp.main.taikun.insaneae.registries.ModBlocks;
import jp.main.taikun.insaneae.registries.ModCells;
import jp.main.taikun.insaneae.registries.ModItems;
import jp.main.taikun.insaneae.registries.ModParts;
import jp.main.taikun.insaneae.registries.ModUpgrades;
import jp.main.taikun.insaneae.cell.EmptyCellShapedRecipe;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import jp.main.taikun.insaneae.integration.AddonIntegration;
import jp.main.taikun.insaneae.integration.AddonIntegrations;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
//? if >=1.21 {
import java.util.Arrays;
import appeng.recipes.game.StorageCellDisassemblyRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.HolderLookup;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.crafting.DifferenceIngredient;
import java.util.concurrent.CompletableFuture;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.jetbrains.annotations.Nullable;
//?}
//? if <1.21 {
/*import com.google.gson.JsonObject;
import jp.main.taikun.insaneae.registries.ModRecipes;
import net.minecraftforge.common.crafting.ConditionalRecipe;
import net.minecraftforge.common.crafting.DifferenceIngredient;
import net.minecraftforge.common.crafting.conditions.ModLoadedCondition;
import net.neoforged.neoforge.registries.ForgeRegistries;
*///?}

/**
 * 全レシピの生成元。手書きJSONは置かず、ここから {@code src/generated/resources} に出力する。
 *
 * <p>生成: {@code ./gradlew runData}</p>
 *
 * <p>階層ごとに次の8種類がある。化学物質系の2種は、Applied Mekanistics導入時のみ有効な
 * 条件付きレシピ) を出す。レシピIDは結果アイテムの登録名と同じになるため、
 * ポータブルセルの分解処理 ({@code getRecipeId()}) ともそのまま一致する。</p>
 */
public class ModRecipeProvider extends RecipeProvider {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final Item QUARTZ_VIBRANT_GLASS = AEBlocks.QUARTZ_VIBRANT_GLASS.asItem();
    private static final Item MATTER_BALL = AEItems.MATTER_BALL.asItem();
    private static final Item SINGULARITY = AEItems.SINGULARITY.asItem();
    private static final Item ACCUMULATION_PROCESSOR = MEGAItems.ACCUMULATION_PROCESSOR.asItem();

    /**
     * AE2の「色を落とせるもの」タグ。水入りバケツや雪玉など。
     * AE2自身がケーブルの色落としに使っているものをそのまま借りる。
     */
    private static final TagKey<Item> CAN_REMOVE_COLOR = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("ae2", "can_remove_color"));

    /**
     * その色の染料タグ。共通タグの名前空間は、1.21では{@code c}、1.20.1では{@code forge}。
     */
    private static TagKey<Item> dyeTag(AEColor color) {
        return TagKey.create(Registries.ITEM,
                //? if >=1.21 {
                ResourceLocation.fromNamespaceAndPath("c", "dyes/" + color.dye.getName()));
                //?} else {
                /*ResourceLocation.fromNamespaceAndPath("forge", "dyes/" + color.dye.getName()));
                *///?}
    }

    //? if >=1.21 {
    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    //?} else {
    /*public ModRecipeProvider(PackOutput output) {
        super(output);
    *///?}
    }

    @Override
    //? if >=1.21 {
    protected void buildRecipes(RecipeOutput consumer) {
    //?} else {
    /*protected void buildRecipes(Consumer<FinishedRecipe> consumer) {
    *///?}
        List<String> missingAddons = AddonIntegrations.missingModIds();
        if (!missingAddons.isEmpty()) {
            LOGGER.warn("Addons not present: {}. それらの連携が足すレシピ (化学物質セル・FE セルなど) は"
                    + "生成されません。完全なデータを作るには全部入れた状態で runData すること。", missingAddons);
        }

        InsaneCraftingUnitType[] tiers = InsaneCraftingUnitType.values();
        for (int index = 0; index < tiers.length; index++) {
            InsaneCraftingUnitType tier = tiers[index];
            ItemLike component = ModItems.CELL_COMPONENTS.get(tier).get();
            // 最下段のコンポーネントだけMEGA Cellsの256Mコンポーネントから作る
            ItemLike lower = index == 0 ?
                    MEGAItems.CELL_COMPONENT_256M
                    : ModItems.CELL_COMPONENTS.get(tiers[index - 1]).get();

            tieredComponent(consumer, component, lower, ACCUMULATION_PROCESSOR, tier);

            shapeless(consumer, ModBlocks.CRAFTING_STORAGE.get(tier).get(), component,
                    b -> b.requires(MEGABlocks.MEGA_CRAFTING_UNIT).requires(component));

            storageCell(consumer, ModCells.ITEM_CELLS.get(tier).get(), component,
                    MEGAItems.MEGA_ITEM_CELL_HOUSING);
            storageCell(consumer, ModCells.FLUID_CELLS.get(tier).get(), component,
                    MEGAItems.MEGA_FLUID_CELL_HOUSING);

            portableCell(consumer, ModCells.PORTABLE_ITEM_CELLS.get(tier).get(), component,
                    MEGAItems.MEGA_ITEM_CELL_HOUSING);
            portableCell(consumer, ModCells.PORTABLE_FLUID_CELLS.get(tier).get(), component,
                    MEGAItems.MEGA_FLUID_CELL_HOUSING);

            // 他アドオンのセル。相手が居ないワールドでは無効になるようmod_loaded条件を付ける
            for (AddonIntegration addon : AddonIntegrations.active()) {
                //? if >=1.21 {
                addon.buildRecipes(consumer.withConditions(addon.requiredMods().stream()
                                .map(ModLoadedCondition::new).toArray(ModLoadedCondition[]::new)),
                        tier, component);
                //?} else {
                /*addon.buildRecipes(whenModLoaded(consumer, addon.requiredMods()), tier, component);
                *///?}
            }
        }

        InsaneCraftingUnitType top = tiers[tiers.length - 1];
        shaped(emptyCells(consumer), ModCells.INSANE_ME_CELL.get(), ModCells.ITEM_CELLS.get(top).get(),
                new String[]{"ABA", "BCB", "ABA"},
                Map.of('A', ACCUMULATION_PROCESSOR,
                        'B', ModItems.CELL_COMPONENTS.get(top).get(),
                        'C', ModCells.ITEM_CELLS.get(top).get()));

        // クラフト協調処理ユニット: 下位 ×4。最下段はMEGA Cellsの4スレッド版 ×4で、16スレッド
        // 最上段2Gだけはスレッド数が2倍しか増えないので下位 ×2
        InsaneAcceleratorType[] accelerators = InsaneAcceleratorType.values();
        for (int index = 0; index < accelerators.length; index++) {
            InsaneAcceleratorType tier = accelerators[index];
            ItemLike lower = index == 0 ?
                    MEGABlocks.CRAFTING_ACCELERATOR
                    : ModBlocks.CRAFTING_ACCELERATOR.get(accelerators[index - 1]).get();
            shapeless(consumer, ModBlocks.CRAFTING_ACCELERATOR.get(tier).get(), lower,
                    b -> b.requires(lower, tier.lowerCount()));
        }

        InsaneSpeedCardType[] cards = InsaneSpeedCardType.values();
        for (int index = 0; index < cards.length; index++) {
            InsaneSpeedCardType card = cards[index];
            ItemLike lower = index == 0 ? AEItems.SPEED_CARD : cards[index - 1].item();
            shapeless(consumer, card.item(), lower,
                    b -> b.requires(lower, 4).requires(ACCUMULATION_PROCESSOR));
        }

        insaneProcessor(consumer);

        // 超次元加速カード: ワープ加速カード4 + 超次元プロセッサ4 + 特異点
        shaped(consumer, ModUpgrades.INSANE_ACCELERATION_CARD.get(), InsaneSpeedCardType.WARP.item(),
                new String[]{"ABA", "BCB", "ABA"},
                Map.of(
                        'A', InsaneSpeedCardType.WARP.item(),
                        'B', ModItems.INSANE_PROCESSOR.get(),
                        'C', SINGULARITY));

        shaped(consumer, ModBlocks.QUANTUM_CPU.get(), ModItems.INSANE_PROCESSOR.get(),
                new String[]{"ABA", "BCB", "ABA"},
                Map.of(
                        'A', ModItems.INSANE_PROCESSOR.get(),
                        'B', AEBlocks.MOLECULAR_ASSEMBLER,
                        'C', AEBlocks.PATTERN_PROVIDER
        //? if >=1.21 {
                ));

        // 超特大インターフェイス: MEインターフェイス + 集積プロセッサ4 + 特異点4
        // 1枠21億 × 81枠なので、他の限界突破ブロックと同じく特異点を要求する
        shaped(consumer, ModBlocks.INSANE_INTERFACE.get(), ACCUMULATION_PROCESSOR,
                new String[]{"ABA", "BCB", "ABA"},
                Map.of(
                        'A', ACCUMULATION_PROCESSOR,
                        'B', SINGULARITY,
                        'C', AEBlocks.INTERFACE
        //?}
                ));

        // 特大パターンプロバイダー: パターンプロバイダ + 集積プロセッサ4 + 特異点4
        // 枠数が45倍、36から1620になるので、他の限界突破ブロックと同じく特異点を要求する
        shaped(consumer, ModBlocks.INSANE_PATTERN_PROVIDER.get(), ACCUMULATION_PROCESSOR,
                new String[]{"ABA", "BCB", "ABA"},
                Map.of(
                        'A', ACCUMULATION_PROCESSOR,
                        'B', SINGULARITY,
                        'C', AEBlocks.PATTERN_PROVIDER
                ));

        // 圧縮ME高密度スマートケーブル (fluix) ×4: 高密度スマートケーブル (fluix) 8 + 工学プロセッサ
        // 本数は高密度のままで、細くなって部品が貼れるようになるだけなので、
        // 素材はAE2の範囲、つまり工学プロセッサで収めてある
        // 色付きはfluixから染めて作る。下のcableColoringを参照
        shapedCount(consumer, ModParts.compressedCable(AEColor.TRANSPARENT), 4,
                AEItems.ENGINEERING_PROCESSOR,
                new String[]{"AAA", "ABA", "AAA"},
                Map.of(
                        'A', AEParts.SMART_DENSE_CABLE.item(AEColor.TRANSPARENT),
                        'B', AEItems.ENGINEERING_PROCESSOR
                ));

        // 超次元MEケーブル (fluix) ×4: 圧縮ME高密度スマートケーブル (fluix) 8 + 集積プロセッサ
        // 「細くする」段と「32本を超える」段の2段構え。上の段は細くする、ここは32本を超える
        shapedCount(consumer, ModParts.hyperCable(AEColor.TRANSPARENT), 4, ACCUMULATION_PROCESSOR,
                new String[]{"AAA", "ABA", "AAA"},
                Map.of(
                        'A', ModParts.compressedCable(AEColor.TRANSPARENT),
                        'B', ACCUMULATION_PROCESSOR
                ));

        cableColoring(consumer, ModParts::compressedCable,
                ModItemTagProvider.COMPRESSED_DENSE_CABLES, "compressed_dense_cable_clean");
        cableColoring(consumer, ModParts::hyperCable,
                ModItemTagProvider.HYPER_CABLES, "hyper_cable_clean");

        // 超次元MEケーブル (無制限) ×4: 超次元MEケーブル (fluix) 8 + 集積プロセッサ
        shapedCount(consumer, ModParts.insaneCable(AEColor.TRANSPARENT), 4, ACCUMULATION_PROCESSOR,
                new String[]{"AAA", "ABA", "AAA"},
                Map.of(
                        'A', ModParts.hyperCable(AEColor.TRANSPARENT),
                        'B', ACCUMULATION_PROCESSOR
                ));
        cableColoring(consumer, ModParts::insaneCable,
                ModItemTagProvider.INSANE_CABLES, "insane_cable_clean");

        // ケーブル版のプレートとブロック版を、AE2のMEインターフェイス / パターンプロバイダと同じく
        // 1:1で行き来できる。中身のパターンや設定は移らないので、空の状態で持ち替えること
        convert(consumer, ModBlocks.INSANE_INTERFACE.get(), ModParts.INSANE_INTERFACE.get());
        convert(consumer, ModBlocks.INSANE_PATTERN_PROVIDER.get(),
                ModParts.INSANE_PATTERN_PROVIDER.get());

        // エネルギーセル: 下位セル ×8 + 集積プロセッサ。AE2/MEGAのDense / Superdenseと同じ形
        // 容量が1段8倍なので、材料8個ぶんの容量がそのまま1個に収まる
        InsaneEnergyCellTier[] energyCells = InsaneEnergyCellTier.values();
        for (int index = 0; index < energyCells.length; index++) {
            InsaneEnergyCellTier tier = energyCells[index];
            ItemLike lower = index == 0 ?
                    MEGABlocks.MEGA_ENERGY_CELL
                    : ModBlocks.ENERGY_CELLS.get(energyCells[index - 1]).get();
            shaped(consumer, ModBlocks.ENERGY_CELLS.get(tier).get(), lower,
                    new String[]{"AAA", "ABA", "AAA"},
                    Map.of('A', lower, 'B', ACCUMULATION_PROCESSOR));
        }
        //? if <1.21 {
        /*shaped(consumer, ModBlocks.INSANE_INTERFACE.get(), ACCUMULATION_PROCESSOR,
                new String[]{"ABA", "BCB", "ABA"},
                Map.of(
                        'A', ACCUMULATION_PROCESSOR,
                        'B', SINGULARITY,
                        'C', AEBlocks.INTERFACE
                ));
        *///?}

        shaped(consumer, ModBlocks.IMPROVED_CHARGER.get(), ACCUMULATION_PROCESSOR,
                new String[]{"ABA", "BCB", "ABA"},
                Map.of(
                        'A', ACCUMULATION_PROCESSOR,
                        'B', AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED,
                        'C', AEBlocks.CHARGER
                ));

        // ソーラーパネル: 最下段だけ素材から、以降は下位 ×8 + 中央の「核」
        // 発電量は1段で約4096倍、2^12倍伸びるので、核も段ごとに重くしてある
        SolarPanelTier[] panels = SolarPanelTier.values();
        ItemLike[] cores = {ModBlocks.ENERGY_CELLS.get(InsaneEnergyCellTier.DEGENERATE).get(), ModBlocks.ENERGY_CELLS.get(InsaneEnergyCellTier.QUASAR).get(), ModBlocks.ENERGY_CELLS.get(InsaneEnergyCellTier.GALACTIC).get()};
        for (int index = 0; index < panels.length; index++) {
            ItemLike panel = ModBlocks.SOLAR_PANELS.get(panels[index]).get();
            if (index == 0) {
                shaped(consumer, panel, AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED,
                        new String[]{"GGG", "PCP", "SSS"},
                        Map.of(
                                'G', AEBlocks.QUARTZ_GLASS,
                                'C', AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED,
                                'P', AEItems.ENGINEERING_PROCESSOR,
                                'S', AEBlocks.SMOOTH_SKY_STONE_BLOCK
                        ));
            } else {
                ItemLike lower = ModBlocks.SOLAR_PANELS.get(panels[index - 1]).get();
                shaped(consumer, panel, lower, new String[]{"AAA", "ABA", "AAA"},
                        Map.of('A', lower, 'B', cores[index - 1]));
            }
        }

        ItemLike topSpeedCard = cards[cards.length - 1].item();
        shapeless(consumer, ModUpgrades.QUANTUM_ACCELERATION_CARD.get(), topSpeedCard,
                b -> b.requires(topSpeedCard, 4).requires(SINGULARITY));

        shapeless(consumer, ModUpgrades.TASK_FUSION_CARD.get(),
                ModUpgrades.QUANTUM_ACCELERATION_CARD.get(),
                b -> b.requires(ModUpgrades.QUANTUM_ACCELERATION_CARD.get(), 2)
                        .requires(SINGULARITY, 2));
    }

    /**
     * Insaneプロセッサ一式。刻印機で作る。MEGAの集積プロセッサと同じ組み立てで、1段ずつ重い:
     *
     * <pre>
     * 金型   : 上 集積回路の金型 / 中 量子もつれ特異点 / 下 論理回路の金型。pressは金型2枚を潰す
     * 金型複製: 上Insane金型 / 中 鉄ブロック。inscribeは金型が残る
     * 回路   : 上Insane金型 / 中 特異点 (inscribe)
     * 本体   : 上Insane回路 / 中 集積プロセッサ / 下 シリコン回路 (press)
     * </pre>
     */
    //? if >=1.21 {
    private static void insaneProcessor(RecipeOutput consumer) {
    //?} else {
    /*private static void insaneProcessor(Consumer<FinishedRecipe> consumer) {
    *///?}
        Item press = ModItems.INSANE_PROCESSOR_PRESS.get();
        Item printed = ModItems.PRINTED_INSANE_PROCESSOR.get();
        InscriberRecipeBuilder.inscribe(AEItems.QUANTUM_ENTANGLED_SINGULARITY, press, 1)
                .setTop(Ingredient.of(MEGAItems.ACCUMULATION_PROCESSOR_PRESS))
                .setBottom(Ingredient.of(AEItems.LOGIC_PROCESSOR_PRESS))
                .setMode(InscriberProcessType.PRESS)
                .save(consumer, inscriberId("insane_processor_press"));
        InscriberRecipeBuilder.inscribe(Items.IRON_BLOCK, press, 1)
                .setTop(Ingredient.of(press))
                .setMode(InscriberProcessType.INSCRIBE)
                .save(consumer, inscriberId("insane_processor_press_extra"));
        InscriberRecipeBuilder.inscribe(AEItems.SINGULARITY, printed, 1)
                .setTop(Ingredient.of(press))
                .setMode(InscriberProcessType.INSCRIBE)
                .save(consumer, inscriberId("printed_insane_processor"));
        InscriberRecipeBuilder.inscribe(ACCUMULATION_PROCESSOR, ModItems.INSANE_PROCESSOR.get(), 1)
                .setTop(Ingredient.of(printed))
                .setBottom(Ingredient.of(AEItems.SILICON_PRINT))
                .setMode(InscriberProcessType.PRESS)
                .save(consumer, inscriberId("insane_processor"));
    }

    private static ResourceLocation inscriberId(String name) {
        return ResourceLocation.fromNamespaceAndPath(InsaneAE.MODID, "inscriber/" + name);
    }

    /**
     * 階層つきコンポーネント1個のレシピ。下位 ×3、プロセッサ、振動水晶ガラス、物質と特異点 ×4を使う。
     * セルコンポーネントと、他アドオン連携のコンポーネント、たとえばFE用のエネルギーコンポーネントで共通。
     *
     * @param processor真ん中上に置くプロセッサ。セル用は集積プロセッサ
     */
    //? if >=1.21 {
    public static void tieredComponent(RecipeOutput consumer, ItemLike component, ItemLike lower,
    //?} else {
    /*public static void tieredComponent(Consumer<FinishedRecipe> consumer, ItemLike component, ItemLike lower,
    *///?}
            ItemLike processor, InsaneCraftingUnitType tier) {
        ItemLike baseMaterial = tier.getStorageBytes() > InsaneCraftingUnitType.STORAGE_256G.getStorageBytes() ?
                SINGULARITY
                : MATTER_BALL;
        shaped(consumer, component, lower, new String[]{"ABA", "CDC", "ACA"},
                Map.of(
                        'A', baseMaterial,
                        'B', processor,
                        'C', lower,
                        'D', QUARTZ_VIBRANT_GLASS
                ));
    }

    //? if >=1.21 {
    public static void storageCell(RecipeOutput consumer, ItemLike cell, ItemLike component, ItemLike housing) {
    //?} else {
    /*public static void storageCell(Consumer<FinishedRecipe> consumer, ItemLike cell, ItemLike component,
            ItemLike housing) {
    *///?}
        shapeless(consumer, cell, component, b -> b.requires(housing).requires(component));
        //? if >=1.21 {
        cellDisassembly(consumer, cell, component, housing);
        //?}
    }

    //? if >=1.21 {
    public static void portableCell(RecipeOutput consumer, ItemLike cell, ItemLike component, ItemLike housing) {
        shapeless(consumer, cell, component, b -> b.requires(AEBlocks.ME_CHEST)
    //?} else {
    /*public static void portableCell(Consumer<FinishedRecipe> consumer, ItemLike cell, ItemLike component,
            ItemLike housing) {
        shapeless(consumer, cell, component, b -> b.requires(AEBlocks.CHEST)
    *///?}
                .requires(component)
                .requires(AEBlocks.DENSE_ENERGY_CELL)
                .requires(housing));
    }

    /** 素材を組み立ててshapelessレシピを1件出す。解禁条件は素材のコンポーネント。 */
    //? if >=1.21 {
    public static void shapeless(RecipeOutput consumer, ItemLike result, ItemLike unlockedBy,
    //?} else {
    /*public static void shapeless(Consumer<FinishedRecipe> consumer, ItemLike result, ItemLike unlockedBy,
    *///?}
            Consumer<ShapelessRecipeBuilder> ingredients) {
        ShapelessRecipeBuilder builder = ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, result);
        ingredients.accept(builder);
        builder.unlockedBy("has_component", has(unlockedBy)).save(consumer);
    }
    /**
     * ブロック版とケーブル版を1:1で行き来するshapelessレシピを両方向出す。
     *
     * <p>レシピIDは結果アイテム名そのままにすると本来の作成レシピと衝突する
     * ブロック版はここより上で3x3から作っているので、{@code convert/}を頭に付けて分ける。</p>
     */
    //? if >=1.21 {
    static void convert(RecipeOutput consumer, ItemLike block, ItemLike part) {
    //?} else {
    /*static void convert(Consumer<FinishedRecipe> consumer, ItemLike block, ItemLike part) {
    *///?}
        convertOneWay(consumer, block, part);
        convertOneWay(consumer, part, block);
    }

    //? if >=1.21 {
    private static void convertOneWay(RecipeOutput consumer, ItemLike from, ItemLike to) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(to.asItem()).withPrefix("convert/");
    //?} else {
    /*private static void convertOneWay(Consumer<FinishedRecipe> consumer, ItemLike from, ItemLike to) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(to.asItem()).withPrefix("convert/");
    *///?}
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, to)
                .requires(from)
                .unlockedBy("has_component", has(from))
                .save(consumer, id);
    }

    /**
     * ケーブルの染色と色落とし。AE2のケーブルとまったく同じ形にしてある。
     *
     * <ul>
     *   <li>染色: 同じ種類のケーブル8本で染料1個を囲んで、その色8本。
     *       材料をタグにしてあるのでどの色からでも直接塗り替えられる
     *       fluixに戻してから塗り直す必要がない。結果の色ごとに1本ずつ要るので、
     *       ここだけは16本になる。</li>
     *   <li>色落とし: 色付き1本と{@code ae2:can_remove_color}、たとえば水入りバケツで、fluix 1本。
     *       材料は「タグ - fluix」の差分 ({@link DifferenceIngredient}) なので、
     *       AE2と同じく全色ぶんで1本で済む
     *       fluixを除かないと「fluix → fluix」が無限に作れてしまう。</li>
     * </ul>
     *
     * <p>色を変える経路はもう1つ、色塗り器 / ペイントボールがある
     * ({@code ThinDenseCablePart#changeColor})。そちらはクラフトを通らない。</p>
     *
     * @param cables色 → そのケーブルのアイテム
     * @param cableTagそのケーブル17色をまとめたタグ ({@link ModItemTagProvider})
     * @param cleanId色落としレシピのID。ケーブルごとに分ける
     */
    //? if >=1.21 {
    private static void cableColoring(RecipeOutput consumer,
    //?} else {
    /*private static void cableColoring(Consumer<FinishedRecipe> consumer,
    *///?}
            Function<AEColor, ? extends ItemLike> cables,
            TagKey<Item> cableTag, String cleanId) {
        ItemLike fluix = cables.apply(AEColor.TRANSPARENT);
        for (AEColor color : AEColor.values()) {
            if (color == AEColor.TRANSPARENT) {
                continue;
            }
            ShapedRecipeBuilder.shaped(RecipeCategory.MISC, cables.apply(color), 8)
                    .pattern("aaa")
                    .pattern("aba")
                    .pattern("aaa")
                    .define('a', cableTag)
                    .define('b', dyeTag(color))
                    .unlockedBy("has_component", has(fluix))
                    .save(consumer);
        }

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, fluix)
                .requires(DifferenceIngredient.of(Ingredient.of(cableTag), Ingredient.of(fluix)))
                .requires(CAN_REMOVE_COLOR)
                .unlockedBy("has_component", has(fluix))
                .save(consumer, ResourceLocation.fromNamespaceAndPath(InsaneAE.MODID, cleanId));
    }

    /** {@link #shaped} の、結果を複数個出す版。 */
    //? if >=1.21 {
    static void shapedCount(RecipeOutput consumer, ItemLike result, int count, ItemLike unlockedBy,
            String[] pattern, Map<Character, ItemLike> ingredients) {
    //?} else {
    /*static void shapedCount(Consumer<FinishedRecipe> consumer, ItemLike result, int count,
            ItemLike unlockedBy, String[] pattern, Map<Character, ItemLike> ingredients) {
    *///?}
        ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(RecipeCategory.MISC, result, count);
        for (String s : pattern) {
            builder.pattern(s);
        }
        for (Map.Entry<Character, ItemLike> entry : ingredients.entrySet()) {
            builder.define(entry.getKey(), entry.getValue());
        }
        builder.unlockedBy("has_component", has(unlockedBy)).save(consumer);
    }

    //? if >=1.21 {
    static void shaped(RecipeOutput consumer, ItemLike result, ItemLike unlockedBy, String[] pattern, Map<Character, ItemLike> ingredients) {
    //?} else {
    /*static void shaped(Consumer<FinishedRecipe> consumer, ItemLike result, ItemLike unlockedBy, String[] pattern, Map<Character, ItemLike> ingredients) {
    *///?}
        ShapedRecipeBuilder builder = ShapedRecipeBuilder.shaped(RecipeCategory.MISC, result);
        for (String s : pattern) {
            builder.pattern(s);
        }
        for (Map.Entry<Character, ItemLike> entry : ingredients.entrySet()) {
            builder.define(entry.getKey(), entry.getValue());
        }
        builder.unlockedBy("has_component", has(unlockedBy)).save(consumer);
    }

    /** 定形レシピを、材料のセルが空のときだけ成り立つ {@link EmptyCellShapedRecipe} にして出す。 */
    //? if >=1.21 {
    static RecipeOutput emptyCells(RecipeOutput output) {
        return new RecipeOutput() {
            @Override
            public Advancement.Builder advancement() {
                return output.advancement();
            }

            @Override
            public void accept(ResourceLocation id, Recipe<?> recipe, @Nullable AdvancementHolder advancement,
                               ICondition... conditions) {
                output.accept(id, new EmptyCellShapedRecipe((ShapedRecipe) recipe), advancement, conditions);
            }
        };
    }
    //?} else {
    /*static Consumer<FinishedRecipe> emptyCells(Consumer<FinishedRecipe> consumer) {
        return recipe -> consumer.accept(new FinishedRecipe() {
            @Override
            public void serializeRecipeData(JsonObject json) {
                recipe.serializeRecipeData(json);
            }

            @Override
            public ResourceLocation getId() {
                return recipe.getId();
            }

            @Override
            public net.minecraft.world.item.crafting.RecipeSerializer<?> getType() {
                return ModRecipes.EMPTY_CELL_SHAPED.get();
            }

            @Override
            public JsonObject serializeAdvancement() {
                return recipe.serializeAdvancement();
            }

            @Override
            public ResourceLocation getAdvancementId() {
                return recipe.getAdvancementId();
            }
        });
    }
    *///?}

    /**
     * セルの分解レシピ。空のセルを右クリックすると、ここで指定したアイテムに戻る。
     *
     * <p>AE2 19.2では分解結果が {@code StorageCellDisassemblyRecipe} というデータ駆動レシピで
     * 決まるため、datagen側で出す必要がある。これを出さないとセルを分解できなくなる。</p>
     */
    //? if >=1.21 {
    public static void cellDisassembly(RecipeOutput consumer, ItemLike cell, ItemLike... results) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(cell.asItem()).withPrefix("cell_disassembly/");
        List<ItemStack> stacks = Arrays.stream(results).map(ItemStack::new).toList();
        // 分解レシピはクラフト台に出ないので進捗 (advancement) は付けない
        consumer.accept(id, new StorageCellDisassemblyRecipe(cell.asItem(), stacks), null);
    //?} else {
    /*static Consumer<FinishedRecipe> whenModLoaded(Consumer<FinishedRecipe> consumer, String modId) {
        return whenModLoaded(consumer, List.of(modId));
    }

    static Consumer<FinishedRecipe> whenModLoaded(Consumer<FinishedRecipe> consumer, List<String> modIds) {
        return recipe -> {
            ConditionalRecipe.Builder builder = ConditionalRecipe.builder();
            modIds.forEach(modId -> builder.addCondition(new ModLoadedCondition(modId)));
            builder.addRecipe(recipe)
                    .generateAdvancement()
                    .build(consumer, recipe.getId());
        };
    *///?}
    }
}
