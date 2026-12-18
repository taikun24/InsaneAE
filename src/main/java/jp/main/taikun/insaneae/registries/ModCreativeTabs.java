package jp.main.taikun.insaneae.registries;

import jp.main.taikun.insaneae.InsaneAE;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import jp.main.taikun.insaneae.integration.AddonIntegration;
import jp.main.taikun.insaneae.integration.AddonIntegrations;
//? if >=1.21 {
import net.neoforged.neoforge.registries.DeferredHolder;
//?}
//? if <1.21 {
/*import net.neoforged.neoforge.registries.RegistryObject;
*///?}

public class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, InsaneAE.MODID);

    //? if >=1.21 {
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
    //?} else {
    /*public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
    *///?}
            .title(Component.translatable("itemGroup." + InsaneAE.MODID))
            .icon(() -> new ItemStack(ModBlocks.QUANTUM_CPU.get()))
            .displayItems((params, output) -> {
                ModBlocks.CRAFTING_STORAGE.values().forEach(block -> output.accept(block.get()));
                ModBlocks.CRAFTING_ACCELERATOR.values().forEach(block -> output.accept(block.get()));
                output.accept(ModBlocks.QUANTUM_CPU.get());
                // output.accept(ModBlocks.BIG_INTEGER_CPU.get());
                output.accept(ModBlocks.INSANE_PATTERN_PROVIDER.get());
                output.accept(ModParts.INSANE_PATTERN_PROVIDER.get());
                output.accept(ModUpgrades.QUANTUM_ACCELERATION_CARD.get());
                output.accept(ModUpgrades.TASK_FUSION_CARD.get());
                output.accept(ModBlocks.IMPROVED_CHARGER.get());
                ModParts.allCompressedCables().forEach(output::accept);
                ModParts.allHyperCables().forEach(output::accept);
                ModParts.allInsaneCables().forEach(output::accept);
                output.accept(ModBlocks.INSANE_INTERFACE.get());
                output.accept(ModParts.INSANE_INTERFACE.get());
                output.accept(ModBlocks.CREATOR_DOLL.get());
                // AE2のEnergyCellBlock#addToMainCreativeTabは「空」と「満充電」の2個を出す
                //? if >=1.21 {
                ModBlocks.allEnergyCells().forEach(cell -> cell.addToMainCreativeTab(params, output));
                //?} else {
                /*ModBlocks.allEnergyCells().forEach(cell -> cell.addToMainCreativeTab(output));
                *///?}
                ModBlocks.allSolarPanels().forEach(output::accept);
                ModUpgrades.SPEED_CARDS.values().forEach(card -> output.accept(card.get()));
                output.accept(ModUpgrades.INSANE_ACCELERATION_CARD.get());
                output.accept(ModItems.INSANE_PROCESSOR_PRESS.get());
                output.accept(ModItems.PRINTED_INSANE_PROCESSOR.get());
                output.accept(ModItems.INSANE_PROCESSOR.get());
                ModItems.CELL_COMPONENTS.values().forEach(item -> output.accept(item.get()));
                ModCells.ITEM_CELLS.values().forEach(cell -> output.accept(cell.get()));
                ModCells.FLUID_CELLS.values().forEach(cell -> output.accept(cell.get()));
                ModCells.PORTABLE_ITEM_CELLS.values().forEach(cell -> output.accept(cell.get()));
                ModCells.PORTABLE_FLUID_CELLS.values().forEach(cell -> output.accept(cell.get()));
                output.accept(ModCells.CREATIVE_CELL.get());
                output.accept(ModCells.ULTRA_CREATIVE_CELL.get());
                output.accept(ModCells.INSANE_ME_CELL.get());
                // 他アドオンのセル。化学物質セルやFEセルなど
                for (AddonIntegration addon : AddonIntegrations.active()) {
                    addon.materials().forEach(output::accept);
                    addon.storageCells().forEach(output::accept);
                    addon.portableCells().forEach(output::accept);
                    addon.cellsWithOwnColor().keySet().forEach(output::accept);
                }
            })
            .build());

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
