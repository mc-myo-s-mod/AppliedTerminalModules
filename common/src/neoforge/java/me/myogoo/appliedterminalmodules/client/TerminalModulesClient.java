package me.myogoo.appliedterminalmodules.client;

import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@Mod(value = AppliedTerminalModules.MOD_ID, dist = Dist.CLIENT)
public final class TerminalModulesClient {
    static final boolean CLASSIC_ART = false;

    public TerminalModulesClient(IEventBus bus) {
        bus.addListener(TerminalModulesClient::setup);
    }

    private static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(ModulePanels::register);
    }
}
