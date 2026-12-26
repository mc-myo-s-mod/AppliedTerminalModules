package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.implementations.menuobjects.IPortableTerminal;
import appeng.api.implementations.menuobjects.ItemMenuHost;
import appeng.api.networking.IGridNode;
import appeng.api.storage.ITerminalHost;
import appeng.api.storage.MEStorage;
import appeng.api.util.IConfigManager;
import appeng.menu.ISubMenu;
import appeng.menu.me.common.MEStorageMenu;
import appeng.menu.slot.AppEngSlot;
import appeng.util.ConfigManager;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import me.myogoo.myotus.api.MyotusAPI;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Real server players and terminal menus without requiring an ME network or client connection. */
public final class TestTerminals {
    private TestTerminals() {}

    public record Fixture(ServerPlayer player, MEStorageMenu menu, List<Slot> upgrades) {}

    public static Fixture create(GameTestHelper helper) {
        var player = player(helper);
        var menu = menu(helper, player);
        return new Fixture(player, menu, cardSlots(menu));
    }

    public static void install(Fixture fixture, Item card) { install(fixture.menu(), card); }

    public static void remove(Fixture fixture) { cardSlot(fixture.menu()).set(ItemStack.EMPTY); }

    public static void broadcast(GameTestHelper helper, Fixture fixture) { broadcast(helper, fixture.menu()); }

    public static ServerPlayer player(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "atm-test-player"));
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(level.getServer(), connection, player);
        return player;
    }

    public static MEStorageMenu menu(GameTestHelper helper, ServerPlayer player) {
        return menu(helper, player, new TestHost(player));
    }

    public static MEStorageMenu menu(GameTestHelper helper, ServerPlayer player, ITerminalHost host) {
        var menu = new MEStorageMenu(MEStorageMenu.TYPE, 70, player.getInventory(), host);
        player.containerMenu = menu;
        embeddedPacket(helper, () -> menu.addSlotListener(new ContainerListener() {
            @Override
            public void slotChanged(AbstractContainerMenu container, int slot, ItemStack stack) {}

            @Override
            public void dataChanged(AbstractContainerMenu container, int id, int value) {}
        }));
        return menu;
    }

    public static List<Slot> cardSlots(MEStorageMenu menu) {
        var cards = MyotusAPI.terminalCards();
        var installed = cards.installedCardItems(menu);
        var available = cards.availableCards(menu);
        var ordinaryItem = new ItemStack(Items.STONE);
        // Identify the native card slot group by its item rules, then keep AE2's slot order.
        var groups = menu.slots.stream()
                .filter(slot -> slot instanceof AppEngSlot && slot.isActive() && !slot.mayPlace(ordinaryItem))
                .filter(slot -> installed.contains(slot.getItem().getItem())
                        || available.stream().anyMatch(slot::mayPlace))
                .map(menu::getSlotSemantic)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (groups.size() != 1) {
            throw new IllegalStateException("Expected one terminal card slot group, found " + groups.size());
        }
        return List.copyOf(menu.getSlots(groups.iterator().next()));
    }

    public static Slot cardSlot(MEStorageMenu menu) {
        return cardSlots(menu).iterator().next();
    }

    public static void install(MEStorageMenu menu, Item card) {
        cardSlot(menu).set(new ItemStack(card));
    }

    public static void broadcast(GameTestHelper helper, MEStorageMenu menu) {
        embeddedPacket(helper, menu::broadcastChanges);
    }

    private static void embeddedPacket(GameTestHelper helper, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            // An embedded connection has not negotiated AE2 payloads; lifecycle runs before the send.
            helper.assertTrue(error.getMessage() != null && error.getMessage().contains("may not be sent to the client"),
                    "Unexpected embedded-player error: " + error);
        }
    }

    static IGridNode activeNode(ServerPlayer player) {
        return new TestGrid(player, 0).node();
    }

    static class TestHost extends ItemMenuHost implements IPortableTerminal {
        private final IConfigManager config = new ConfigManager(() -> {});
        private final MEStorage storage = () -> Component.literal("ATM GameTest empty storage");

        TestHost(Player player) {
            super(player, null, new ItemStack(Items.STICK));
        }

        @Override
        public MEStorage getInventory() { return storage; }

        @Override
        public IConfigManager getConfigManager() { return config; }

        @Override
        public void returnToMainMenu(Player player, ISubMenu subMenu) {}

        @Override
        public ItemStack getMainMenuIcon() { return ItemStack.EMPTY; }

        @Override
        public double extractAEPower(double amount, Actionable mode, PowerMultiplier multiplier) { return 0; }
    }
}
