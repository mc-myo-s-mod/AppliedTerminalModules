package me.myogoo.appliedterminalmodules.gametest;

import java.util.ArrayList;
import java.util.List;

import codechicken.enderstorage.api.Frequency;
import codechicken.enderstorage.init.EnderStorageModContent;
import codechicken.enderstorage.tile.TileEnderChest;
import codechicken.lib.colour.EnumColour;
import edivad.dimstorage.blockentity.BlockEntityDimChest;
import edivad.dimstorage.setup.ModRegistration;
import me.myogoo.appliedterminalmodules.integration.ChestKind;
import me.myogoo.appliedterminalmodules.integration.ChestLink;
import me.myogoo.appliedterminalmodules.menu.ChestModuleProvider;
import me.myogoo.myotus.api.MyotusAPI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;

final class ChestModuleGameTests {
    private static final BlockPos PUBLIC_CHEST = new BlockPos(1, 1, 1);
    private static final BlockPos PRIVATE_CHEST = new BlockPos(2, 1, 1);

    private ChestModuleGameTests() {}

    static List<GameTestMod.TestRegistration> registrations() {
        var tests = new ArrayList<GameTestMod.TestRegistration>();
        tests.add(new GameTestMod.TestRegistration("ender_chest_module_live_storage_and_removal",
                ChestModuleGameTests::vanillaStorage));
        if (ModList.get().isLoaded("enderstorage")) {
            tests.add(new GameTestMod.TestRegistration("ender_storage_module_binding_and_permissions",
                    EnderStorageTests::run));
        }
        if (ModList.get().isLoaded("dimstorage")) {
            tests.add(new GameTestMod.TestRegistration("dim_storage_module_binding_and_permissions",
                    DimStorageTests::run));
        }
        return List.copyOf(tests);
    }

    private static void vanillaStorage(GameTestHelper helper) {
        var kind = ChestKind.VANILLA;
        var first = TestTerminals.open(helper);
        var second = TestTerminals.open(helper, kind.card());
        try {
            for (var candidate : ChestKind.values()) {
                if (candidate == ChestKind.VANILLA) continue;
                boolean enabled = candidate.supported() && ModList.get().isLoaded(candidate.mod);
                boolean registered = !chestSlots(first, candidate).isEmpty();
                helper.assertTrue(candidate.card().isAvailable() == enabled && registered == enabled,
                        "Available cards and registered slots must match loaded integrations: " + candidate.id);
            }
            var slots = chestSlots(first, kind);
            helper.assertTrue(slots.size() == 27 && slots.stream().noneMatch(Slot::isActive),
                    "Vanilla ender slots should have fixed indices and start disabled");
            first.installCard(kind.card());

            var firstStorage = first.player().getEnderChestInventory();
            var secondStorage = second.player().getEnderChestInventory();
            var otherStack = new ItemStack(Items.GOLD_INGOT, 3);
            secondStorage.setItem(26, otherStack.copy());
            second.tick();
            var otherSlot = chestSlots(second, kind).get(26);
            helper.assertTrue(otherSlot.isActive() && ItemStack.matches(otherSlot.getItem(), otherStack),
                    "The second viewer should see their own ender inventory");

            assertLiveRoundTrip(first, kind, firstStorage);
            var slot = slots.get(26);
            var remaining = new ItemStack(Items.DIAMOND, 2);
            firstStorage.setItem(26, remaining.copy());
            var cardSlot = TestTerminals.cardSlots(first.menu()).stream()
                    .filter(candidate -> candidate.getItem().is(kind.card()))
                    .findFirst().orElseThrow();
            first.menu().clicked(cardSlot.index, 0, ContainerInput.PICKUP, first.player());
            helper.assertTrue(first.menu().getCarried().is(kind.card()), "Picking up the card should uninstall it");

            // Send a stale slot click before broadcast can detach the backing inventory.
            helper.assertFalse(slot.isActive(), "Removing the card should disable its slots immediately");
            first.menu().clicked(slot.index, 0, ContainerInput.PICKUP, first.player());
            helper.assertTrue(first.menu().getCarried().is(kind.card())
                            && ItemStack.matches(firstStorage.getItem(26), remaining),
                    "A stale click must neither swap the card in nor take the ender stack");

            first.tick();
            helper.assertTrue(chestSlots(first, kind).get(26) == slot && !slot.isActive() && !slot.hasItem(),
                    "Removed card should leave the original menu slot disabled and empty");
            helper.assertTrue(otherSlot.isActive()
                            && ItemStack.matches(otherSlot.getItem(), otherStack)
                            && ItemStack.matches(secondStorage.getItem(26), otherStack),
                    "First viewer's mutations and card removal must leave the second viewer's storage alone");
        } finally {
            second.close();
            first.close();
        }
        helper.succeed();
    }

    private static List<Slot> chestSlots(TestTerminals.TerminalFixture fixture, ChestKind kind) {
        return MyotusAPI.terminalModules().slots(fixture.menu(), kind.card());
    }

    private static void assertLiveRoundTrip(TestTerminals.TerminalFixture fixture, ChestKind kind, Container storage) {
        var helper = fixture.helper();
        var slots = chestSlots(fixture, kind);
        int size = storage.getContainerSize();
        helper.assertTrue(slots.size() >= size && slots.stream().filter(Slot::isActive).count() == size,
                kind.id + " should expose exactly the native storage capacity");
        int index = size - 1;
        var slot = slots.get(index);
        var original = storage.getItem(index).copy();
        var probe = new ItemStack(Items.IRON_INGOT, 7);
        try {
            storage.setItem(index, probe.copy());
            fixture.tick();
            helper.assertTrue(ItemStack.matches(slot.getItem(), probe), "Open menu should see a native inventory change");
            helper.assertTrue(!fixture.menu().canTakeItemForPickAll(probe, slot),
                    "Double-clicking another inventory must not collect matching chest items");
            fixture.click(slot, ContainerInput.PICKUP);
            helper.assertTrue(ItemStack.matches(fixture.menu().getCarried(), probe) && storage.getItem(index).isEmpty(),
                    "Picking up a chest slot should remove the native stack onto the cursor");
            fixture.click(slot, 1, ContainerInput.PICKUP);
            helper.assertTrue(ItemStack.matches(storage.getItem(index), probe.copyWithCount(1))
                            && ItemStack.matches(fixture.menu().getCarried(), probe.copyWithCount(6)),
                    "Right-click should deposit one item into native storage");
            fixture.click(slot, ContainerInput.PICKUP);
            helper.assertTrue(ItemStack.matches(storage.getItem(index), probe) && fixture.menu().getCarried().isEmpty(),
                    "Left-click should deposit the remaining cursor stack into native storage");
        } finally {
            storage.setItem(index, original);
        }
    }

    private static void assertLinkedStorage(GameTestHelper helper, ChestKind kind, ServerPlayer owner,
            String frequency, NativeChest publicChest, NativeChest privateChest) {
        var outsider = TestTerminals.player(helper);
        var publicCard = new ItemStack(kind.card());
        var privateCard = new ItemStack(kind.card());
        helper.assertTrue(useCard(kind, owner, publicChest.block(), publicCard).consumesAction()
                        && new ChestLink(ChestLink.PUBLIC, frequency).equals(kind.card().link(publicCard)),
                "Sneak-use should bind the actual non-default public frequency");
        helper.assertTrue(useCard(kind, owner, privateChest.block(), privateCard).consumesAction()
                        && new ChestLink(owner.getUUID().toString(), frequency).equals(kind.card().link(privateCard)),
                "Sneak-use should bind the owner's private frequency");
        var rejectedCard = new ItemStack(kind.card());
        helper.assertTrue(useCard(kind, outsider, privateChest.block(), rejectedCard) == InteractionResult.FAIL
                        && kind.card().link(rejectedCard) == null,
                "A foreign player must be unable to bind the private chest");

        var viewer = TestTerminals.open(helper, outsider);
        var ownerView = TestTerminals.open(helper, owner);
        var publicStorage = publicChest.storage();
        var privateStorage = privateChest.storage();
        var originalPublic = publicStorage.getItem(0).copy();
        var originalPrivate = privateStorage.getItem(0).copy();
        try {
            viewer.installCard(publicCard);
            assertLiveRoundTrip(viewer, kind, publicStorage);
            viewer.removeCard(kind.card());
            // Install a copy of the owner's genuinely bound card to exercise access on resolution too.
            viewer.installCard(privateCard.copy());
            ownerView.installCard(publicCard.copy());
            ownerView.removeCard(kind.card());
            var stale = chestSlots(ownerView, kind).getFirst();
            var oldMenu = ownerView.menu();
            TestTerminals.cardSlots(oldMenu).getFirst().set(privateCard.copy());
            helper.assertTrue(!stale.isActive(), "Replacement must be inactive before broadcast");
            ownerView.tick();
            helper.assertTrue(owner.containerMenu != oldMenu && !stale.isActive(),
                    "A different address after an empty tick must invalidate the old menu");
            ownerView = TestTerminals.open(helper, owner);
            ownerView.installCard(privateCard);

            var publicProbe = new ItemStack(Items.GOLD_INGOT, 3);
            var privateProbe = new ItemStack(Items.DIAMOND, 2);
            publicStorage.setItem(0, publicProbe.copy());
            privateStorage.setItem(0, privateProbe.copy());
            ownerView.tick();
            viewer.tick();

            var ownerSlot = chestSlots(ownerView, kind).getFirst();
            helper.assertTrue(ownerSlot.isActive() && ItemStack.matches(ownerSlot.getItem(), privateProbe),
                    "Owner should see the private inventory for the same frequency");
            var foreignSlot = chestSlots(viewer, kind).getFirst();
            helper.assertTrue(ChestModuleProvider.status(viewer.menu(), kind) == ChestModuleProvider.DENIED
                            && !foreignSlot.isActive() && !foreignSlot.hasItem(),
                    "Foreign owner card should be denied without exposing the public channel at that frequency");

            viewer.click(foreignSlot, ContainerInput.PICKUP);
            helper.assertTrue(viewer.menu().getCarried().isEmpty(), "Denied click must not extract a stack");
            var offered = new ItemStack(Items.EMERALD, 4);
            viewer.menu().setCarried(offered.copy());
            viewer.click(foreignSlot, ContainerInput.PICKUP);
            helper.assertTrue(ItemStack.matches(viewer.menu().getCarried(), offered)
                            && ItemStack.matches(privateStorage.getItem(0), privateProbe)
                            && ItemStack.matches(publicStorage.getItem(0), publicProbe),
                    "Denied clicks must leave the cursor and both native inventories unchanged");
        } finally {
            publicStorage.setItem(0, originalPublic);
            privateStorage.setItem(0, originalPrivate);
            ownerView.close();
            viewer.close();
        }
    }

    private static InteractionResult useCard(ChestKind kind, ServerPlayer player, BlockEntity chest, ItemStack stack) {
        var hand = InteractionHand.MAIN_HAND;
        var before = player.getMainHandItem();
        boolean wasSneaking = player.isShiftKeyDown();
        player.setItemInHand(hand, stack);
        player.setShiftKeyDown(true);
        var pos = chest.getBlockPos();
        try {
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            return kind.card().useOn(new UseOnContext(player, hand, hit));
        } finally {
            player.setShiftKeyDown(wasSneaking);
            player.setItemInHand(hand, before);
        }
    }

    private record NativeChest(BlockEntity block, Container storage) {}

    // Each optional API is linked only through its own runner, registered behind the mod check.
    private static final class EnderStorageTests {
        private static void run(GameTestHelper helper) {
            var owner = TestTerminals.player(helper);
            var frequency = new Frequency(EnumColour.RED, EnumColour.GREEN, EnumColour.BLUE);
            var block = EnderStorageModContent.ENDER_CHEST_BLOCK.get();
            helper.setBlock(PUBLIC_CHEST, block);
            helper.setBlock(PRIVATE_CHEST, block);
            var publicChest = helper.getBlockEntity(PUBLIC_CHEST, TileEnderChest.class);
            var privateChest = helper.getBlockEntity(PRIVATE_CHEST, TileEnderChest.class);
            publicChest.setFreq(frequency);
            privateChest.setFreq(frequency.withOwner(owner));

            // RED=14, GREEN=13, BLUE=11 in the native colour enum.
            assertLinkedStorage(helper, ChestKind.ENDER_STORAGE, owner, "edb",
                    new NativeChest(publicChest, publicChest.getStorage()),
                    new NativeChest(privateChest, privateChest.getStorage()));
            helper.succeed();
        }
    }

    private static final class DimStorageTests {
        private static void run(GameTestHelper helper) {
            var owner = TestTerminals.player(helper);
            int channel = 37;
            var block = ModRegistration.DIMCHEST.get();
            helper.setBlock(PUBLIC_CHEST, block);
            helper.setBlock(PRIVATE_CHEST, block);
            var publicChest = helper.getBlockEntity(PUBLIC_CHEST, BlockEntityDimChest.class);
            var privateChest = helper.getBlockEntity(PRIVATE_CHEST, BlockEntityDimChest.class);
            publicChest.setFrequency(new edivad.dimstorage.api.Frequency(channel));
            privateChest.setFrequency(new edivad.dimstorage.api.Frequency(owner, channel));

            assertLinkedStorage(helper, ChestKind.DIM_STORAGE, owner, Integer.toString(channel),
                    new NativeChest(publicChest, publicChest.getStorage()),
                    new NativeChest(privateChest, privateChest.getStorage()));
            helper.succeed();
        }
    }
}
