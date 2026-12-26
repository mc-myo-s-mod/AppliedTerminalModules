package me.myogoo.appliedterminalmodules.client;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.AESubScreen;
import appeng.client.gui.widgets.ConfirmableTextField;
import appeng.menu.AEBaseMenu;
import me.myogoo.appliedterminalmodules.mixin.client.AEBaseScreenInvoker;
import me.myogoo.appliedterminalmodules.network.ModNetwork;
import me.myogoo.appliedterminalmodules.network.WorkstationPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** Uses AE2's sub-screen lifecycle so entering a name never closes the terminal menu. */
final class AnvilRenameScreen<M extends AEBaseMenu> extends AESubScreen<M, AEBaseScreen<M>> {
    private final ConfirmableTextField name;

    private AnvilRenameScreen(AEBaseScreen<M> parent, String initialName) {
        super(parent, "/screens/appliedterminalmodules/anvil_rename.json");
        setTextContent("dialog_title", Component.translatable("gui.appliedterminalmodules.anvil.rename"));
        name = new ConfirmableTextField(style, Minecraft.getInstance().font, 0, 0, 0, 0);
        name.setMaxLength(50);
        name.setValue(initialName);
        name.setOnConfirm(this::apply);
        widgets.add("name", name);
        widgets.add("apply", Button.builder(CommonComponents.GUI_DONE, button -> apply()).build());
        widgets.add("cancel", Button.builder(CommonComponents.GUI_CANCEL, button -> returnToParent()).build());
    }

    static void open(AEBaseScreen<?> parent, String initialName) {
        ((AEBaseScreenInvoker) parent).appliedterminalmodules$switchToScreen(
                new AnvilRenameScreen<>(parent, initialName));
    }

    @Override
    protected void init() {
        super.init();
        setInitialFocus(name);
        name.setHighlightPos(0);
    }

    private void apply() {
        ModNetwork.CHANNEL.sendToServer(new WorkstationPackets.Rename(menu.containerId, name.getValue()));
        returnToParent();
    }

    @Override public void onClose() { returnToParent(); }
}
