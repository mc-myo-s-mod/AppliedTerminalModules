package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;

import appeng.client.Point;
import appeng.menu.SlotSemantics;
import me.myogoo.appliedterminalmodules.client.GearModulePanel;
import me.myogoo.appliedterminalmodules.client.ModulePanelStyle;
import me.myogoo.myotus.api.client.AbstractTerminalModuleWidget;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;

final class PanelSmokeLayout {
    private static final int SLOT_PITCH = 18;

    private PanelSmokeLayout() {}

    static void verifyBounds(AbstractTerminalModuleWidget panel, String name) {
        var style = ModulePanelStyle.load(name);
        var bounds = panel.getBounds();
        require(panel.isVisible() && bounds.getWidth() == style.width() && bounds.getHeight() == style.height(),
                name + " panel is hidden or does not match its style dimensions");
        require(style.y("badge") >= 2 && style.y("badge") + style.height("badge") <= style.dragHeight() - 2
                        && style.x("badge") + style.width("badge") + 4 <= style.x("title"),
                name + " module icon has insufficient padding");
    }

    static Point title(Rect2i bounds, ModulePanelStyle style) {
        return new Point(bounds.getX() + bounds.getWidth() / 2, bounds.getY() + style.dragHeight() / 2);
    }

    static Point widget(Rect2i bounds, ModulePanelStyle style, String name) {
        return new Point(bounds.getX() + style.x(name) + style.width(name) / 2,
                bounds.getY() + style.y(name) + style.height(name) / 2);
    }

    static Point cell(Rect2i bounds, ModulePanelStyle style, int column, int row) {
        return new Point(bounds.getX() + style.x("grid") + column * SLOT_PITCH + SLOT_PITCH / 2,
                bounds.getY() + style.y("grid") + row * SLOT_PITCH + SLOT_PITCH / 2);
    }

    static Point slotCenter(Slot slot) {
        return new Point(slot.x + 8, slot.y + 8);
    }

    static void verifyGear(GearModulePanel panel, String name, List<Slot> slots) {
        verifyBounds(panel, name);
        var style = ModulePanelStyle.load(name);
        var bounds = panel.getBounds();
        require(style.y("grid") >= style.dragHeight() && style.y("grid") + style.height("grid") <= style.height(),
                name + " equipment grid overlaps the title or exceeds the panel");
        int columns = style.width("grid") / SLOT_PITCH;
        int capacity = columns * (style.height("grid") / SLOT_PITCH);
        require(capacity > 0, name + " style has no grid cells");
        for (int i = 0; i < slots.size(); i++) {
            var slot = slots.get(i);
            require(panel.ownsSlot(slot), name + " does not own native slot " + i);
            if (i < capacity) {
                var expected = cell(bounds, style, i % columns, i / columns);
                var actual = slotCenter(slot);
                require(slot.isActive() && actual.getX() == expected.getX() && actual.getY() == expected.getY()
                                && actual.isIn(bounds) && !panel.onMouseDown(actual, 0),
                        name + " native slot does not align with or receive input at grid cell " + i);
            } else {
                require(!slotCenter(slot).isIn(bounds), name + " placed an overflow slot in the initial grid");
            }
        }
        var firstCell = cell(bounds, style, 0, 0);
        if (slots.isEmpty()) {
            require(panel.getTooltip(firstCell.getX(), firstCell.getY()) != null, name + " has no empty gear tooltip");
        } else if (slots.size() > capacity && !name.equals("equipment")) {
            require(panel.onMouseWheel(firstCell, -1) && !slotCenter(slots.getFirst()).isIn(bounds)
                            && slotCenter(slots.get(capacity)).isIn(bounds),
                    name + " did not move its visible slot window down one row");
            require(panel.onMouseWheel(firstCell, 1) && slotCenter(slots.getFirst()).isIn(bounds)
                            && !slotCenter(slots.get(capacity)).isIn(bounds),
                    name + " did not restore the initial slot window");
        }
    }

    record Drop(String name, Rect2i start, Point blocked, long releasedAt) {
        // Catch-up ticks may run in a single frame. Wait for elapsed time and sample the rendered result.
        boolean ready() {
            return System.nanoTime() - releasedAt >= 250_000_000L;
        }

        Rect2i settled(PanelSmokeScreen screen, Item card) {
            screen.renderNow();
            var panel = screen.panel(card);
            var bounds = panel.getBounds();
            require(!panel.isMoving() && !panel.isDragging(), name + " did not settle after release");
            require(!same(start, bounds) && !blocked.isIn(bounds) && screen.fitsOutsideTerminal(bounds),
                    name + " settled at an invalid or unchanged position");
            return bounds;
        }
    }

    static boolean same(Rect2i a, Rect2i b) {
        return a.getX() == b.getX() && a.getY() == b.getY()
                && a.getWidth() == b.getWidth() && a.getHeight() == b.getHeight();
    }

    static Drop startAnimatedDrop(PanelSmokeScreen screen, AbstractTerminalModuleWidget panel, String name) {
        var start = panel.getBounds();
        var title = title(start, ModulePanelStyle.load(name));
        int mx = screen.getGuiLeft() + title.getX(), my = screen.getGuiTop() + title.getY();
        require(screen.mouseClicked(mx, my, 0) && panel.isDragging(), name + " title did not start a drag");

        var offset = dragOffset(start, screen.getGuiLeft(), screen.getGuiTop(), screen.width, screen.height);
        int dx = offset.getX(), dy = offset.getY();
        require(screen.mouseDragged(mx + dx, my + dy, 0, dx, dy), name + " lost its drag capture");
        var legal = panel.getBounds();
        // A nearby edge can snap the panel even during this first, legal part of the drag.
        require(!same(start, legal) && screen.fitsOutsideTerminal(legal) && !panel.isMoving()
                        && new Point(title.getX() + dx, title.getY() + dy).isIn(legal),
                name + " did not follow a valid drag");

        // Myotus tracks the pointer during the drag. Only releasing over an invalid placement animates.
        var inventorySlots = screen.getMenu().getSlots(SlotSemantics.PLAYER_INVENTORY);
        var blocked = slotCenter(inventorySlots.get(inventorySlots.size() / 2));
        int blockedDx = blocked.getX() - start.getX() - start.getWidth() / 2;
        int blockedDy = blocked.getY() - start.getY() - start.getHeight() / 2;
        require(screen.mouseDragged(mx + blockedDx, my + blockedDy, 0, blockedDx - dx, blockedDy - dy)
                        && blocked.isIn(panel.getBounds()),
                name + " did not track the pointer over the native inventory");
        long beforeRelease = System.nanoTime();
        boolean captured = screen.mouseReleased(-1, -1, 0);
        long elapsedMillis = (System.nanoTime() - beforeRelease) / 1_000_000;
        require(captured && !panel.isDragging(),
                name + " lost the outside release after " + elapsedMillis + " ms");
        require(panel.isMoving(), name + " was not animating after release took " + elapsedMillis + " ms");
        return new Drop(name, start, blocked, System.nanoTime());
    }

    private static Point dragOffset(Rect2i bounds, int guiLeft, int guiTop, int screenWidth, int screenHeight) {
        int pixels = 60;
        // Prefer outward movement in the gutter. A panel against the window edge can move vertically.
        if (bounds.getX() < 0 && guiLeft + bounds.getX() >= pixels) return new Point(-pixels, 0);
        if (bounds.getX() >= 0 && guiLeft + bounds.getX() + bounds.getWidth() + pixels <= screenWidth) {
            return new Point(pixels, 0);
        }
        int top = guiTop + bounds.getY();
        int bottom = screenHeight - top - bounds.getHeight();
        require(Math.max(top, bottom) >= pixels, "No bounded drag destination for " + bounds);
        return new Point(0, top >= bottom ? -pixels : pixels);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
