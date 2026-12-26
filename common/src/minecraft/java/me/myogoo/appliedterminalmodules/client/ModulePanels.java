package me.myogoo.appliedterminalmodules.client;

import java.util.function.Function;

import me.myogoo.appliedterminalmodules.compat.recipeviewer.ModuleRecipeTransfer;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.integration.ChestKind;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import me.myogoo.myotus.api.MyotusAPI;
import me.myogoo.myotus.api.client.AbstractTerminalModuleWidget;
import me.myogoo.myotus.api.client.TerminalModuleContext;
import net.minecraft.world.item.Item;

/** Myotus creates and owns each panel for the lifetime of its installed card. */
public final class ModulePanels {
    private ModulePanels() {}

    static void register() {
        register(ModItems.EQUIPMENT_MODULE.get(), context -> new GearModulePanel(context, "equipment"));
        register(ModItems.CRAFTING_MODULE.get(), CraftingModulePanel::new);
        register(ModItems.CHARGING_MODULE.get(), ChargingModulePanel::new);
        register(ModItems.RESTOCK_MODULE.get(), context -> new RestockModulePanel(context.menu()));
        for (var kind : ChestKind.values()) {
            if (kind.card().isAvailable()) {
                register(kind.card(), context -> new ChestModulePanel(context, kind));
            }
        }
        for (var kind : WorkstationKind.values()) {
            register(kind.card(), context -> new WorkstationModulePanel(context, kind));
            if (kind == WorkstationKind.STONECUTTING || kind == WorkstationKind.SMITHING) {
                MyotusAPI.Client.registerTerminalModuleRecipeTransfer(kind.card(), ModuleRecipeTransfer.workstation(kind));
            }
        }
        MyotusAPI.Client.registerTerminalModuleRecipeTransfer(ModItems.CRAFTING_MODULE.get(),
                ModuleRecipeTransfer.crafting());

        if (ModItems.CURIOS_MODULE.get().isAvailable()) {
            register(ModItems.CURIOS_MODULE.get(), context -> new GearModulePanel(context, "curios"));
        }
        if (ModItems.ACCESSORIES_MODULE.get().isAvailable()) {
            register(ModItems.ACCESSORIES_MODULE.get(), context -> new GearModulePanel(context, "accessories"));
        }
    }

    private static void register(Item card, Function<TerminalModuleContext, AbstractTerminalModuleWidget> factory) {
        MyotusAPI.Client.registerTerminalModule(card, context -> {
            var panel = factory.apply(context);
            if (context.screen() instanceof Observer observer) {
                observer.panelCreated(card, panel);
            }
            return panel;
        });
    }

    /** Allows a smoke-test screen to observe its own panels without inspecting Myotus internals. */
    public interface Observer {
        void panelCreated(Item card, AbstractTerminalModuleWidget panel);
    }
}
