package me.myogoo.appliedterminalmodules.client;

import appeng.client.gui.style.Blitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Bridges the graphics operations used by this AE2 version. */
record PanelGraphics(GuiGraphicsExtractor gui) {
    void blit(Blitter image) {
        image.blit(gui);
    }

    void text(Font font, String text, int x, int y, int color) {
        gui.text(font, text, x, y, color, false);
    }

    void drawItems(float layerHeight, Runnable draw) {
        draw.run();
    }

    void item(ItemStack stack, int x, int y, @Nullable String label) {
        gui.item(stack, x, y);
        gui.itemDecorations(Minecraft.getInstance().font, stack, x, y, label);
    }
}
