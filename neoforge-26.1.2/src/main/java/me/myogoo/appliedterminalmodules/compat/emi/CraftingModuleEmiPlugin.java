package me.myogoo.appliedterminalmodules.compat.emi;

import appeng.menu.me.common.MEStorageMenu;
import appeng.menu.me.items.BasicCellChestMenu;
import appeng.menu.me.items.CraftingTermMenu;
import appeng.menu.me.items.PatternEncodingTermMenu;
import appeng.menu.me.items.WirelessCraftingTermMenu;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import net.minecraft.client.Minecraft;

/** PF-EMI discovers this plugin on the client. */
@EmiEntrypoint
public final class CraftingModuleEmiPlugin implements EmiPlugin {
    private static boolean acceptsClick(EmiCraftContext<?> context) {
        return context.getType() == EmiCraftContext.Type.FILL_BUTTON
                && context.getDestination() == EmiCraftContext.Destination.NONE
                && !Minecraft.getInstance().hasControlDown();
    }

    @Override
    public void register(EmiRegistry registry) {
        var storageHandler = new CraftingModuleEmiTransferHandler<MEStorageMenu>(true, CraftingModuleEmiPlugin::acceptsClick);
        registry.addRecipeHandler(MEStorageMenu.TYPE, storageHandler);
        registry.addRecipeHandler(MEStorageMenu.WIRELESS_TYPE, storageHandler);
        registry.addRecipeHandler(MEStorageMenu.PORTABLE_ITEM_CELL_TYPE, storageHandler);
        registry.addRecipeHandler(MEStorageMenu.PORTABLE_FLUID_CELL_TYPE, storageHandler);
        registry.addRecipeHandler(BasicCellChestMenu.TYPE, storageHandler);

        // AE2 26 has no native PF-EMI fill handler for these menus.
        registry.addRecipeHandler(CraftingTermMenu.TYPE, new CraftingModuleEmiTransferHandler<>(true, CraftingModuleEmiPlugin::acceptsClick));
        registry.addRecipeHandler(WirelessCraftingTermMenu.TYPE, new CraftingModuleEmiTransferHandler<>(true, CraftingModuleEmiPlugin::acceptsClick));
        registry.addRecipeHandler(PatternEncodingTermMenu.TYPE, new CraftingModuleEmiTransferHandler<>(true, CraftingModuleEmiPlugin::acceptsClick));
    }
}
