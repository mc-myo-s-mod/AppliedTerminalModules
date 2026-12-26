package me.myogoo.appliedterminalmodules.client;

import java.util.function.Consumer;

import appeng.client.Point;
import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.network.RestockPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class RestockModulePanel extends RestockPanel {
    public RestockModulePanel(MEStorageMenu menu) {
        super(menu);
    }

    @Override
    protected void drawPanelBackground(GuiGraphicsExtractor graphics) {
        style.draw(new PanelGraphics(graphics), getX(), getY());
    }

    @Override
    protected void renderContent(GuiGraphicsExtractor graphics, Point mouse, float layerHeight,
            Consumer<Slot> renderSlot, Consumer<Slot> renderHighlight) {
        drawRestock(new PanelGraphics(graphics), mouse, layerHeight);
    }

    @Override
    protected void send(RestockPacket packet) {
        ClientPacketDistributor.sendToServer(packet);
    }

    @Override
    protected boolean shiftDown() {
        return Minecraft.getInstance().hasShiftDown();
    }

    @Override
    protected boolean selectOnClear() { return false; }
}
