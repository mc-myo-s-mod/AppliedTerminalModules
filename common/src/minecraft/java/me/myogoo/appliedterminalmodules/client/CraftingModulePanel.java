package me.myogoo.appliedterminalmodules.client;

import me.myogoo.myotus.api.client.TerminalModuleContext;

public final class CraftingModulePanel extends StyledSlotPanel {
    public CraftingModulePanel(TerminalModuleContext context) {
        super(context, ModulePanelStyle.load("crafting"));
    }
}
