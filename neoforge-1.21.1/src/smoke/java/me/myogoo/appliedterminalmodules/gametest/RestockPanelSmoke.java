package me.myogoo.appliedterminalmodules.gametest;

import static me.myogoo.appliedterminalmodules.gametest.PanelSmokeLayout.same;

import appeng.client.Point;
import appeng.menu.me.common.MEStorageMenu;
import com.mojang.logging.LogUtils;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import me.myogoo.appliedterminalmodules.client.ModulePanelStyle;
import me.myogoo.appliedterminalmodules.client.RestockModulePanel;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.RestockModule;
import me.myogoo.appliedterminalmodules.network.RestockPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/** UI and emitted requests only. Fake-menu requests are intercepted, never treated as server success. */
public final class RestockPanelSmoke {
    private static final int COLUMNS = 3;
    private static final int CELL_PITCH = 20;
    private static final String CAPTURE = "atm_restock_smoke";
    private static final int[] TARGETS = {1, 16, 64, 65, 128, 999, 1000, 2304, 32};
    private static final ConcurrentLinkedQueue<RestockPacket> requests = new ConcurrentLinkedQueue<>();
    private static PanelSmokeScreen screen;
    private static MEStorageMenu menu;
    private static AbstractContainerMenu previousMenu;
    private static Screen previousScreen;
    private static List<ItemStack> contents;
    private static ItemStack carried;
    private static Rect2i defaults, moved;
    private static Channel channel;
    private static int previousScale, phase, phaseTicks, step;
    private static boolean initialized, complete;
    private static PanelSmokeLayout.Drop drop;

    private RestockPanelSmoke() {}

    /** Called after WorkstationPanelSmoke by the development-only ClientSmoke runner. */
    public static boolean tick() {
        if (complete) return true;
        try {
            if (!initialized) begin();
            phaseTicks++;
            switch (phase) {
                case 0 -> {
                    if (phaseTicks < 12) return false;
                    verifyTargets();
                    defaults = panel().getBounds();
                    screenshot("nine-targets");
                    exerciseInput();
                    next(1);
                }
                case 1 -> {
                    if (phaseTicks < 12) return false;
                    require(List.copyOf(requests).equals(List.of(
                            packet(RestockModule.ADJUST, 5, -step), packet(RestockModule.ADJUST, 5, step),
                            packet(RestockModule.ADJUST, 7, step), packet(RestockModule.ADJUST, 7, -step),
                            packet(RestockModule.CONFIGURE, 8, 0), packet(RestockModule.CLEAR, 8, 0),
                            packet(RestockModule.FILL, 0, 0))), "Restock controls emitted incorrect requests: " + requests);
                    unchanged();
                    // Simulate the ordinary card-slot sync, without claiming a real server adjustment succeeded.
                    var card = RestockModule.cardSnapshot(menu);
                    var data = card.get(DataComponents.CUSTOM_DATA).copyTag();
                    data.getList("appliedterminalmodules:restock", net.minecraft.nbt.Tag.TAG_COMPOUND)
                            .getCompound(7).putInt("target", 128);
                    card.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
                    TestTerminals.cardSlots(menu).getFirst().set(card);
                    screen.renderNow();
                    requireTargetTooltip(128);
                    contents = snapshot();
                    screenshot("selected-synced-target");
                    startDrag();
                    next(2);
                }
                case 2 -> {
                    if (!drop.ready()) return false;
                    moved = drop.settled(screen, ModItems.RESTOCK_MODULE.get());
                    unchanged();
                    screenshot("dragged");
                    openScreen();
                    next(3);
                }
                case 3 -> {
                    if (phaseTicks < 12) return false;
                    screen.renderNow();
                    require(same(moved, panel().getBounds()), "Reopening lost Restock position");
                    unchanged();
                    screenshot("reopened");
                    screen.resetPositions();
                    require(same(defaults, panel().getBounds()), "Position Reset missed the open Restock panel");
                    unchanged();
                    openScreen();
                    next(4);
                }
                case 4 -> {
                    if (phaseTicks < 12) return false;
                    screen.renderNow();
                    require(same(defaults, panel().getBounds()), "Restock reset did not persist after reopening");
                    unchanged();
                    screenshot("reset");
                    restore();
                    complete = true;
                    LogUtils.getLogger().info("ATM RESTOCK PANEL SMOKE PASS: nine ghost targets including >64/2304, exact quantity tooltips, selection, +/-/wheel/configure/clear/fill request capture, no native slot or cursor mutation, live card sync, animated drag/outside release/reopen, actual registered Position Reset; fake-menu requests intercepted, no server fill success claimed");
                    return true;
                }
                default -> throw new IllegalStateException("Unknown Restock smoke phase");
            }
            return false;
        } catch (RuntimeException | Error error) {
            if (initialized) restore();
            throw error;
        }
    }

    private static void begin() {
        var client = Minecraft.getInstance();
        previousMenu = client.player.containerMenu;
        previousScreen = client.screen;
        previousScale = client.options.guiScale().get();
        initialized = true;
        client.options.guiScale().set(1);
        client.resizeDisplay();
        menu = new MEStorageMenu(MEStorageMenu.TYPE, 74, new Inventory(client.player), new TestTerminals.TestHost(client.player));
        menu.addSlotListener(new ContainerListener() {
            @Override public void slotChanged(AbstractContainerMenu container, int slot, ItemStack stack) {}
            @Override public void dataChanged(AbstractContainerMenu container, int id, int value) {}
        });
        var card = ModItems.RESTOCK_MODULE.toStack();
        var list = new ListTag();
        for (int i = 0; i < TARGETS.length; i++) {
            var template = new ItemStack(i % 2 == 0 ? Items.DIAMOND : Items.SNOWBALL);
            template.set(DataComponents.CUSTOM_NAME, Component.literal("Ghost target " + i));
            var entry = new CompoundTag();
            entry.put("item", template.save(client.player.registryAccess()));
            entry.putInt("target", TARGETS[i]);
            list.add(entry);
        }
        var data = new CompoundTag();
        data.put("appliedterminalmodules:restock", list);
        card.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        TestTerminals.cardSlots(menu).getFirst().set(card);
        var entries = RestockModule.entries(menu);
        menu.getPlayerInventory().setItem(0, entries.get(0).template().copyWithCount(17));
        menu.getPlayerInventory().setItem(1, entries.get(7).template().copyWithCount(11));
        client.player.containerMenu = menu;
        carried = menu.getCarried().copy();
        channel = client.getConnection().getConnection().channel();
        channel.pipeline().addLast(CAPTURE, new ChannelOutboundHandlerAdapter() {
            @Override public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) throws Exception {
                if (message instanceof ServerboundCustomPayloadPacket custom
                        && custom.payload() instanceof RestockPacket packet && packet.containerId() == menu.containerId) {
                    requests.add(packet);
                    promise.setSuccess();
                } else {
                    super.write(context, message, promise);
                }
            }
        });
        openScreen();
        contents = snapshot();
    }

    private static void verifyTargets() {
        screen.renderNow();
        require(screen.panelCount() == 1, "Expected only the Restock panel");
        PanelSmokeLayout.verifyBounds(panel(), "restock");
        var style = ModulePanelStyle.load("restock");
        require(style.width("grid") == COLUMNS * CELL_PITCH && style.height("grid") == COLUMNS * CELL_PITCH,
                "Restock panel style does not fit a 3 by 3 grid at 20 px pitch");
        var entries = RestockModule.entries(menu);
        require(entries.size() == 9, "Restock does not expose nine ghost entries");
        for (int i = 0; i < 9; i++) {
            var point = ghost(i);
            require(entries.get(i).target() == TARGETS[i] && entries.get(i).template().getCount() == 1,
                    "Ghost quantity changed template stack count at " + i);
            require(menu.slots.stream().noneMatch(panel()::ownsSlot) && screen.slotAt(point) == null,
                    "Ghost template became a native inventory slot");
            var tooltip = panel().getTooltip(point.getX(), point.getY());
            var expected = Component.translatable("gui.appliedterminalmodules.restock.entry",
                    i == 0 ? 17 : i == 7 ? 11 : 0, TARGETS[i]).getString();
            require(tooltip != null && tooltip.getContent().stream().anyMatch(line -> line.getString().equals(expected)),
                    "Tooltip omitted actual current/target quantity at " + i + ": " + expected);
        }
        unchanged();
    }

    private static void exerciseInput() {
        step = Screen.hasShiftDown() ? 64 : 1;
        require(click(ghost(5), 0), "Selecting a ghost entry was not consumed");
        requireTargetTooltip(TARGETS[5]);
        require(click(widget("minus"), 0), "Minus button input was not consumed");
        require(click(widget("plus"), 0), "Plus button input was not consumed");
        var wheel = ghost(7);
        require(screen.mouseScrolled(screen.getGuiLeft() + wheel.getX(), screen.getGuiTop() + wheel.getY(), 0, 1),
                "Ghost wheel increment was not consumed");
        require(screen.mouseScrolled(screen.getGuiLeft() + wheel.getX(), screen.getGuiTop() + wheel.getY(), 0, -1),
                "Ghost wheel decrement was not consumed");
        requireTargetTooltip(TARGETS[7]);
        unchanged();
        var cursor = new ItemStack(Items.EMERALD, 7);
        cursor.set(DataComponents.CUSTOM_NAME, Component.literal("Not consumed by ghost click"));
        menu.setCarried(cursor);
        require(click(ghost(8), 0), "Ghost configure click was not consumed");
        require(ItemStack.matches(cursor, menu.getCarried()) && menu.getCarried() == cursor,
                "Ghost configure consumed/replaced the real cursor stack");
        require(click(ghost(8), 1), "Ghost clear click was not consumed");
        require(ItemStack.matches(cursor, menu.getCarried()), "Ghost clear consumed cursor contents");
        menu.setCarried(carried.copy());
        require(click(widget("fill"), 0), "Restock fill button was not consumed");
        unchanged();
        // Wheel selects entry 7 again; selection alone must not send a request.
        require(click(ghost(7), 0), "Ghost selection did not consume its input");
    }

    private static void startDrag() {
        drop = PanelSmokeLayout.startAnimatedDrop(screen, panel(), "restock");
        var movingGhost = ghost(0);
        require(panel().onMouseDown(movingGhost, 0) && panel().getTooltip(movingGhost.getX(), movingGhost.getY()) == null,
                "Moving ghost target exposed interactive content or tooltip");
        require(!panel().onMouseWheel(movingGhost, 1), "Moving ghost target accepted a wheel adjustment");
    }

    private static void requireTargetTooltip(int target) {
        var point = widget("target");
        var tooltip = panel().getTooltip(point.getX(), point.getY());
        var expected = Component.translatable("gui.appliedterminalmodules.restock.target", target).getString();
        require(tooltip != null && tooltip.getContent().stream().anyMatch(line -> line.getString().equals(expected)),
                "Selection or live card sync lost selected target: " + expected);
    }
    private static RestockPacket packet(int action, int index, int delta) { return new RestockPacket(menu.containerId, action, index, delta); }
    private static Point ghost(int index) {
        var bounds = panel().getBounds();
        var style = ModulePanelStyle.load("restock");
        int pitchX = style.width("grid") / COLUMNS, pitchY = style.height("grid") / COLUMNS;
        return new Point(bounds.getX() + style.x("grid") + index % COLUMNS * pitchX + pitchX / 2,
                bounds.getY() + style.y("grid") + index / COLUMNS * pitchY + pitchY / 2);
    }
    private static Point widget(String name) {
        return PanelSmokeLayout.widget(panel().getBounds(), ModulePanelStyle.load("restock"), name);
    }
    private static boolean click(Point point, int button) {
        boolean consumed = screen.mouseClicked(screen.getGuiLeft() + point.getX(), screen.getGuiTop() + point.getY(), button);
        screen.mouseReleased(screen.getGuiLeft() + point.getX(), screen.getGuiTop() + point.getY(), button);
        return consumed;
    }
    private static void openScreen() {
        screen = PanelSmokeScreen.open(menu, "Restock verification");
    }

    private static RestockModulePanel panel() {
        return (RestockModulePanel) screen.panel(ModItems.RESTOCK_MODULE.get());
    }

    private static List<ItemStack> snapshot() { return menu.slots.stream().map(slot -> slot.getItem().copy()).toList(); }
    private static void unchanged() {
        require(menu.slots.size() == contents.size(), "Ghost input changed native packet slot count");
        for (int i = 0; i < contents.size(); i++)
            require(ItemStack.matches(contents.get(i), menu.slots.get(i).getItem()), "Ghost UI mutated native slot " + i);
        require(ItemStack.matches(carried, menu.getCarried()), "Ghost UI mutated carried items");
    }
    private static void restore() {
        if (channel != null && channel.pipeline().get(CAPTURE) != null) channel.pipeline().remove(CAPTURE);
        var client = Minecraft.getInstance();
        client.player.containerMenu = previousMenu;
        client.setScreen(previousScreen);
        client.options.guiScale().set(previousScale);
        client.resizeDisplay();
        initialized = false;
    }
    private static void screenshot(String name) {
        var client = Minecraft.getInstance();
        try (var image = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
            Path path = Path.of("../build/reports/client-smoke",
                    System.getProperty("appliedterminalmodules.recipeViewer", "none"), "restock", name + ".png");
            Files.createDirectories(path.getParent());
            image.writeToFile(path);
        } catch (Exception error) { throw new IllegalStateException("Cannot save Restock smoke screenshot", error); }
    }
    private static void next(int value) { phase = value; phaseTicks = 0; }
    private static void require(boolean condition, String message) { if (!condition) throw new IllegalStateException(message); }
}
