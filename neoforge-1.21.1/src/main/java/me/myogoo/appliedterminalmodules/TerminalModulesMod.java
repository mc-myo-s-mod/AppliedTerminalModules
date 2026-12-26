package me.myogoo.appliedterminalmodules;

import me.myogoo.appliedterminalmodules.compat.curios.CuriosModuleProvider;
import me.myogoo.appliedterminalmodules.compat.accessories.AccessoriesModuleProvider;
import me.myogoo.appliedterminalmodules.data.ModuleDataGenerators;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.integration.ChestIntegrations;
import me.myogoo.appliedterminalmodules.menu.CraftingModuleProvider;
import me.myogoo.appliedterminalmodules.menu.ChargingModuleProvider;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import me.myogoo.appliedterminalmodules.menu.WorkstationModuleProvider;
import me.myogoo.appliedterminalmodules.menu.EquipmentModuleProvider;
import me.myogoo.appliedterminalmodules.menu.ModuleSemantics;
import me.myogoo.appliedterminalmodules.network.TransferCraftingRecipePacket;
import me.myogoo.appliedterminalmodules.network.WorkstationPackets;
import me.myogoo.appliedterminalmodules.network.ChestStatePacket;
import me.myogoo.appliedterminalmodules.network.RestockPacket;
import me.myogoo.myotus.api.MyotusAPI;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(AppliedTerminalModules.MOD_ID)
public final class TerminalModulesMod {
    public TerminalModulesMod(IEventBus bus) {
        ModItems.ITEMS.register(bus);
        ModItems.TABS.register(bus);
        bus.addListener(this::commonSetup);
        bus.addListener(ModuleDataGenerators::gatherData);
        bus.addListener(TransferCraftingRecipePacket::register);
        bus.addListener(WorkstationPackets::register);
        bus.addListener(RestockPacket::register);
        bus.addListener(ChestStatePacket::register);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            var modules = MyotusAPI.terminalModules();
            ChestIntegrations.register();
            modules.register(ModItems.EQUIPMENT_MODULE.get(), ModuleSemantics.EQUIPMENT,
                    new EquipmentModuleProvider());
            modules.register(ModItems.CRAFTING_MODULE.get(), ModuleSemantics.CRAFTING,
                    new CraftingModuleProvider());
            modules.register(ModItems.CHARGING_MODULE.get(), ModuleSemantics.CHARGING,
                    new ChargingModuleProvider());
            modules.register(ModItems.RESTOCK_MODULE.get());
            for (var kind : WorkstationKind.values()) {
                modules.register(kind.card(), kind.semantic(), new WorkstationModuleProvider(kind));
            }
            if (ModItems.CURIOS_MODULE.get().isAvailable()) {
                modules.register(ModItems.CURIOS_MODULE.get(), ModuleSemantics.CURIOS,
                        new CuriosModuleProvider());
            }
            if (ModItems.ACCESSORIES_MODULE.get().isAvailable()) {
                modules.register(ModItems.ACCESSORIES_MODULE.get(), ModuleSemantics.ACCESSORIES,
                        new AccessoriesModuleProvider());
            }
        });
    }
}
