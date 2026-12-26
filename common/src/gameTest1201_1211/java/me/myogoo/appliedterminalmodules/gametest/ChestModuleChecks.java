package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.integration.ChestKind;
import me.myogoo.appliedterminalmodules.integration.ChestLink;
import me.myogoo.appliedterminalmodules.menu.ChestModuleProvider;
import me.myogoo.myotus.api.MyotusAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Native menu and storage checks shared by the Forge and NeoForge annotation-based GameTests. */
final class ChestModuleChecks {
    private ChestModuleChecks() {}

    static void checkVanilla(GameTestHelper helper) {
        var owner = TestTerminals.create(helper);
        var other = TestTerminals.create(helper);
        var kind = ChestKind.VANILLA;
        var ownerInventory = owner.player().getEnderChestInventory();
        var otherInventory = other.player().getEnderChestInventory();
        var ownerStack = new ItemStack(Items.IRON_INGOT, 6);
        var otherStack = new ItemStack(Items.GOLD_INGOT, 3);
        try {
            var slots = slots(owner.menu(), kind);
            helper.assertTrue(slots.size() == 27 && slots.stream().noneMatch(Slot::isActive),
                    "Vanilla ender slots must start disabled until the card is installed");
            TestTerminals.install(owner, kind.card());
            TestTerminals.install(other, kind.card());
            TestTerminals.broadcast(helper, owner);
            TestTerminals.broadcast(helper, other);
            helper.assertTrue(slots.stream().allMatch(Slot::isActive), "The card must expose all 27 vanilla slots");

            ownerInventory.setItem(0, ownerStack.copy());
            otherInventory.setItem(0, otherStack.copy());
            moveBetweenSlots(helper, owner.menu(), slots, ownerInventory, ownerStack);

            var otherSlots = slots(other.menu(), kind);
            helper.assertTrue(ItemStack.matches(otherSlots.get(0).getItem(), otherStack)
                            && otherSlots.get(1).getItem().isEmpty(),
                    "The second viewer must see only their own vanilla ender storage");
            click(other.menu(), otherSlots.get(0));
            helper.assertTrue(ItemStack.matches(other.menu().getCarried(), otherStack)
                            && otherInventory.getItem(0).isEmpty()
                            && ItemStack.matches(ownerInventory.getItem(1), ownerStack),
                    "The second viewer's pickup must affect only their own ender inventory");
            click(other.menu(), otherSlots.get(0));

            click(owner.menu(), owner.upgrades().get(0));
            helper.assertTrue(owner.menu().getCarried().is(kind.card()), "Clicking the upgrade slot must remove the card");
            owner.menu().setCarried(ItemStack.EMPTY);
            helper.assertTrue(slots.stream().noneMatch(Slot::isActive) && slots.get(1).getItem().isEmpty(),
                    "Removing the card must immediately hide and disable its slots before broadcast");
            assertBlockedClicks(helper, owner.menu(), slots.get(1), slots.get(0));
            TestTerminals.broadcast(helper, owner);
            helper.assertTrue(owner.player().containerMenu == owner.menu()
                            && owner.menu().slots.get(slots.get(1).index) == slots.get(1)
                            && slots.stream().noneMatch(Slot::isActive)
                            && ownerInventory.getItem(0).isEmpty()
                            && ItemStack.matches(ownerInventory.getItem(1), ownerStack),
                    "Card removal must preserve the slot indices and native ender contents");
        } finally {
            owner.menu().removed(owner.player());
            other.menu().removed(other.player());
        }
        helper.succeed();
    }

    static void checkUnavailable(GameTestHelper helper, ChestKind kind) {
        var terminal = TestTerminals.create(helper);
        try {
            helper.assertTrue(!kind.card().isAvailable() && slots(terminal.menu(), kind).isEmpty(),
                    "Unavailable integration must not register usable cards or slots: " + kind.id);
        } finally {
            terminal.menu().removed(terminal.player());
        }
    }

    private static List<Slot> slots(MEStorageMenu menu, ChestKind kind) {
        return MyotusAPI.terminalModules().slots(menu, kind.card());
    }

    private static void click(MEStorageMenu menu, Slot slot) {
        menu.clicked(slot.index, 0, ClickType.PICKUP, menu.getPlayer());
    }

    private static void moveBetweenSlots(GameTestHelper helper, MEStorageMenu menu, List<Slot> slots,
            Container inventory, ItemStack expected) {
        helper.assertTrue(ItemStack.matches(slots.get(0).getItem(), expected),
                "The menu must read a stack written to the native inventory");
        helper.assertTrue(!menu.canTakeItemForPickAll(expected, slots.get(0)),
                "Double-clicking another inventory must not collect matching chest items");
        click(menu, slots.get(0));
        helper.assertTrue(ItemStack.matches(menu.getCarried(), expected) && inventory.getItem(0).isEmpty(),
                "Clicking the source must withdraw the exact stack from native storage");
        click(menu, slots.get(1));
        helper.assertTrue(menu.getCarried().isEmpty() && ItemStack.matches(inventory.getItem(1), expected),
                "Clicking the destination must deposit the exact stack into native storage");
    }

    private static void assertBlockedClicks(GameTestHelper helper, MEStorageMenu menu, Slot source, Slot target) {
        click(menu, source);
        helper.assertTrue(menu.getCarried().isEmpty(), "A disabled chest slot must reject pickup");
        var probe = new ItemStack(Items.EMERALD, 2);
        menu.setCarried(probe.copy());
        click(menu, target);
        helper.assertTrue(ItemStack.matches(menu.getCarried(), probe), "A disabled chest slot must reject placement");
        menu.setCarried(ItemStack.EMPTY);
    }

    static BlockEntity placeChest(GameTestHelper helper, String mod, String name) {
        var id = Objects.requireNonNull(ResourceLocation.tryParse(mod + ":" + name));
        var block = BuiltInRegistries.BLOCK.getOptional(id).orElseThrow();
        helper.setBlock(BlockPos.ZERO, block.defaultBlockState());
        var tile = helper.getLevel().getBlockEntity(helper.absolutePos(BlockPos.ZERO));
        helper.assertTrue(tile != null, "Expected a native block entity for " + id);
        return tile;
    }

    private static ItemStack bind(GameTestHelper helper, ServerPlayer player, ChestKind kind, BlockPos pos,
            ChestLink expected) {
        var card = new ItemStack(kind.card());
        var hand = InteractionHand.OFF_HAND;
        var previousStack = player.getItemInHand(hand);
        boolean previousShift = player.isShiftKeyDown();
        player.moveTo(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 1.5);
        player.setItemInHand(hand, card);
        player.setShiftKeyDown(true);
        try {
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            var result = kind.card().useOn(new UseOnContext(player, hand, hit));
            helper.assertTrue(result == (expected == null ? InteractionResult.FAIL : InteractionResult.SUCCESS),
                    "Unexpected binding result for " + kind.id + " and link " + expected + ": " + result);
            helper.assertTrue(Objects.equals(kind.card().link(card), expected),
                    "The card must store the native frequency and owner for " + kind.id);
            return card;
        } finally {
            player.setShiftKeyDown(previousShift);
            player.setItemInHand(hand, previousStack);
        }
    }

    static ItemStack checkPublicChest(GameTestHelper helper, ServerPlayer binder, ServerPlayer visitor,
            ChestKind kind, BlockPos pos, String frequency, Container nativeInventory) {
        var card = bind(helper, binder, kind, pos, new ChestLink(ChestLink.PUBLIC, frequency));
        checkNativeMenuClicks(helper, visitor, kind, card, nativeInventory);
        return card;
    }

    private static void checkNativeMenuClicks(GameTestHelper helper, ServerPlayer player, ChestKind kind,
            ItemStack card, Container inventory) {
        var menu = TestTerminals.menu(helper, player);
        var originalSource = inventory.getItem(0).copy();
        var originalTarget = inventory.getItem(1).copy();
        var marker = new ItemStack(Items.COPPER_INGOT, 5);
        try {
            TestTerminals.cardSlot(menu).set(card.copy());
            TestTerminals.broadcast(helper, menu);
            var slots = slots(menu, kind);
            helper.assertTrue(slots.stream().filter(Slot::isActive).count() == inventory.getContainerSize(),
                    "The linked menu must expose the native slot count for " + kind.id);
            // Change the native storage after the menu has attached to it.
            inventory.setItem(0, marker.copy());
            inventory.setItem(1, ItemStack.EMPTY);
            moveBetweenSlots(helper, menu, slots, inventory, marker);
            TestTerminals.cardSlot(menu).set(ItemStack.EMPTY);
            TestTerminals.broadcast(helper, menu);
            helper.assertTrue(ChestModuleProvider.status(menu, kind) == 0 && !slots.get(1).isActive(),
                    "Removing a linked card must clear the visible chest without closing the menu");
            TestTerminals.cardSlot(menu).set(card.copy());
            TestTerminals.broadcast(helper, menu);
            helper.assertTrue(player.containerMenu == menu && ItemStack.matches(slots.get(1).getItem(), marker),
                    "Reinstalling the same link must restore the original slots");
        } finally {
            menu.removed(player);
            inventory.setItem(0, originalSource);
            inventory.setItem(1, originalTarget);
        }
    }

    static void checkTeamChest(GameTestHelper helper, ServerPlayer member, ServerPlayer commandPlayer,
            BlockPos pos, String frequency,
            Function<String, Container> configureTeamChest) {
        var kind = ChestKind.ENDER_CHESTS;
        var outsider = TestTerminals.player(helper);
        var commands = helper.getLevel().getServer().getCommands();
        var source = commandPlayer.createCommandSourceStack().withSuppressedOutput();
        String team = "atm_" + member.getUUID().toString().substring(0, 8);
        commands.performPrefixedCommand(source, "spc_teams create " + team);
        boolean disbanded = false;
        try {
            var inventory = configureTeamChest.apply("#" + team);
            var card = bind(helper, member, kind, pos, new ChestLink("#" + team, frequency));
            bind(helper, outsider, kind, pos, null);
            checkNativeMenuClicks(helper, member, kind, card, inventory);

            var menu = TestTerminals.menu(helper, member);
            var original = inventory.getItem(0).copy();
            var target = inventory.getItem(1).copy();
            var marker = new ItemStack(Items.EMERALD, 4);
            try {
                inventory.setItem(0, marker.copy());
                inventory.setItem(1, ItemStack.EMPTY);
                TestTerminals.cardSlot(menu).set(card.copy());
                TestTerminals.broadcast(helper, menu);
                var slots = slots(menu, kind);
                helper.assertTrue(ItemStack.matches(slots.get(0).getItem(), marker),
                        "A team member must see the live EnderChests channel");

                commands.performPrefixedCommand(source, "spc_teams disband");
                disbanded = true;
                helper.assertTrue(!slots.get(0).isActive() && slots.get(0).getItem().isEmpty(),
                        "Losing membership must revoke access immediately, before slot synchronization");
                assertBlockedClicks(helper, menu, slots.get(0), slots.get(1));
                TestTerminals.broadcast(helper, menu);
                helper.assertTrue(member.containerMenu != menu && slots.stream().noneMatch(Slot::isActive),
                        "The old menu must close after the team is disbanded");
                helper.assertTrue(ItemStack.matches(inventory.getItem(0), marker) && inventory.getItem(1).isEmpty(),
                        "A stale team card must not change the native contents");
            } finally {
                if (member.containerMenu == menu) menu.removed(member);
                inventory.setItem(0, original);
                inventory.setItem(1, target);
            }
        } finally {
            if (!disbanded) commands.performPrefixedCommand(source, "spc_teams disband");
        }
    }

    static void checkPrivateChest(GameTestHelper helper, ItemStack publicCard, ServerPlayer owner,
            ServerPlayer foreign, ChestKind kind, BlockPos pos, String frequency, Container privateInventory,
            Container publicInventory) {
        var privateLink = new ChestLink(owner.getUUID().toString(), frequency);
        var card = bind(helper, owner, kind, pos, privateLink);
        bind(helper, foreign, kind, pos, null);
        checkNativeMenuClicks(helper, owner, kind, card, privateInventory);
        helper.assertTrue(privateInventory != publicInventory, "The fixture must have distinct private and public storage");

        var swapping = TestTerminals.menu(helper, owner);
        var installed = TestTerminals.cardSlot(swapping);
        installed.set(publicCard.copy());
        TestTerminals.broadcast(helper, swapping);
        var stale = slots(swapping, kind).get(0);
        installed.set(ItemStack.EMPTY);
        TestTerminals.broadcast(helper, swapping);
        installed.set(card.copy());
        helper.assertTrue(!stale.isActive(), "Replacement must not be usable before broadcast");
        TestTerminals.broadcast(helper, swapping);
        helper.assertTrue(owner.containerMenu != swapping && !stale.isActive(),
                "A different address after an empty tick must invalidate the old menu");

        var menu = TestTerminals.menu(helper, foreign);
        var privateOriginal = privateInventory.getItem(0).copy();
        var publicOriginal = publicInventory.getItem(0).copy();
        var privateTarget = privateInventory.getItem(1).copy();
        var publicTarget = publicInventory.getItem(1).copy();
        var privateMarker = new ItemStack(Items.DIAMOND, 3);
        var publicMarker = new ItemStack(Items.GOLD_INGOT, 4);
        try {
            privateInventory.setItem(0, privateMarker.copy());
            privateInventory.setItem(1, ItemStack.EMPTY);
            publicInventory.setItem(0, publicMarker.copy());
            publicInventory.setItem(1, ItemStack.EMPTY);
            TestTerminals.cardSlot(menu).set(card.copy());
            TestTerminals.broadcast(helper, menu);
            var slots = slots(menu, kind);
            helper.assertTrue(ChestModuleProvider.status(menu, kind) == ChestModuleProvider.DENIED
                            && slots.stream().noneMatch(Slot::isActive)
                            && slots.get(0).getItem().isEmpty(),
                    "A foreign player holding the linked card must see neither the private nor the public frequency");
            assertBlockedClicks(helper, menu, slots.get(0), slots.get(1));
            helper.assertTrue(ItemStack.matches(privateInventory.getItem(0), privateMarker)
                            && ItemStack.matches(publicInventory.getItem(0), publicMarker)
                            && privateInventory.getItem(1).isEmpty() && publicInventory.getItem(1).isEmpty(),
                    "Foreign clicks must leave both native inventories untouched");
        } finally {
            menu.removed(foreign);
            privateInventory.setItem(0, privateOriginal);
            privateInventory.setItem(1, privateTarget);
            publicInventory.setItem(0, publicOriginal);
            publicInventory.setItem(1, publicTarget);
        }
    }
}
