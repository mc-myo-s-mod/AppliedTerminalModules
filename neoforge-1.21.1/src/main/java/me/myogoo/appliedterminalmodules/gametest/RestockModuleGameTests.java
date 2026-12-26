package me.myogoo.appliedterminalmodules.gametest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.Map;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.implementations.blockentities.IViewCellStorage;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.energy.IEnergySource;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.ILinkStatus;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEItems;
import appeng.menu.me.common.MEStorageMenu;
import appeng.util.inv.AppEngInternalInventory;
import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.RestockModule;
import me.myogoo.myotus.api.MyotusAPI;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AppliedTerminalModules.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RestockModuleGameTests {
    private RestockModuleGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void cardEditsAreIsolated(GameTestHelper helper) {
        var module = ModItems.RESTOCK_MODULE.get();
        var fixture = network(helper);
        var menu = fixture.menu();
        var cards = MyotusAPI.terminalCards();
        cards.installedCard(menu, module).orElseThrow().setCount(0);
        helper.assertTrue(cards.canEditInstalledCard(menu, module)
                        && !cards.updateInstalledCard(menu, module, draft -> draft.setCount(0)),
                "Reading or editing the card count must not remove the installed card");

        var retained = new AtomicReference<ItemStack>();
        helper.assertTrue(cards.updateInstalledCard(menu, module, draft -> {
            retained.set(draft);
            draft.set(DataComponents.CUSTOM_NAME, Component.literal("first"));
        }), "A live card should accept a metadata edit");
        retained.get().setCount(0);
        helper.assertTrue(RestockModule.cardSnapshot(menu).getHoverName().getString().equals("first"),
                "The editor cannot keep a mutable reference to the installed stack");

        boolean stale = cards.updateInstalledCard(menu, module, draft -> {
            draft.set(DataComponents.CUSTOM_NAME, Component.literal("stale"));
            cards.updateInstalledCard(menu, module, newer -> newer.set(DataComponents.CUSTOM_NAME, Component.literal("newer")));
        });
        helper.assertTrue(!stale && RestockModule.cardSnapshot(menu).getHoverName().getString().equals("newer"),
                "A stale edit must not overwrite a newer replacement");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void configurationCopiesCursorAndPersistsThroughActualSlotSetter(GameTestHelper helper) {
        var fixture = network(helper);
        var card = TestTerminals.cardSlot(fixture.menu());
        var foreign = new CompoundTag();
        foreign.putString("other_mod", "keep this");
        card.getItem().set(DataComponents.CUSTOM_DATA, CustomData.of(foreign));
        card.set(card.getItem().copy());
        var originalCard = card.getItem();
        var cursor = named(Items.SNOWBALL, 12, "Exact template");
        var nested = new CompoundTag();
        nested.putString("payload", "retain template custom data");
        cursor.set(DataComponents.CUSTOM_DATA, CustomData.of(nested));
        fixture.menu().setCarried(cursor);
        var beforeCursor = cursor.copy();
        var beforeSave = fixture.player().getPersistentData().copy();
        host(fixture).connected = false;
        request(fixture, RestockModule.CONFIGURE, 8, 0);
        var entry = RestockModule.entries(fixture.menu()).get(8);
        helper.assertTrue(ItemStack.matches(cursor, beforeCursor) && fixture.menu().getCarried() == cursor
                        && ItemStack.matches(entry.template(), beforeCursor.copyWithCount(1)) && entry.target() == 12,
                "Disconnected configuration must copy exact components without consuming or replacing the cursor");
        helper.assertTrue(card.getItem() != originalCard
                        && !beforeSave.equals(fixture.player().getPersistentData())
                        && "keep this".equals(card.getItem().get(DataComponents.CUSTOM_DATA).copyTag().getString("other_mod")),
                "Configuration must replace the persisted slot stack and preserve unrelated card custom data");
        var savedCard = card.getItem().copy();
        var reopened = TestTerminals.menu(helper, fixture.player(), host(fixture));
        helper.assertTrue(ItemStack.matches(savedCard, RestockModule.cardSnapshot(reopened))
                        && ItemStack.matches(RestockModule.entries(reopened).get(8).template(), beforeCursor.copyWithCount(1)),
                "Reopening the same host must load the saved card, not an unsaved in-memory copy");
        var restoredPlayer = TestTerminals.player(helper);
        restoredPlayer.getPersistentData().merge(fixture.player().getPersistentData().copy());
        var restored = TestTerminals.menu(helper, restoredPlayer, new StorageHost(restoredPlayer));
        // The copied player data uses the original terminal stack's stable storage UUID.
        var copiedHost = new StorageHost(restoredPlayer);
        copiedHost.getItemStack().set(DataComponents.CUSTOM_DATA,
                host(fixture).getItemStack().get(DataComponents.CUSTOM_DATA));
        restored = TestTerminals.menu(helper, restoredPlayer, copiedHost);
        helper.assertTrue(ItemStack.matches(savedCard, RestockModule.cardSnapshot(restored)),
                "A copied player save and terminal stack must retain configuration and exact components");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void adjustmentsClampAndRejectInvalidOrRecursiveTemplates(GameTestHelper helper) {
        var fixture = network(helper);
        configure(fixture, 0, new ItemStack(Items.STONE));
        for (int delta : new int[] {-1, -64}) {
            request(fixture, RestockModule.ADJUST, 0, delta);
            helper.assertTrue(target(fixture, 0) == 1, "Lower target bound must be one");
        }
        request(fixture, RestockModule.ADJUST, 0, 1);
        request(fixture, RestockModule.ADJUST, 0, 64);
        request(fixture, RestockModule.ADJUST, 0, -1);
        request(fixture, RestockModule.ADJUST, 0, -64);
        helper.assertTrue(target(fixture, 0) == 1, "Both permitted step sizes must work in both directions");
        for (int i = 0; i < 40; i++) request(fixture, RestockModule.ADJUST, 0, 64);
        request(fixture, RestockModule.ADJUST, 0, 1);
        helper.assertTrue(target(fixture, 0) == RestockModule.MAX_TARGET, "Upper bound must be 2304");
        request(fixture, RestockModule.ADJUST, 0, -64);
        helper.assertTrue(target(fixture, 0) == RestockModule.MAX_TARGET - 64, "Upper bound must remain adjustable");
        var before = snapshot(fixture);
        for (int delta : new int[] {0, 2, -2, 63, 65, Integer.MIN_VALUE, Integer.MAX_VALUE}) {
            request(fixture, RestockModule.ADJUST, 0, delta);
            unchanged(helper, fixture, before, "Invalid adjustment " + delta);
        }
        request(fixture, RestockModule.ADJUST, 1, 64);
        unchanged(helper, fixture, before, "Empty target adjustment");
        fixture.menu().setCarried(RestockModule.cardSnapshot(fixture.menu()));
        before = snapshot(fixture);
        request(fixture, RestockModule.CONFIGURE, 1, 0);
        unchanged(helper, fixture, before, "Restock cards cannot recursively embed their configuration");
        fixture.menu().setCarried(ItemStack.EMPTY);
        request(fixture, RestockModule.CONFIGURE, 1, 0);
        helper.assertTrue(RestockModule.entries(fixture.menu()).get(1).template().isEmpty(), "Empty cursor cannot configure a target");
        request(fixture, RestockModule.CLEAR, 0, 0);
        helper.assertTrue(target(fixture, 0) == 0 && RestockModule.entries(fixture.menu()).get(0).template().isEmpty(),
                "Clear must remove both template and quantity");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void invalidPlayerMenuCardAndPayloadRequestsAreInert(GameTestHelper helper) {
        for (String reason : List.of("missing card", "wrong card", "removed card", "stale id", "closed menu",
                "invalid menu", "dead", "spectator", "disconnected player", "payload")) {
            var fixture = network(helper);
            configure(fixture, 0, new ItemStack(Items.STONE, 64));
            fixture.menu().setCarried(new ItemStack(Items.DIAMOND, 7));
            host(fixture).contents.put(AEItemKey.of(Items.STONE), 100L);
            int id = fixture.menu().containerId;
            switch (reason) {
                case "missing card", "removed card" -> TestTerminals.remove(fixture);
                case "wrong card" -> TestTerminals.install(fixture, ModItems.CRAFTING_MODULE.get());
                case "stale id" -> id++;
                case "closed menu" -> fixture.player().containerMenu = fixture.player().inventoryMenu;
                case "invalid menu" -> fixture.menu().setValidMenu(false);
                case "dead" -> fixture.player().setHealth(0);
                case "spectator" -> fixture.player().setGameMode(GameType.SPECTATOR);
                case "disconnected player" -> fixture.player().disconnect();
                case "payload" -> {}
                default -> throw new AssertionError(reason);
            }
            var before = snapshot(fixture);
            var persisted = fixture.player().getPersistentData().copy();
            var network = Map.copyOf(host(fixture).contents);
            if (reason.equals("payload")) {
                for (int index : new int[] {-1, RestockModule.SIZE, Integer.MAX_VALUE}) {
                    for (int action : new int[] {RestockModule.CONFIGURE, RestockModule.CLEAR, RestockModule.ADJUST})
                        RestockModule.handle(fixture.player(), id, action, index, 0);
                }
                RestockModule.handle(fixture.player(), id, 99, 0, 0);
                RestockModule.handle(fixture.player(), id, RestockModule.CONFIGURE, 0, 1);
                RestockModule.handle(fixture.player(), id, RestockModule.CLEAR, 0, 1);
                RestockModule.handle(fixture.player(), id, RestockModule.FILL, 1, 0);
                RestockModule.handle(fixture.player(), id, RestockModule.FILL, 0, 1);
            } else {
                for (int action : new int[] {RestockModule.CONFIGURE, RestockModule.CLEAR, RestockModule.ADJUST, RestockModule.FILL})
                    RestockModule.handle(fixture.player(), id, action, 0, action == RestockModule.ADJUST ? 64 : 0);
            }
            unchanged(helper, fixture, before, reason);
            helper.assertTrue(persisted.equals(fixture.player().getPersistentData())
                            && network.equals(host(fixture).contents) && host(fixture).extracted == 0,
                    reason + " must not alter saved configuration or ME storage");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void manualFillUsesDeficitsDuplicateMaximumAndPlayerActionSource(GameTestHelper helper) {
        var fixture = network(helper);
        var host = host(fixture);
        configure(fixture, 0, new ItemStack(Items.STONE, 64));
        request(fixture, RestockModule.ADJUST, 0, 64);
        configure(fixture, 1, new ItemStack(Items.STONE, 64));
        fixture.player().getInventory().setItem(0, new ItemStack(Items.STONE, 20));
        host.contents.put(AEItemKey.of(Items.STONE), 500L);
        TestTerminals.broadcast(helper, fixture);
        helper.assertTrue(count(fixture, new ItemStack(Items.STONE)) == 20 && host.extracted == 0,
                "Configuration and ordinary menu ticks must never automatically restock");
        double power = host.power;
        request(fixture, RestockModule.FILL, 0, 0);
        helper.assertTrue(count(fixture, new ItemStack(Items.STONE)) == 128 && host.extracted == 108
                        && host.contents.get(AEItemKey.of(Items.STONE)) == 392 && host.wrongSourceCalls == 0
                        && Math.abs(power - host.power - PowerMultiplier.CONFIG.multiply(108)) < 0.000001,
                "Duplicate targets use their maximum, spend power for the deficit and extract with the player's source");
        var before = snapshot(fixture);
        power = host.power;
        request(fixture, RestockModule.FILL, 0, 0);
        unchanged(helper, fixture, before, "Repeated filled request");
        helper.assertTrue(host.extracted == 108 && power == host.power, "Repeat must not consume more ME items or power");
        fixture.player().getInventory().setItem(8, new ItemStack(Items.STONE, 64));
        before = snapshot(fixture);
        request(fixture, RestockModule.FILL, 0, 0);
        unchanged(helper, fixture, before, "Excess inventory is retained");
        helper.assertTrue(host.extracted == 108, "Restock must not deposit or discard excess items");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void powerLinkPermissionVisibilityAndViewCellsDenyFillOnly(GameTestHelper helper) {
        for (String reason : List.of("power", "link", "permission", "visibility", "view cell")) {
            var fixture = network(helper);
            var host = host(fixture);
            host.power = reason.equals("power") ? 0 : 4096;
            host.connected = !reason.equals("link");
            host.allowed = !reason.equals("permission");
            host.hidden = reason.equals("visibility");
            if (reason.equals("view cell")) {
                var cell = AEItems.VIEW_CELL.stack();
                AEItems.VIEW_CELL.get().getConfigInventory(cell).setStack(0,
                        new GenericStack(AEItemKey.of(Items.DIAMOND), 1));
                host.viewCells.setItemDirect(0, cell);
            }
            configure(fixture, 0, new ItemStack(Items.STONE, 32));
            request(fixture, RestockModule.ADJUST, 0, 1);
            helper.assertTrue(target(fixture, 0) == 33, reason + " must not prevent editing configuration");
            host.contents.put(AEItemKey.of(Items.STONE), 100L);
            var before = snapshot(fixture);
            double power = host.power;
            request(fixture, RestockModule.FILL, 0, 0);
            unchanged(helper, fixture, before, reason + " denied fill");
            helper.assertTrue(host.extracted == 0 && host.contents.get(AEItemKey.of(Items.STONE)) == 100
                            && host.power == power && host.wrongSourceCalls == 0,
                    reason + " must conserve storage and power");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void lockedInventoryCountsTowardsTargetButCannotReceiveItems(GameTestHelper helper) {
        var fixture = network(helper);
        configure(fixture, 0, new ItemStack(Items.STONE, 64));
        fixture.player().getInventory().setItem(0, new ItemStack(Items.STONE, 59));
        fixture.player().getInventory().setItem(9, new ItemStack(Items.STONE, 5));
        fixture.menu().lockPlayerInventorySlot(0);
        host(fixture).contents.put(AEItemKey.of(Items.STONE), 100L);
        request(fixture, RestockModule.FILL, 0, 0);
        helper.assertTrue(host(fixture).extracted == 0, "Locked stacks must count towards the existing quantity");
        request(fixture, RestockModule.ADJUST, 0, 64);
        request(fixture, RestockModule.FILL, 0, 0);
        helper.assertTrue(fixture.player().getInventory().getItem(0).getCount() == 59
                        && fixture.player().getInventory().getItem(9).getCount() == 64
                        && count(fixture, new ItemStack(Items.STONE)) == 128 && host(fixture).extracted == 64,
                "Fill must merge into unlocked stacks first, never changing the locked partial stack");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void fullAndLimitedSurvivalOrCreativeInventoriesNeverLoseItems(GameTestHelper helper) {
        for (GameType mode : List.of(GameType.SURVIVAL, GameType.CREATIVE)) {
            for (int room : new int[] {0, 1, 65}) {
                var fixture = network(helper);
                fixture.player().setGameMode(mode);
                configure(fixture, 0, new ItemStack(Items.STONE, 64));
                request(fixture, RestockModule.ADJUST, 0, 64);
                var inventory = fixture.player().getInventory();
                for (int i = 0; i < inventory.getContainerSize(); i++) inventory.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
                if (room != 0) inventory.setItem(0, new ItemStack(Items.STONE, 63));
                if (room == 65) inventory.setItem(1, ItemStack.EMPTY);
                var before = inventory.items.stream().map(ItemStack::copy).toList();
                host(fixture).contents.put(AEItemKey.of(Items.STONE), 500L);
                request(fixture, RestockModule.FILL, 0, 0);
                helper.assertTrue(host(fixture).extracted == room
                                && count(fixture, new ItemStack(Items.STONE)) == (room == 0 ? 0 : 63 + room)
                                && host(fixture).contents.get(AEItemKey.of(Items.STONE)) + host(fixture).extracted == 500,
                        mode + " must extract only the real destination capacity: " + room);
                for (int i = room == 65 ? 2 : room == 1 ? 1 : 0; i < 36; i++)
                    helper.assertTrue(ItemStack.matches(before.get(i), inventory.getItem(i)), "Fill overwrote a full unrelated slot " + i);
                var filled = snapshot(fixture);
                request(fixture, RestockModule.FILL, 0, 0);
                unchanged(helper, fixture, filled, mode + " full-inventory retry");
                helper.assertTrue(host(fixture).extracted == room, "Retry cannot consume blocked overflow");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void exactComponentsStockShortageAndNativeStackLimitsArePreserved(GameTestHelper helper) {
        var fixture = network(helper);
        var wanted = named(Items.STONE, 20, "Wanted");
        var different = named(Items.STONE, 63, "Different");
        configure(fixture, 0, wanted);
        configure(fixture, 1, new ItemStack(Items.SNOWBALL, 64));
        fixture.player().getInventory().setItem(0, wanted.copyWithCount(5));
        fixture.player().getInventory().setItem(1, different);
        fixture.player().getInventory().setItem(2, new ItemStack(Items.STONE, 64));
        var host = host(fixture);
        host.contents.put(AEItemKey.of(wanted), 8L);
        host.contents.put(AEItemKey.of(different), 30L);
        host.contents.put(AEItemKey.of(Items.STONE), 40L);
        host.contents.put(AEItemKey.of(Items.SNOWBALL), 50L);
        request(fixture, RestockModule.FILL, 0, 0);
        helper.assertTrue(count(fixture, wanted) == 13 && count(fixture, new ItemStack(Items.SNOWBALL)) == 50
                        && ItemStack.matches(different, fixture.player().getInventory().getItem(1))
                        && fixture.player().getInventory().getItem(2).getCount() == 64
                        && host.contents.get(AEItemKey.of(different)) == 30 && host.contents.get(AEItemKey.of(Items.STONE)) == 40,
                "Stock shortages must partially fill only exact components without merging or extracting other variants");
        for (var stack : fixture.player().getInventory().items)
            helper.assertTrue(stack.isEmpty() || stack.getCount() <= stack.getMaxStackSize(), "Fill exceeded a native stack limit");
        var before = snapshot(fixture);
        request(fixture, RestockModule.FILL, 0, 0);
        unchanged(helper, fixture, before, "Depleted stock repeat");
        helper.assertTrue(host.extracted == 58, "Only existing ME stock may reach the inventory");
        helper.succeed();
    }

    private static TestTerminals.Fixture network(GameTestHelper helper) {
        var player = TestTerminals.player(helper);
        var host = new StorageHost(player);
        var menu = new MEStorageMenu(MEStorageMenu.TYPE, 70, player.getInventory(), host) {
            @Override public boolean isKeyVisible(AEKey key) { return !host.hidden && super.isKeyVisible(key); }
        };
        player.containerMenu = menu;
        host.source = menu.getActionSource();
        TestTerminals.install(menu, ModItems.RESTOCK_MODULE.get());
        return new TestTerminals.Fixture(player, menu, TestTerminals.cardSlots(menu));
    }

    private static StorageHost host(TestTerminals.Fixture fixture) { return (StorageHost) fixture.menu().getHost(); }
    private static int target(TestTerminals.Fixture fixture, int index) { return RestockModule.entries(fixture.menu()).get(index).target(); }
    private static int count(TestTerminals.Fixture fixture, ItemStack stack) { return RestockModule.count(fixture.menu(), stack); }
    private static void request(TestTerminals.Fixture fixture, int action, int index, int delta) {
        RestockModule.handle(fixture.player(), fixture.menu().containerId, action, index, delta);
    }
    private static void configure(TestTerminals.Fixture fixture, int index, ItemStack stack) {
        fixture.menu().setCarried(stack.copy());
        request(fixture, RestockModule.CONFIGURE, index, 0);
        fixture.menu().setCarried(ItemStack.EMPTY);
    }
    private static ItemStack named(net.minecraft.world.item.Item item, int count, String name) {
        var stack = new ItemStack(item, count);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }
    private static List<ItemStack> snapshot(TestTerminals.Fixture fixture) {
        var result = new ArrayList<ItemStack>();
        for (int i = 0; i < fixture.player().getInventory().getContainerSize(); i++)
            result.add(fixture.player().getInventory().getItem(i).copy());
        fixture.menu().slots.forEach(slot -> result.add(slot.getItem().copy()));
        result.add(fixture.menu().getCarried().copy());
        return result;
    }
    private static void unchanged(GameTestHelper helper, TestTerminals.Fixture fixture, List<ItemStack> before, String reason) {
        var after = snapshot(fixture);
        helper.assertTrue(before.size() == after.size(), reason + " changed slot count");
        for (int i = 0; i < before.size(); i++)
            helper.assertTrue(ItemStack.matches(before.get(i), after.get(i)), reason + " changed slot/cursor " + i);
    }

    /** Extraction-only analogue of the existing private workstation fixture. */
    private static final class StorageHost extends TestTerminals.TestHost implements MEStorage, IEnergySource, IViewCellStorage {
        private final Map<AEKey, Long> contents = new LinkedHashMap<>();
        private final AppEngInternalInventory viewCells = new AppEngInternalInventory(5);
        private IActionSource source;
        private double power = 4096;
        private boolean connected = true, allowed = true, hidden;
        private long extracted;
        private int wrongSourceCalls;

        private StorageHost(ServerPlayer player) { super(player); }
        @Override public MEStorage getInventory() { return this; }
        @Override public ILinkStatus getLinkStatus() { return connected ? ILinkStatus.ofConnected() : ILinkStatus.ofDisconnected(); }
        @Override public InternalInventory getViewCellStorage() { return viewCells; }
        @Override public Component getDescription() { return Component.literal("Restock verification storage"); }
        @Override public void getAvailableStacks(KeyCounter out) { contents.forEach(out::add); }
        @Override public long extract(AEKey key, long amount, Actionable mode, IActionSource actionSource) {
            MEStorage.checkPreconditions(key, amount, mode, actionSource);
            if (actionSource != source || actionSource.player().orElse(null) != getPlayer()) {
                wrongSourceCalls++;
                return 0;
            }
            if (!allowed) return 0;
            long count = Math.min(amount, contents.getOrDefault(key, 0L));
            if (mode == Actionable.MODULATE && count > 0) {
                contents.compute(key, (ignored, stored) -> stored == count ? null : stored - count);
                extracted += count;
            }
            return count;
        }
        @Override public double extractAEPower(double amount, Actionable mode, PowerMultiplier multiplier) {
            double count = Math.min(power, multiplier.multiply(amount));
            if (mode == Actionable.MODULATE) power -= count;
            return multiplier.divide(count);
        }
    }
}
