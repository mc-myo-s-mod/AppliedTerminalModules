package me.myogoo.appliedterminalmodules.client;

import java.util.function.Consumer;

import appeng.client.Point;
import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.network.RestockPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;

public final class RestockModulePanel extends RestockPanel {
    public RestockModulePanel(MEStorageMenu menu) {
        super(menu);
    }

    @Override
    protected void drawPanelBackground(GuiGraphics graphics) {
        style.draw(new PanelGraphics(graphics), getX(), getY());
    }

    @Override
    protected void renderContent(GuiGraphics graphics, Point mouse, float layerHeight,
            Consumer<Slot> renderSlot, Consumer<Slot> renderHighlight) {
        drawRestock(new PanelGraphics(graphics), mouse, layerHeight);
    }

    @Override
    protected void send(RestockPacket packet) {
        PacketDistributor.sendToServer(packet);
    }

    @Override
    protected boolean shiftDown() {
        return Screen.hasShiftDown();
    }
}
