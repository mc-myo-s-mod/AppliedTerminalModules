package me.myogoo.appliedterminalmodules.client;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.AESubScreen;
import appeng.menu.AEBaseMenu;
import me.myogoo.appliedterminalmodules.network.WorkstationPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;

final class AnvilRenameScreen<M extends AEBaseMenu> extends AESubScreen<M, AEBaseScreen<M>> {
    private final EditBox nameField;

    private AnvilRenameScreen(AEBaseScreen<M> parent, String initialName) {
        super(parent, "/screens/appliedterminalmodules/anvil_rename.json");
        nameField = new EditBox(Minecraft.getInstance().font, 0, 0, 200, 20,
                Component.translatable("gui.appliedterminalmodules.anvil.rename"));
        nameField.setMaxLength(50);
        nameField.setValue(initialName);
        widgets.add("name", nameField);
        widgets.addButton("apply", Component.translatable("gui.appliedterminalmodules.anvil.rename"), this::apply);
        widgets.addButton("cancel", CommonComponents.GUI_CANCEL, this::returnToParent);
        setTextContent(TEXT_ID_DIALOG_TITLE, Component.translatable("gui.appliedterminalmodules.anvil.rename"));
    }

    static void open(AEBaseScreen<?> parent, String initialName) {
        parent.switchToScreen(new AnvilRenameScreen<>(parent, initialName));
    }

    @Override
    protected void init() {
        super.init();
        setInitialFocus(nameField);
        nameField.setFocused(true);
    }

    @Override
    public void onClose() {
        returnToParent();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) {
            returnToParent();
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            apply();
            return true;
        }
        if (nameField.keyPressed(event) || nameField.canConsumeInput()) {
            return true;
        }
        return super.keyPressed(event);
    }

    private void apply() {
        ClientPacketDistributor.sendToServer(new WorkstationPackets.Rename(menu.containerId, nameField.getValue()));
        returnToParent();
    }
}
