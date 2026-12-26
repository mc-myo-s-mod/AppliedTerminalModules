package me.myogoo.appliedterminalmodules.compat.jei;

import java.util.List;

import appeng.menu.me.common.MEStorageMenu;
import appeng.menu.me.items.BasicCellChestMenu;
import appeng.menu.me.items.CraftingTermMenu;
import appeng.menu.me.items.PatternEncodingTermMenu;
import appeng.menu.me.items.WirelessCraftingTermMenu;
import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.resources.Identifier;

/** Viewer-owned discovery keeps all JEI types out of common and dedicated-server initialization. */
@JeiPlugin
public final class CraftingModuleJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, "crafting_module");
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        // JEI looks up the exact class, not assignable superclasses. Universal fallback preserves
        // any category-specific handlers installed by AE2 or another addon.
        for (var menuClass : List.of(MEStorageMenu.class, BasicCellChestMenu.class, CraftingTermMenu.class,
                WirelessCraftingTermMenu.class, PatternEncodingTermMenu.class)) {
            registration.addUniversalRecipeTransferHandler(
                    new CraftingModuleJeiTransferHandler(menuClass, registration.getTransferHelper()));
        }
    }
}
