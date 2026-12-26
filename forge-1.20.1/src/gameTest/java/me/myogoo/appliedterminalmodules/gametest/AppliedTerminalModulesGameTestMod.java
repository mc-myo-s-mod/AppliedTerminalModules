package me.myogoo.appliedterminalmodules.gametest;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;

@Mod("appliedterminalmodules_gametest")
public final class AppliedTerminalModulesGameTestMod {
    public AppliedTerminalModulesGameTestMod() {
        MinecraftForge.EVENT_BUS.addGenericListener(ItemStack.class, ChargingModuleGameTests::attachTestEnergy);
    }
}
