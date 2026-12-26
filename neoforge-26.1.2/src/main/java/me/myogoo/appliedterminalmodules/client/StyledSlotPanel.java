package me.myogoo.appliedterminalmodules.client;

import java.util.function.Consumer;

import appeng.client.Point;
import me.myogoo.myotus.api.client.AbstractSlotTerminalModuleWidget;
import me.myogoo.myotus.api.client.TerminalModuleContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;

/** Styled native slot layouts. Myotus still controls visibility, input, animation and placement. */
abstract class StyledSlotPanel extends AbstractSlotTerminalModuleWidget {
    protected ModulePanelStyle style;

    StyledSlotPanel(TerminalModuleContext context, ModulePanelStyle style) {
        super(context.menu(), context.requireSemantic(), style.width(), style.height());
        this.style = style;
    }

    @Override
    protected int dragHandleHeight() {
        return style.dragHeight();
    }

    @Override
    protected void updateSlotPositions() {
        style.positionSlots(getSlots(), getX(), getY());
    }

    @Override
    protected final void drawPanelBackground(GuiGraphicsExtractor graphics) {
        style.draw(new PanelGraphics(graphics), getX(), getY(), getBounds().getHeight());
    }

    @Override
    protected final void renderContent(GuiGraphicsExtractor gui, Point mouse, float layerHeight,
            Consumer<Slot> renderSlot, Consumer<Slot> renderHighlight) {
        drawControls(new PanelGraphics(gui), mouse, layerHeight);
        super.renderContent(gui, mouse, layerHeight, renderSlot, renderHighlight);
    }

    protected void drawControls(PanelGraphics graphics, Point mouse, float layerHeight) {}
}
