package me.myogoo.appliedterminalmodules.client;

import java.util.HashMap;
import java.util.Map;

import appeng.client.gui.style.Blitter;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** ATM's ScreenStyle artwork. Native items and their highlights are rendered by Myotus. */
public final class ModulePanelStyle extends ModulePanelLayout {
    private final Map<String, Blitter> images = new HashMap<>();
    private final Blitter[] wells;
    private final Map<Integer, Blitter> shorterFrames = new HashMap<>();
    private @Nullable Blitter bottomEdge;

    public static ModulePanelStyle load(String name) {
        return new ModulePanelStyle(name);
    }

    private ModulePanelStyle(String name) {
        super(name);
        wells = new Blitter[slotPositions.length];
        for (int i = 0; i < wells.length; i++) {
            boolean result = wells.length > 1 && i == wells.length - 1;
            if (result) {
                wells[i] = image("result");
            } else if (TerminalModulesClient.CLASSIC_ART) {
                wells[i] = image("slot");
            } else if (name.equals("crafting")) {
                // Keep the inner dividers and outer border of AE2's 3x3 matrix.
                var matrix = style.getImage("matrix").copy();
                wells[i] = matrix.src(matrix.getSrcX() + i % 3 * 18, matrix.getSrcY() + i / 3 * 18, 18, 18);
            } else {
                wells[i] = image("input");
            }
        }
    }

    // Blitters are mutable. Only move copies owned by this panel, never the cached style document.
    private Blitter image(String id) {
        return images.computeIfAbsent(id, key -> style.getImage(key).copy());
    }

    void draw(PanelGraphics graphics, int left, int top) {
        draw(graphics, left, top, height());
    }

    void draw(PanelGraphics graphics, int left, int top, int panelHeight) {
        if (panelHeight == height()) {
            graphics.blit(background.dest(left, top));
        } else {
            // Drop complete unused rows, preserving the frame pixels and the title bar at 1:1 scale.
            int edge = height() - y("grid") - height("grid");
            if (bottomEdge == null) {
                bottomEdge = background.copy().src(background.getSrcX(), background.getSrcY() + height() - edge,
                        width(), edge);
            }
            var body = shorterFrames.computeIfAbsent(panelHeight, h -> background.copy()
                    .src(background.getSrcX(), background.getSrcY(), width(), h - edge));
            graphics.blit(body.dest(left, top));
            graphics.blit(bottomEdge.dest(left, top + panelHeight - edge));
        }
        image(graphics, "badge", left + x("badge"), top + y("badge"));
        label(graphics, "title", left, top, title, 0xff353a4b, false);
        if (!TerminalModulesClient.CLASSIC_ART && wells.length > 1) {
            image(graphics, "arrow", left + x("arrow"), top + y("arrow"));
        }
        for (int i = 0; i < wells.length; i++) {
            var pos = slotPositions[i];
            var well = wells[i];
            graphics.blit(well.dest(left + pos.getX() + 8 - well.getSrcWidth() / 2,
                    top + pos.getY() + 8 - well.getSrcHeight() / 2));
        }
    }

    void image(PanelGraphics graphics, String id, int x, int y) {
        graphics.blit(image(id).dest(x, y));
    }

    void button(PanelGraphics graphics, String id, int left, int top, boolean enabled, boolean hovered,
            @Nullable Component text) {
        String state = !enabled ? "_disabled" : hovered ? "_hover" : "";
        graphics.blit(image(id + state).dest(left + x(id), top + y(id), width(id), height(id)));
        if (text != null) {
            center(graphics, id, left, top, text, enabled ? 0xff303443 : 0xff686d7c);
        }
    }

    void center(PanelGraphics graphics, String id, int left, int top, Component text, int color) {
        label(graphics, id, left, top, text, color, true);
    }

    private void label(PanelGraphics graphics, String id, int left, int top, Component text, int color,
            boolean centered) {
        var font = Minecraft.getInstance().font;
        String clipped = font.substrByWidth(text, width(id)).getString();
        int x = left + x(id) + (centered ? (width(id) - font.width(clipped)) / 2 : 0);
        int y = top + y(id) + (height(id) - font.lineHeight + 1) / 2;
        graphics.text(font, clipped, x, y, color);
    }
}
