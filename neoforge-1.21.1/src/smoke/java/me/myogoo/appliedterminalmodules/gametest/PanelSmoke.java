package me.myogoo.appliedterminalmodules.gametest;

import static me.myogoo.appliedterminalmodules.gametest.PanelSmokeLayout.same;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import appeng.client.Point;
import appeng.menu.me.common.MEStorageMenu;
import com.mojang.logging.LogUtils;
import me.myogoo.appliedterminalmodules.client.CraftingModulePanel;
import me.myogoo.appliedterminalmodules.client.GearModulePanel;
import me.myogoo.appliedterminalmodules.client.ModulePanelStyle;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.ModuleSemantics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Real AE2 screen input, config button, layout and texture smoke; excluded from release JARs. */
public final class PanelSmoke {
    private static PanelSmokeScreen screen;
    private static MEStorageMenu menu;
    private static AbstractContainerMenu previousMenu;
    private static final Map<Item, Rect2i> defaults = new LinkedHashMap<>();
    private static final Map<Item, Rect2i> moved = new LinkedHashMap<>();
    private static PanelSmokeLayout.Drop drop;
    private static int ticks;
    private static int previousScale;

    public static boolean tick() {
        var client = Minecraft.getInstance();
        if (ticks++ == 0) {
            previousScale = client.options.guiScale().get();
            client.options.guiScale().set(1);
            client.resizeDisplay();
            previousMenu = client.player.containerMenu;
            menu = new MEStorageMenu(MEStorageMenu.TYPE, 71, client.player.getInventory(),
                    new TestTerminals.TestHost(client.player));
            menu.addSlotListener(new ContainerListener() {
                @Override public void slotChanged(AbstractContainerMenu menu, int slot, ItemStack stack) {}
                @Override public void dataChanged(AbstractContainerMenu menu, int id, int value) {}
            });
            client.player.containerMenu = menu;
            var cards = TestTerminals.cardSlots(menu);
            cards.get(0).set(ModItems.EQUIPMENT_MODULE.toStack());
            cards.get(1).set(ModItems.CRAFTING_MODULE.toStack());
            if (ModItems.CURIOS_MODULE.get().isAvailable() && cards.size() > 2) {
                cards.get(2).set(ModItems.CURIOS_MODULE.toStack());
            }
            // Include the last grid cell and output in the visual regression capture.
            menu.getSlots(ModuleSemantics.CRAFTING).get(8).set(new ItemStack(Items.DIAMOND));
            menu.getSlots(ModuleSemantics.CRAFTING).get(9).set(new ItemStack(Items.GOLD_INGOT, 4));
            screen = PanelSmokeScreen.open(menu, "Panel verification");
        }
        if (ticks == 12) {
            screen.renderNow();
            boolean curios = ModItems.CURIOS_MODULE.get().isAvailable() && TestTerminals.cardSlots(menu).size() > 2;
            require(screen.panelCount() == (curios ? 3 : 2), "Unexpected installed panel count");
            var equipment = ModItems.EQUIPMENT_MODULE.get();
            PanelSmokeLayout.verifyGear((GearModulePanel) screen.panel(equipment), "equipment",
                    menu.getSlots(ModuleSemantics.EQUIPMENT));
            if (curios) {
                PanelSmokeLayout.verifyGear((GearModulePanel) screen.panel(ModItems.CURIOS_MODULE.get()), "curios",
                        menu.getSlots(ModuleSemantics.CURIOS));
            }
            var panel = crafting();
            PanelSmokeLayout.verifyBounds(panel, "crafting");
            for (var slot : TestTerminals.cardSlots(menu)) {
                if (slot.hasItem()) {
                    var card = slot.getItem().getItem();
                    defaults.put(card, screen.panel(card).getBounds());
                }
            }
            screenshot("default");
            var first = menu.getSlots(ModuleSemantics.CRAFTING).getFirst();
            require(!panel.onMouseDown(PanelSmokeLayout.slotCenter(first), 0),
                    "Crafting slot click was consumed by dragging");

            // Give every installed panel a non-default position through real title drags.
            moveGear(equipment, "equipment", true);
            if (curios) moveGear(ModItems.CURIOS_MODULE.get(), "curios", false);
            drop = PanelSmokeLayout.startAnimatedDrop(screen, panel, "crafting");
            var output = menu.getSlots(ModuleSemantics.CRAFTING).getLast();
            require(panel.onMouseDown(PanelSmokeLayout.slotCenter(output), 0), "Moving output slot allowed interaction");
        }
        if (ticks == 18) {
            if (!drop.ready()) {
                ticks--;
                return false;
            }
            var card = ModItems.CRAFTING_MODULE.get();
            moved.put(card, drop.settled(screen, card));
            var panel = crafting();
            var slots = menu.getSlots(ModuleSemantics.CRAFTING);
            require(slots.size() == 10, "Crafting grid and output must have ten slots");
            for (var slot : slots) {
                require(panel.ownsSlot(slot) && slot.isActive() && new Point(slot.x, slot.y).isIn(panel.getBounds())
                                && new Point(slot.x + 15, slot.y + 15).isIn(panel.getBounds()),
                        "Grid/output slot left panel");
                require(!panel.onMouseDown(PanelSmokeLayout.slotCenter(slot), 0),
                        "Stationary crafting slot consumed input");
            }
            screen = PanelSmokeScreen.open(menu, "Panel verification");
        }
        if (ticks == 24) {
            verifyPositions(moved, "Reopening lost the saved position");
            screenshot("dragged");
            int width = screen.width, height = screen.height;
            screen.constrainViewport(ModItems.CRAFTING_MODULE.get());
            screen.resize(client, width, height);
            verifyPositions(moved, "Restoring the viewport lost the saved position");
            screen.resetPositions();
            verifyPositions(defaults, "Position Reset did not restore the open panel");
            screen = PanelSmokeScreen.open(menu, "Panel verification");
        }
        if (ticks == 36) {
            verifyPositions(defaults, "Position Reset did not persist");
            screenshot("reset");
            snapCrafting();
        }
        if (ticks < 42) return false;
        screenshot("snapped");
        screen.resetPositions();
        verifyPositions(defaults, "Position Reset missed the snapped panel");
        client.player.containerMenu = previousMenu;
        client.setScreen(null);
        client.options.guiScale().set(previousScale);
        client.resizeDisplay();
        LogUtils.getLogger().info("ATM PANEL SMOKE PASS: ten native crafting slots, gear layouts, animated title drag, moving output guard, blocked overlap, outside release, resize, reopen, Position Reset and peer snapping");
        return true;
    }

    private static CraftingModulePanel crafting() {
        return (CraftingModulePanel) screen.panel(ModItems.CRAFTING_MODULE.get());
    }

    private static void verifyPositions(Map<Item, Rect2i> expected, String failure) {
        screen.renderNow();
        require(screen.panelCount() == expected.size(), "Unexpected installed module count");
        expected.forEach((card, bounds) -> require(same(bounds, screen.panel(card).getBounds()), failure + ": " + card));
    }

    private static void moveGear(Item card, String name, boolean left) {
        var bounds = defaults.get(card);
        int x = (left ? 12 : screen.width - bounds.getWidth() - 12) - screen.getGuiLeft();
        dragTitle(card, name, x, 12 - screen.getGuiTop());
        screen.renderNow();
        var result = screen.panel(card).getBounds();
        require(!same(bounds, result) && screen.fitsOutsideTerminal(result), name + " did not move");
        moved.put(card, result);
    }

    private static void snapCrafting() {
        var start = crafting().getBounds();
        var peer = screen.panel(ModItems.EQUIPMENT_MODULE.get()).getBounds();
        // The automatic layout uses either a row or stacked panels. Aim three pixels inside the adjacent edge.
        boolean row = start.getY() == peer.getY() && start.getX() > peer.getX();
        int x = peer.getX() + peer.getWidth() - (row ? 0 : start.getWidth());
        int y = peer.getY() + (row ? 0 : peer.getHeight());
        dragTitle(ModItems.CRAFTING_MODULE.get(), "crafting", x - (row ? 3 : 0), y - (row ? 0 : 3));
        screen.renderNow();
        var snapped = crafting().getBounds();
        require(snapped.getX() == x && snapped.getY() == y && !same(start, snapped),
                "Crafting panel did not snap to equipment");
    }

    private static void dragTitle(Item card, String name, int x, int y) {
        var panel = screen.panel(card);
        var start = panel.getBounds();
        var title = PanelSmokeLayout.title(start, ModulePanelStyle.load(name));
        int mx = screen.getGuiLeft() + title.getX(), my = screen.getGuiTop() + title.getY();
        int dx = x - start.getX(), dy = y - start.getY();
        require(screen.mouseClicked(mx, my, 0) && panel.isDragging(), name + " title did not start a drag");
        require(screen.mouseDragged(mx + dx, my + dy, 0, dx, dy), name + " lost its drag capture");
        require(screen.mouseReleased(mx + dx, my + dy, 0) && !panel.isDragging() && !panel.isMoving(),
                name + " did not settle at a legal drop");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    private static void screenshot(String name) {
        var client = Minecraft.getInstance();
        try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            Path path = Path.of("../build/reports/client-smoke/panels",
                    System.getProperty("appliedterminalmodules.recipeViewer", "none"), name + ".png");
            Files.createDirectories(path.getParent());
            image.writeToFile(path);
        } catch (Exception error) { throw new IllegalStateException(error); }
    }
}
