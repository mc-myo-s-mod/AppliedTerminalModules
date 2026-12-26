package me.myogoo.appliedterminalmodules.gametest;

import java.util.LinkedHashMap;
import java.util.Map;

import appeng.client.Point;
import appeng.client.gui.AESubScreen;
import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.TerminalSettingsScreen;
import appeng.client.gui.style.StyleManager;
import appeng.core.localization.ButtonToolTips;
import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.client.ModulePanels;
import me.myogoo.myotus.api.MyotusAPI;
import me.myogoo.myotus.api.client.AbstractTerminalModuleWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;

/** Observe only the real card factories on this terminal. A resize can reuse existing panels. */
final class PanelSmokeScreen extends MEStorageScreen<MEStorageMenu> implements ModulePanels.Observer {
    private final Map<Item, AbstractTerminalModuleWidget> panels = new LinkedHashMap<>();
    private boolean rendered;

    private PanelSmokeScreen(MEStorageMenu menu, String title) {
        super(menu, menu.getPlayerInventory(), Component.literal(title),
                StyleManager.loadStyleDoc("/screens/terminals/terminal.json"));
    }

    static PanelSmokeScreen open(MEStorageMenu menu, String title) {
        var screen = new PanelSmokeScreen(menu, title);
        Minecraft.getInstance().setScreen(screen);
        screen.renderNow();
        return screen;
    }

    @Override
    public void panelCreated(Item card, AbstractTerminalModuleWidget panel) {
        panels.put(card, panel);
        rendered = false;
    }

    @Override
    public void init() {
        rendered = false;
        super.init();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        panels.keySet().removeIf(card -> !MyotusAPI.terminalModules().isInstalled(menu, card));
        rendered = true;
    }

    void renderNow() {
        var client = Minecraft.getInstance();
        require(client.screen == this && client.player.containerMenu == menu, "Smoke terminal is no longer current");
        var graphics = new GuiGraphics(client, client.renderBuffers().bufferSource());
        render(graphics, 0, 0, 0);
        graphics.flush();
    }

    int panelCount() {
        var client = Minecraft.getInstance();
        require(rendered && client.screen == this && client.player.containerMenu == menu,
                "Expected a rendered, current smoke terminal");
        return panels.size();
    }

    AbstractTerminalModuleWidget panel(Item card) {
        require(panelCount() > 0 && panels.containsKey(card) && MyotusAPI.terminalModules().isInstalled(menu, card),
                "Missing installed panel for " + card);
        var panel = panels.get(card);
        require(panel.isVisible(), "Hidden panel for " + card);
        return panel;
    }

    void constrainViewport(Item card) {
        var panel = panel(card);
        resize(Minecraft.getInstance(), 320, 240);
        renderNow();
        require(panels.get(card) == panel && !panel.isVisible(), "Expected a hidden, still installed panel for " + card);
    }

    Slot slotAt(Point point) {
        return menu.slots.stream().filter(Slot::isActive)
                .filter(slot -> isHovering(slot, getGuiLeft() + point.getX(), getGuiTop() + point.getY()))
                .findFirst().orElse(null);
    }

    boolean fitsOutsideTerminal(Rect2i bounds) {
        int x = bounds.getX(), y = bounds.getY();
        int right = x + bounds.getWidth(), bottom = y + bounds.getHeight();
        return getGuiLeft() + x >= 0 && getGuiTop() + y >= 0
                && getGuiLeft() + right <= width && getGuiTop() + bottom <= height
                && (right <= 0 || x >= imageWidth || bottom <= 0 || y >= imageHeight);
    }

    void resetPositions() {
        renderNow();
        var client = Minecraft.getInstance();
        clickButton(this, ButtonToolTips.TerminalSettings.text());
        require(client.screen instanceof TerminalSettingsScreen<?> settings && settings.getParent() == this,
                "Terminal Settings did not open for the smoke terminal");
        clickButton(client.screen, Component.translatable("gui.myotus.config.title"));
        require(client.screen instanceof AESubScreen<?, ?> tab && tab.getParent() == this && tab.getMenu() == menu,
                "Myotus settings tab did not retain the terminal menu");
        clickButton(client.screen, Component.translatable("gui.myotus.terminal_module.reset_positions"));
        clickButton(client.screen, menu.getHost().getMainMenuIcon().getHoverName());
        renderNow();
    }

    private static void clickButton(Screen screen, Component label) {
        var button = screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(value -> value.visible && value.active && label.getString().equals(value.getMessage().getString()))
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing button: " + label.getString()));
        double x = button.getX() + button.getWidth() / 2.0;
        double y = button.getY() + button.getHeight() / 2.0;
        require(screen.mouseClicked(x, y, 0), "Button click was ignored: " + label.getString());
        if (Minecraft.getInstance().screen == screen) screen.mouseReleased(x, y, 0);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
