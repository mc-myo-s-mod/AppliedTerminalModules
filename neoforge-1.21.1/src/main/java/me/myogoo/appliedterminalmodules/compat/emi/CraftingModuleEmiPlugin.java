package me.myogoo.appliedterminalmodules.compat.emi;

import appeng.menu.me.common.MEStorageMenu;
import appeng.menu.me.items.BasicCellChestMenu;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;

@EmiEntrypoint
public final class CraftingModuleEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        var handler = new CraftingModuleEmiTransferHandler<MEStorageMenu>();
        registry.addRecipeHandler(MEStorageMenu.TYPE, handler);
        registry.addRecipeHandler(MEStorageMenu.WIRELESS_TYPE, handler);
        registry.addRecipeHandler(MEStorageMenu.PORTABLE_ITEM_CELL_TYPE, handler);
        registry.addRecipeHandler(MEStorageMenu.PORTABLE_FLUID_CELL_TYPE, handler);
        registry.addRecipeHandler(BasicCellChestMenu.TYPE, handler);
        ModuleEmiButton.registerCraftingMenus(registry);
    }
}
