package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import appeng.api.implementations.menuobjects.ItemMenuHost;
import appeng.menu.locator.MenuLocators;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.item.Item;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import appeng.api.config.Actionable;
import appeng.api.config.Settings;
import appeng.api.config.SortDir;
import appeng.api.config.SortOrder;
import appeng.api.config.ViewItems;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.ILinkStatus;
import appeng.api.storage.ITerminalHost;
import appeng.api.storage.MEStorage;
import appeng.api.util.IConfigManager;
import appeng.menu.ISubMenu;
import appeng.menu.SlotSemantic;
import appeng.menu.me.common.MEStorageMenu;
import appeng.menu.slot.AppEngSlot;
import me.myogoo.myotus.api.MyotusAPI;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

final class TestTerminals {
    private TestTerminals() {}

    static ServerPlayer player(GameTestHelper helper) {
        var level = helper.getLevel();
        var cookie = CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), "atm-test-player"), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(level.getServer(), connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        var origin = helper.absolutePos(net.minecraft.core.BlockPos.ZERO);
        player.setPos(origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5);
        return player;
    }

    static TerminalFixture open(GameTestHelper helper, ItemLike... cards) {
        var player = player(helper);
        return open(helper, player, new StorageHost(player), cards);
    }

    static TerminalFixture open(GameTestHelper helper, ServerPlayer player, ItemLike... cards) {
        return open(helper, player, new StorageHost(player), cards);
    }

    static TerminalFixture open(GameTestHelper helper, ServerPlayer player, StorageHost host, ItemLike... cards) {
        var menu = new MEStorageMenu(MEStorageMenu.TYPE, 1, player.getInventory(), host);
        player.containerMenu = menu;
        listen(helper, menu);
        if (cards.length > 0) {
            var upgrades = cardSlots(menu);
            helper.assertTrue(upgrades.size() >= cards.length,
                    "Expected at least " + cards.length + " upgrade slots, got " + upgrades.size());
            for (int i = 0; i < cards.length; i++) {
                upgrades.get(i).set(new ItemStack(cards[i]));
            }
        }
        broadcast(helper, menu);
        return new TerminalFixture(helper, player, host, menu);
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

    static void listen(GameTestHelper helper, MEStorageMenu menu) {
        try {
            menu.addSlotListener(new ContainerListener() {
                @Override
                public void slotChanged(AbstractContainerMenu container, int slot, ItemStack stack) {}

                @Override
                public void dataChanged(AbstractContainerMenu container, int id, int value) {}
            });
        } catch (RuntimeException error) {
            // An embedded connection has not negotiated AE2 payloads; slot registration runs before the send.
            helper.assertTrue(error.getMessage() != null && error.getMessage().contains("may not be sent to the client"),
                    "Unexpected embedded-player error: " + error);
        }
    }

    static void broadcast(GameTestHelper helper, MEStorageMenu menu) {
        try {
            menu.broadcastChanges();
        } catch (RuntimeException error) {
            // An embedded connection has not negotiated AE2 payloads; lifecycle runs before the send.
            helper.assertTrue(error.getMessage() != null && error.getMessage().contains("may not be sent to the client"),
                    "Unexpected embedded-player error: " + error);
        }
    }

    static final class TerminalFixture {
        private final GameTestHelper helper;
        private final ServerPlayer player;
        private final StorageHost host;
        private MEStorageMenu menu;

        private TerminalFixture(GameTestHelper helper, ServerPlayer player, StorageHost host, MEStorageMenu menu) {
            this.helper = helper;
            this.player = player;
            this.host = host;
            this.menu = menu;
        }

        GameTestHelper helper() { return helper; }
        ServerPlayer player() { return player; }
        StorageHost host() { return host; }
        TestStorage storage() { return host.storage(); }
        MEStorageMenu menu() { return menu; }

        List<Slot> slots(SlotSemantic semantic) { return menu.getSlots(semantic); }

        Slot slot(SlotSemantic semantic, int index) {
            var list = slots(semantic);
            helper.assertTrue(index >= 0 && index < list.size(),
                    "Missing slot " + index + " for " + semantic + " (size=" + list.size() + ")");
            return list.get(index);
        }

        void tick() {
            broadcast(helper, menu);
        }

        void close() {
            menu.removed(player);
            player.containerMenu = player.inventoryMenu;
        }

        void reopen(ItemLike... cards) {
            close();
            var reopened = open(helper, player, host, cards);
            this.menu = reopened.menu;
        }

        void installCard(ItemLike card) {
            installCard(new ItemStack(card));
        }

        void installCard(ItemStack card) {
            for (Slot s : cardSlots(menu)) {
                if (!s.hasItem()) {
                    s.set(card);
                    broadcast(helper, menu);
                    return;
                }
            }
            helper.fail("No free upgrade slot to install " + card.getItem());
        }

        ItemStack removeCard(ItemLike card) {
            for (Slot s : cardSlots(menu)) {
                if (s.getItem().is(card.asItem())) {
                    ItemStack removed = s.getItem().copy();
                    s.set(ItemStack.EMPTY);
                    broadcast(helper, menu);
                    return removed;
                }
            }
            helper.fail("Card not installed: " + card.asItem());
            return ItemStack.EMPTY;
        }

        void click(Slot slot, ContainerInput input) {
            click(slot, 0, input);
        }

        void click(Slot slot, int button, ContainerInput input) {
            menu.clicked(slot.index, button, input, player);
            broadcast(helper, menu);
        }
    }

    static final class StorageHost extends ItemMenuHost<Item> implements ITerminalHost, IActionHost {
        private final TestStorage storage = new TestStorage();
        private final IConfigManager config = IConfigManager.builder(() -> {})
                .registerSetting(Settings.SORT_BY, SortOrder.NAME)
                .registerSetting(Settings.VIEW_MODE, ViewItems.ALL)
                .registerSetting(Settings.SORT_DIRECTION, SortDir.ASCENDING)
                .build();
        private boolean connected = true;
        private boolean gridPresent = true;
        private final TestGrid grid;

        StorageHost(ServerPlayer player) {
            this(player, 100_000.0);
        }

        StorageHost(ServerPlayer player, double initialPower) {
            super(Items.STICK, player, MenuLocators.forStack(new ItemStack(Items.STICK)));
            this.grid = new TestGrid(player, initialPower);
        }

        TestStorage storage() { return storage; }
        void setConnected(boolean connected) { this.connected = connected; }
        void setGridPresent(boolean gridPresent) { this.gridPresent = gridPresent; }
        void setGridActive(boolean gridActive) { grid.setActive(gridActive); }
        void setStoredPower(double storedPower) { grid.setStoredPower(storedPower); }
        double storedPower() { return grid.storedPower(); }

        @Override public MEStorage getInventory() { return storage; }
        @Override public ILinkStatus getLinkStatus() {
            return connected ? ILinkStatus.ofConnected() : ILinkStatus.ofDisconnected();
        }
        @Override public IConfigManager getConfigManager() { return config; }
        @Override public void returnToMainMenu(Player player, ISubMenu subMenu) {}
        @Override public ItemStack getMainMenuIcon() { return new ItemStack(Items.CRAFTING_TABLE); }
        @Override public @Nullable IGridNode getActionableNode() { return gridPresent ? grid.node() : null; }
    }

    static final class TestStorage implements MEStorage {
        private final KeyCounter counts = new KeyCounter();

        void add(ItemLike item, long amount) { add(new ItemStack(item), amount); }

        void add(ItemStack stack, long amount) {
            var key = AEItemKey.of(stack);
            if (key != null && amount > 0) counts.add(key, amount);
        }

        long amount(ItemLike item) { return amount(new ItemStack(item)); }

        long amount(ItemStack stack) {
            var key = AEItemKey.of(stack);
            return key == null ? 0 : counts.get(key);
        }

        @Override
        public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
            if (amount <= 0) return 0;
            if (mode == Actionable.MODULATE) counts.add(what, amount);
            return amount;
        }

        @Override
        public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
            long have = counts.get(what);
            long taken = Math.min(have, Math.max(0, amount));
            if (taken > 0 && mode == Actionable.MODULATE) counts.remove(what, taken);
            return taken;
        }

        @Override
        public void getAvailableStacks(KeyCounter out) {
            out.addAll(counts);
        }

        @Override
        public Component getDescription() {
            return Component.literal("Test Storage");
        }
    }
}
