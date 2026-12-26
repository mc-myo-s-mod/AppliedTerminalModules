package me.myogoo.appliedterminalmodules.client;

import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = AppliedTerminalModules.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TerminalModulesClient {
    static final boolean CLASSIC_ART = true;

    private TerminalModulesClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(ModulePanels::register);
    }
}
