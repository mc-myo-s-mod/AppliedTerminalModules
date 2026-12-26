package me.myogoo.appliedterminalmodules.client;

import appeng.client.gui.style.Blitter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Bridges the graphics operations used by this AE2 version. */
record PanelGraphics(GuiGraphics gui) {
    void blit(Blitter image) {
        image.blit(gui);
    }

    void text(Font font, String text, int x, int y, int color) {
        gui.drawString(font, text, x, y, color, false);
    }

    void drawItems(float layerHeight, Runnable draw) {
        gui.pose().pushPose();
        try {
            gui.pose().translate(0, 0, layerHeight * 0.1f);
            gui.pose().scale(1, 1, layerHeight / 1000);
            draw.run();
            gui.flush();
        } finally {
            gui.pose().popPose();
        }
    }

    void item(ItemStack stack, int x, int y, @Nullable String label) {
        gui.renderItem(stack, x, y);
        gui.renderItemDecorations(Minecraft.getInstance().font, stack, x, y, label);
    }
}
