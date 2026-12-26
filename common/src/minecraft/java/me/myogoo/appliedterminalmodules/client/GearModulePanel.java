package me.myogoo.appliedterminalmodules.client;

import me.myogoo.myotus.api.client.TerminalModuleContext;

public final class GearModulePanel extends SlotGridPanel {
    public GearModulePanel(TerminalModuleContext context, String name) {
        super(context, ModulePanelStyle.load(name));
    }
}
