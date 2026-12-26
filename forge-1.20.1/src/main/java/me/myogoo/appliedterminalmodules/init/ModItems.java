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
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, AppliedTerminalModules.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, AppliedTerminalModules.MOD_ID);

    public static final RegistryObject<ChestModuleItem> ENDER_CHEST_MODULE =
            ITEMS.register("ender_chest_module", () -> new ChestModuleItem(new Item.Properties(), ChestKind.VANILLA));
    public static final RegistryObject<ChestModuleItem> ENDER_CHESTS_MODULE =
            ITEMS.register("ender_chests_module", () -> new ChestModuleItem(new Item.Properties(), ChestKind.ENDER_CHESTS));
    public static final RegistryObject<ChestModuleItem> ENDER_STORAGE_MODULE =
            ITEMS.register("ender_storage_module", () -> new ChestModuleItem(new Item.Properties(), ChestKind.ENDER_STORAGE));
    public static final RegistryObject<ChestModuleItem> DIM_STORAGE_MODULE =
            ITEMS.register("dim_storage_module", () -> new ChestModuleItem(new Item.Properties(), ChestKind.DIM_STORAGE));
    public static final RegistryObject<ModuleItem> EQUIPMENT_MODULE =
            ITEMS.register("equipment_module", () -> new ModuleItem());
    public static final RegistryObject<CraftingModuleItem> CRAFTING_MODULE =
            ITEMS.register("crafting_module", CraftingModuleItem::new);
    public static final RegistryObject<ModuleItem> CURIOS_MODULE =
            ITEMS.register("curios_module", () -> new ModuleItem("curios"));
    public static final RegistryObject<ModuleItem> ACCESSORIES_MODULE =
            ITEMS.register("accessories_module", () -> new ModuleItem("accessories") {
                @Override
                public boolean isAvailable() {
                    return false;
                }
            });
    public static final RegistryObject<ChargingModuleItem> CHARGING_MODULE =
            ITEMS.register("charging_module", ChargingModuleItem::new);
    public static final RegistryObject<WorkstationModuleItem> STONECUTTING_MODULE =
            ITEMS.register("stonecutting_module", () -> new WorkstationModuleItem(WorkstationKind.STONECUTTING));
    public static final RegistryObject<WorkstationModuleItem> ANVIL_MODULE =
            ITEMS.register("anvil_module", () -> new WorkstationModuleItem(WorkstationKind.ANVIL));
    public static final RegistryObject<WorkstationModuleItem> SMITHING_MODULE =
            ITEMS.register("smithing_module", () -> new WorkstationModuleItem(WorkstationKind.SMITHING));
    public static final RegistryObject<WorkstationModuleItem> GRINDSTONE_MODULE =
            ITEMS.register("grindstone_module", () -> new WorkstationModuleItem(WorkstationKind.GRINDSTONE));
    public static final RegistryObject<ModuleItem> RESTOCK_MODULE =
            ITEMS.register("restock_module", () -> new ModuleItem());
    public static final RegistryObject<WorkstationModuleItem> LOOM_MODULE =
            ITEMS.register("loom_module", () -> new WorkstationModuleItem(WorkstationKind.LOOM));
    public static final RegistryObject<WorkstationModuleItem> CARTOGRAPHY_MODULE =
            ITEMS.register("cartography_module", () -> new WorkstationModuleItem(WorkstationKind.CARTOGRAPHY));

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.appliedterminalmodules"))
                    .icon(() -> EQUIPMENT_MODULE.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(EQUIPMENT_MODULE.get());
                        output.accept(CRAFTING_MODULE.get());
                        output.accept(STONECUTTING_MODULE.get());
                        output.accept(ANVIL_MODULE.get());
                        output.accept(CHARGING_MODULE.get());
                        output.accept(SMITHING_MODULE.get());
                        output.accept(GRINDSTONE_MODULE.get());
                        output.accept(RESTOCK_MODULE.get());
                        output.accept(LOOM_MODULE.get());
                        output.accept(CARTOGRAPHY_MODULE.get());
                        output.accept(ENDER_CHEST_MODULE.get());
                        if (ENDER_CHESTS_MODULE.get().isAvailable()) output.accept(ENDER_CHESTS_MODULE.get());
                        if (ENDER_STORAGE_MODULE.get().isAvailable()) output.accept(ENDER_STORAGE_MODULE.get());
                        if (DIM_STORAGE_MODULE.get().isAvailable()) output.accept(DIM_STORAGE_MODULE.get());
                        if (CURIOS_MODULE.get().isAvailable()) output.accept(CURIOS_MODULE.get());
                        if (ACCESSORIES_MODULE.get().isAvailable()) output.accept(ACCESSORIES_MODULE.get());
                    }).build());

    private ModItems() {}
}
