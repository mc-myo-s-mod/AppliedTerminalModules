package me.myogoo.appliedterminalmodules.init;

import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import me.myogoo.appliedterminalmodules.item.ChargingModuleItem;
import me.myogoo.appliedterminalmodules.item.CraftingModuleItem;
import me.myogoo.appliedterminalmodules.integration.ChestKind;
import me.myogoo.appliedterminalmodules.item.ChestModuleItem;
import me.myogoo.appliedterminalmodules.item.ModuleItem;
import me.myogoo.appliedterminalmodules.item.WorkstationModuleItem;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AppliedTerminalModules.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AppliedTerminalModules.MOD_ID);

    public static final DeferredItem<ChestModuleItem> ENDER_CHEST_MODULE =
            ITEMS.registerItem("ender_chest_module", properties -> new ChestModuleItem(properties, ChestKind.VANILLA));
    public static final DeferredItem<ChestModuleItem> ENDER_CHESTS_MODULE =
            ITEMS.registerItem("ender_chests_module", properties -> new ChestModuleItem(properties, ChestKind.ENDER_CHESTS));
    public static final DeferredItem<ChestModuleItem> ENDER_STORAGE_MODULE =
            ITEMS.registerItem("ender_storage_module", properties -> new ChestModuleItem(properties, ChestKind.ENDER_STORAGE));
    public static final DeferredItem<ChestModuleItem> DIM_STORAGE_MODULE =
            ITEMS.registerItem("dim_storage_module", properties -> new ChestModuleItem(properties, ChestKind.DIM_STORAGE));
    public static final DeferredItem<ModuleItem> EQUIPMENT_MODULE =
            ITEMS.registerItem("equipment_module", ModuleItem::new);
    public static final DeferredItem<CraftingModuleItem> CRAFTING_MODULE =
            ITEMS.registerItem("crafting_module", CraftingModuleItem::new);
    public static final DeferredItem<ModuleItem> CURIOS_MODULE =
            ITEMS.registerItem("curios_module", properties -> new ModuleItem(properties, "curios"));
    public static final DeferredItem<ModuleItem> ACCESSORIES_MODULE =
            ITEMS.registerItem("accessories_module", properties -> new ModuleItem(properties, "accessories") {
                @Override
                public boolean isAvailable() {
                    return false;
                }
            });
    public static final DeferredItem<ChargingModuleItem> CHARGING_MODULE =
            ITEMS.registerItem("charging_module", ChargingModuleItem::new);
    public static final DeferredItem<WorkstationModuleItem> STONECUTTING_MODULE =
            ITEMS.registerItem("stonecutting_module",
                    properties -> new WorkstationModuleItem(properties, WorkstationKind.STONECUTTING));
    public static final DeferredItem<WorkstationModuleItem> ANVIL_MODULE =
            ITEMS.registerItem("anvil_module",
                    properties -> new WorkstationModuleItem(properties, WorkstationKind.ANVIL));
    public static final DeferredItem<WorkstationModuleItem> SMITHING_MODULE =
            ITEMS.registerItem("smithing_module",
                    properties -> new WorkstationModuleItem(properties, WorkstationKind.SMITHING));
    public static final DeferredItem<WorkstationModuleItem> GRINDSTONE_MODULE =
            ITEMS.registerItem("grindstone_module",
                    properties -> new WorkstationModuleItem(properties, WorkstationKind.GRINDSTONE));
    public static final DeferredItem<ModuleItem> RESTOCK_MODULE =
            ITEMS.registerItem("restock_module", ModuleItem::new);
    public static final DeferredItem<WorkstationModuleItem> LOOM_MODULE =
            ITEMS.registerItem("loom_module",
                    properties -> new WorkstationModuleItem(properties, WorkstationKind.LOOM));
    public static final DeferredItem<WorkstationModuleItem> CARTOGRAPHY_MODULE =
            ITEMS.registerItem("cartography_module",
                    properties -> new WorkstationModuleItem(properties, WorkstationKind.CARTOGRAPHY));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.appliedterminalmodules"))
                    .icon(EQUIPMENT_MODULE::toStack)
                    .displayItems((parameters, output) -> {
                        output.accept(EQUIPMENT_MODULE);
                        output.accept(CRAFTING_MODULE);
                        output.accept(STONECUTTING_MODULE);
                        output.accept(ANVIL_MODULE);
                        output.accept(CHARGING_MODULE);
                        output.accept(SMITHING_MODULE);
                        output.accept(GRINDSTONE_MODULE);
                        output.accept(RESTOCK_MODULE);
                        output.accept(LOOM_MODULE);
                        output.accept(CARTOGRAPHY_MODULE);
                        output.accept(ENDER_CHEST_MODULE);
                        if (ENDER_CHESTS_MODULE.get().isAvailable()) output.accept(ENDER_CHESTS_MODULE);
                        if (ENDER_STORAGE_MODULE.get().isAvailable()) output.accept(ENDER_STORAGE_MODULE);
                        if (DIM_STORAGE_MODULE.get().isAvailable()) output.accept(DIM_STORAGE_MODULE);
                        if (CURIOS_MODULE.get().isAvailable()) output.accept(CURIOS_MODULE);
                        if (ACCESSORIES_MODULE.get().isAvailable()) output.accept(ACCESSORIES_MODULE);
                    }).build());

    private ModItems() {}
}
