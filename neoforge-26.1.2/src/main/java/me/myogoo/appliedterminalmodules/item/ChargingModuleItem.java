package me.myogoo.appliedterminalmodules.item;

import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.menu.ChargingModuleProvider;
import net.minecraft.world.item.ItemStack;

public final class ChargingModuleItem extends ModuleItem {
    public ChargingModuleItem(Properties properties) {
        super(properties);
    }

    @Override
    public void onTerminalTick(MEStorageMenu menu, ItemStack stack) {
        ChargingModuleProvider.tick(menu);
    }

}
