package me.myogoo.appliedterminalmodules.client;

import java.util.List;

import appeng.client.Point;
import appeng.client.gui.Tooltip;
import appeng.client.gui.widgets.Scrollbar;
import me.myogoo.myotus.api.client.TerminalModuleContext;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

abstract class SlotGridPanel extends StyledSlotPanel {
    protected PanelGrid grid;
    private @Nullable Scrollbar scrollbar;

    SlotGridPanel(TerminalModuleContext context, ModulePanelStyle style) {
        super(context, style);
        grid = style.slotGrid();
        configureScrollbar(getSlots().size(), 0);
    }

    /** Myotus keeps each widget when its terminal is resized. Only the viewport changes. */
    protected final void useGridStyle(ModulePanelStyle nextStyle) {
        if (style == nextStyle) return;
        var nextGrid = nextStyle.slotGrid();
        int count = slotCount();
        int row = scrollbar == null ? 0 : grid.reflowRow(scrollbar.getCurrentScroll(), count, nextGrid);
        style = nextStyle;
        grid = nextGrid;
        configureScrollbar(count, row);
    }

    private void configureScrollbar(int count, int row) {
        if (getSlots().size() <= grid.capacity()) {
            scrollbar = null;
            return;
        }
        scrollbar = new Scrollbar(Scrollbar.SMALL);
        scrollbar.setHeight(style.height("scroll"));
        scrollbar.setCaptureMouseWheel(false);
        scrollbar.setRange(0, grid.scrollRows(count), 1);
        scrollbar.setCurrentScroll(row);
    }

    protected int slotCount() { return getSlots().size(); }

    protected Component emptyMessage() {
        return Component.translatable("gui.appliedterminalmodules.no_slots");
    }

    protected boolean scrollable() { return scrollbar != null && slotCount() > grid.capacity(); }

    @Override
    protected List<Slot> visibleSlots() {
        int count = slotCount();
        int first = scrollbar == null ? 0 : Math.min(grid.scrollRows(count), scrollbar.getCurrentScroll()) * grid.columns();
        var slots = getSlots();
        return slots.subList(first, Math.min(first + grid.capacity(), count));
    }

    @Override
    protected void updateSlotPositions() {
        if (scrollbar != null) {
            scrollbar.setRange(0, grid.scrollRows(slotCount()), 1);
            scrollbar.setPosition(new Point(getX() + style.x("scroll"), getY() + style.y("scroll")));
        }
        // Myotus hides all owned slots before this hook. Only position the current window.
        var slots = visibleSlots();
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            slot.x = cellX(i) + 1;
            slot.y = cellY(i) + 1;
        }
    }

    private int cellX(int index) { return getX() + grid.x(index); }
    private int cellY(int index) { return getY() + grid.y(index); }

    @Override
    protected void drawControls(PanelGraphics graphics, Point mouse, float layerHeight) {
        int count = visibleSlots().size();
        if (count == 0) {
            int hiddenHeight = style.height() - getBounds().getHeight();
            style.center(graphics, "grid", getX(), getY() - hiddenHeight / 2, emptyMessage(), 0xff565962);
        }
        for (int i = 0; i < count; i++) {
            style.image(graphics, "slot", cellX(i), cellY(i));
        }
        if (scrollable()) {
            drawRail(graphics);
            scrollbar.drawForegroundLayer(graphics.gui(), getBounds(), mouse);
        }
    }

    protected void drawRail(PanelGraphics graphics) {}

    @Override
    protected boolean onContentMouseDown(Point mouse, int button) {
        if (scrollable() && mouse.isIn(scrollbar.getBounds()) && scrollbar.onMouseDown(mouse, button)) {
            updateContent();
            return true;
        }
        return super.onContentMouseDown(mouse, button);
    }

    @Override
    protected boolean onContentMouseUp(Point mouse, int button) {
        return scrollbar != null && scrollbar.onMouseUp(mouse, button);
    }

    @Override
    protected boolean onContentMouseDrag(Point mouse, int button) {
        if (scrollable() && scrollbar.onMouseDrag(mouse, button)) {
            updateContent();
            return true;
        }
        return false;
    }

    @Override
    protected boolean onContentMouseWheel(Point mouse, double delta) {
        if (scrollable() && scrollbar.onMouseWheel(mouse, delta)) {
            updateContent();
            return true;
        }
        return false;
    }

    @Override
    public void tick() {
        if (scrollable() && isVisible()) {
            int before = scrollbar.getCurrentScroll();
            scrollbar.tick();
            if (before != scrollbar.getCurrentScroll()) {
                updateContent();
            }
        }
    }

    @Override
    public @Nullable Tooltip getTooltip(int mouseX, int mouseY) {
        if (!isVisible() || isDragging() || isMoving() || mouseY < getY() + dragHandleHeight()) {
            return null;
        }
        return slotCount() == 0 && new Point(mouseX, mouseY).isIn(getBounds())
                ? new Tooltip(emptyMessage()) : null;
    }
}
