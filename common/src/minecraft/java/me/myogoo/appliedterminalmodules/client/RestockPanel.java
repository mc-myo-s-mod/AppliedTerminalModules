package me.myogoo.appliedterminalmodules.client;

import java.util.List;

import appeng.client.Point;
import appeng.client.gui.Tooltip;
import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.menu.RestockModule;
import me.myogoo.appliedterminalmodules.network.RestockPacket;
import me.myogoo.myotus.api.client.AbstractTerminalModuleWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

abstract class RestockPanel extends AbstractTerminalModuleWidget {
    private static final int COLUMNS = 3;
    protected final ModulePanelStyle style;
    private final PanelGrid grid;
    private final MEStorageMenu menu;
    private ItemStack cardSnapshot;
    private List<RestockModule.Entry> entries;
    private int selected;

    RestockPanel(MEStorageMenu menu) {
        this(menu, ModulePanelStyle.load("restock"));
    }

    private RestockPanel(MEStorageMenu menu, ModulePanelStyle style) {
        super(style.width(), style.height());
        this.style = style;
        this.menu = menu;
        this.grid = new PanelGrid(style.x("grid"), style.y("grid"), COLUMNS, COLUMNS,
                style.width("grid") / COLUMNS, style.height("grid") / COLUMNS);
        updateContent();
    }

    @Override protected int dragHandleHeight() { return style.dragHeight(); }

    @Override
    protected void updateContent() {
        // Layout, drag and draw hooks can run repeatedly without any card data changing.
        var snapshot = RestockModule.cardSnapshot(menu);
        if (cardSnapshot == null || !ItemStack.matches(cardSnapshot, snapshot)) {
            cardSnapshot = snapshot;
            entries = RestockModule.entries(menu, snapshot);
        }
    }

    protected final void drawRestock(PanelGraphics graphics, Point mouse, float layerHeight) {
        int left = getX(), top = getY();
        boolean hasSelected = !entries.get(selected).template().isEmpty();
        boolean hasAny = entries.stream().anyMatch(entry -> !entry.template().isEmpty());
        boolean allowHover = !isMoving() && !isDragging() && mouse.getY() >= top + dragHandleHeight();

        int localX = mouse.getX() - left, localY = mouse.getY() - top;
        int hovered = allowHover ? entryAt(mouse.getX(), mouse.getY()) : -1;
        for (int i = 0; i < entries.size(); i++) {
            style.image(graphics, "slot", cellX(i), cellY(i));
        }
        style.image(graphics, "selected", cellX(selected), cellY(selected));
        if (hovered >= 0) {
            style.image(graphics, "hover", cellX(hovered), cellY(hovered));
        }
        style.button(graphics, "minus", left, top, hasSelected, allowHover && style.hit("minus", localX, localY), null);
        style.button(graphics, "plus", left, top, hasSelected, allowHover && style.hit("plus", localX, localY), null);
        style.button(graphics, "fill", left, top, hasAny, allowHover && style.hit("fill", localX, localY),
                Component.translatable("gui.appliedterminalmodules.restock.fill"));
        String target = hasSelected ? Integer.toString(entries.get(selected).target()) : "—";
        style.center(graphics, "target", left, top, Component.literal(target), 0xff353a4b);

        graphics.drawItems(layerHeight, () -> {
            for (int i = 0; i < entries.size(); i++) {
                var entry = entries.get(i);
                if (entry.template().isEmpty()) continue;
                int count = entry.target();
                String label = count >= 1000 ? count / 1000 + "k+" : Integer.toString(count);
                graphics.item(entry.template(), cellX(i) + 1, cellY(i) + 1, label);
            }
        });
    }

    @Override
    protected boolean onContentMouseDown(Point mouse, int button) {
        int index = entryAt(mouse.getX(), mouse.getY());
        if (index >= 0) {
            if (button == 0 || selectOnClear()) selected = index;
            if (button == 1) send(RestockModule.CLEAR, index, 0);
            else if (button == 0 && !menu.getCarried().isEmpty()) send(RestockModule.CONFIGURE, index, 0);
            return true;
        }
        int x = mouse.getX() - getX(), y = mouse.getY() - getY();
        int step = (button == 1 || shiftDown()) ? 64 : 1;
        if (style.hit("minus", x, y)) {
            adjust(-step);
        } else if (style.hit("plus", x, y)) {
            adjust(step);
        } else if (button == 0 && style.hit("fill", x, y)
                && entries.stream().anyMatch(e -> !e.template().isEmpty())) {
            send(RestockModule.FILL, 0, 0);
        }
        return true;
    }

    @Override
    protected boolean onContentMouseWheel(Point mouse, double delta) {
        int index = entryAt(mouse.getX(), mouse.getY());
        if (index < 0 && overAmount(mouse.getX(), mouse.getY())) {
            index = selected;
        }
        if (index >= 0 && delta != 0) {
            selected = index;
            adjust((delta > 0 ? 1 : -1) * (shiftDown() ? 64 : 1));
            return true;
        }
        return false;
    }

    private void adjust(int delta) {
        if (!entries.get(selected).template().isEmpty()) send(RestockModule.ADJUST, selected, delta);
    }

    private void send(int action, int index, int delta) {
        send(new RestockPacket(menu.containerId, action, index, delta));
    }

    protected abstract void send(RestockPacket packet);

    protected abstract boolean shiftDown();

    protected boolean selectOnClear() { return true; }

    private int cellX(int index) { return getX() + grid.x(index); }
    private int cellY(int index) { return getY() + grid.y(index); }

    private int entryAt(int mouseX, int mouseY) {
        return grid.cellAt(mouseX - getX(), mouseY - getY());
    }

    private boolean overAmount(int mouseX, int mouseY) {
        int x = mouseX - getX(), y = mouseY - getY();
        return style.hit("target", x, y) || style.hit("minus", x, y) || style.hit("plus", x, y);
    }

    @Override
    public @Nullable Tooltip getTooltip(int mouseX, int mouseY) {
        if (!isVisible() || isMoving() || isDragging() || mouseY < getY() + dragHandleHeight()) return null;
        int index = entryAt(mouseX, mouseY);
        if (index >= 0) {
            var entry = entries.get(index);
            return entry.template().isEmpty()
                    ? new Tooltip(Component.translatable("gui.appliedterminalmodules.restock.configure"))
                    : new Tooltip(entry.template().getHoverName(),
                            Component.translatable("gui.appliedterminalmodules.restock.entry",
                                    RestockModule.count(menu, entry.template()), entry.target()),
                            Component.translatable("gui.appliedterminalmodules.restock.configure"),
                            Component.translatable("gui.appliedterminalmodules.restock.adjust"));
        }
        if (style.hit("fill", mouseX - getX(), mouseY - getY())) {
            return new Tooltip(Component.translatable("gui.appliedterminalmodules.restock.fill_hint"));
        }
        if (overAmount(mouseX, mouseY)) {
            var current = entries.get(selected);
            var hint = Component.translatable("gui.appliedterminalmodules.restock.adjust");
            return current.template().isEmpty() ? new Tooltip(hint) : new Tooltip(
                    Component.translatable("gui.appliedterminalmodules.restock.target", current.target()), hint);
        }
        return new Tooltip(Component.translatable("gui.appliedterminalmodules.restock"));
    }
}
