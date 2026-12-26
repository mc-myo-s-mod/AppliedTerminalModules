package me.myogoo.appliedterminalmodules.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import appeng.client.Point;
import appeng.client.gui.style.Blitter;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.style.StyleManager;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;

/** Panel-local geometry shared by native slots, drawing and input across the three AE2 versions. */
abstract class ModulePanelLayout {
    final ScreenStyle style;
    final Blitter background;
    final Component title;
    final Point[] slotPositions;
    private final Rect2i bounds;
    private final Map<String, Rect2i> widgets = new HashMap<>();

    ModulePanelLayout(String name) {
        style = StyleManager.loadStyleDoc("/screens/appliedterminalmodules/" + name + ".json");
        background = Objects.requireNonNull(style.getBackground(), name + " needs a background");
        bounds = new Rect2i(0, 0, background.getSrcWidth(), background.getSrcHeight());
        title = Component.translatable("gui.appliedterminalmodules." + name.replace("_narrow", ""));
        // Myotus groups every native slot in one module semantic. Index its slots in menu order.
        slotPositions = new Point[style.getSlots().size()];
        for (int i = 0; i < slotPositions.length; i++) {
            slotPositions[i] = Objects.requireNonNull(style.getSlots().get(Integer.toString(i)),
                    name + " is missing slot " + i).resolve(bounds);
        }
    }

    public final int width() { return bounds.getWidth(); }
    public final int height() { return bounds.getHeight(); }
    public final int dragHeight() { return height("drag"); }
    public final int x(String id) { return widget(id).getX(); }
    public final int y(String id) { return widget(id).getY(); }
    public final int width(String id) { return widget(id).getWidth(); }
    public final int height(String id) { return widget(id).getHeight(); }

    private Rect2i widget(String id) {
        return widgets.computeIfAbsent(id, key -> {
            var widget = style.getWidget(key);
            var pos = widget.resolve(bounds);
            return new Rect2i(pos.getX(), pos.getY(), widget.getWidth(), widget.getHeight());
        });
    }

    final boolean hit(String id, int localX, int localY) {
        var box = widget(id);
        int dx = localX - box.getX(), dy = localY - box.getY();
        return dx >= 0 && dy >= 0 && dx < box.getWidth() && dy < box.getHeight();
    }

    final PanelGrid slotGrid() {
        return PanelGrid.slots(x("grid"), y("grid"), width("grid"), height("grid"));
    }

    final void positionSlots(List<? extends Slot> slots, int left, int top) {
        for (int i = 0; i < slots.size(); i++) {
            var pos = slotPositions[i];
            var slot = slots.get(i);
            slot.x = left + pos.getX();
            slot.y = top + pos.getY();
        }
    }
}
