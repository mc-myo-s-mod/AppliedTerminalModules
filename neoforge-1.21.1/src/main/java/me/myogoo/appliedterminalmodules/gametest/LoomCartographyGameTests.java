package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;

import appeng.menu.SlotSemantics;
import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import me.myogoo.appliedterminalmodules.menu.WorkstationModuleProvider;
import me.myogoo.myotus.api.MyotusAPI;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.MapPostProcessing;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(AppliedTerminalModules.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LoomCartographyGameTests {
    private LoomCartographyGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void loomConsumesBannerAndDyeButKeepsPatternItem(GameTestHelper helper) {
        var fixture = station(helper, WorkstationKind.LOOM);
        var slots = slots(fixture, WorkstationKind.LOOM);
        helper.assertTrue(!slots.get(0).mayPlace(new ItemStack(Items.STICK))
                        && !slots.get(1).mayPlace(new ItemStack(Items.STICK))
                        && !slots.get(2).mayPlace(new ItemStack(Items.STICK)), "Loom inputs preserve native item predicates");
        slots.get(0).setByPlayer(new ItemStack(Items.WHITE_BANNER, 2));
        slots.get(1).setByPlayer(new ItemStack(Items.RED_DYE, 2));
        slots.get(2).setByPlayer(new ItemStack(Items.CREEPER_BANNER_PATTERN));
        helper.assertTrue(WorkstationModuleProvider.patterns(fixture.menu()).size() == 1,
                "A creeper pattern item restricts the native pattern list and automatically selects it");
        var output = slots.getLast().safeTake(1, 1, fixture.player());
        var layers = output.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY).layers();
        helper.assertTrue(output.is(Items.WHITE_BANNER) && output.getCount() == 1 && layers.size() == 1
                        && layers.getFirst().color() == DyeColor.RED, "The crafted banner contains its selected red pattern");
        helper.assertTrue(slots.get(0).getItem().getCount() == 1 && slots.get(1).getItem().getCount() == 1
                        && slots.get(2).getItem().is(Items.CREEPER_BANNER_PATTERN),
                "Taking consumes exactly one banner and dye, retaining the reusable pattern item");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void loomValidatesPatternSelectionAndSixLayerLimit(GameTestHelper helper) {
        var fixture = station(helper, WorkstationKind.LOOM);
        var slots = slots(fixture, WorkstationKind.LOOM);
        slots.get(0).setByPlayer(new ItemStack(Items.WHITE_BANNER));
        slots.get(1).setByPlayer(new ItemStack(Items.BLUE_DYE));
        var patterns = WorkstationModuleProvider.patterns(fixture.menu());
        var selected = patterns.getFirst().unwrapKey().orElseThrow().location();
        helper.assertTrue(!WorkstationModuleProvider.selectPattern(fixture.menu(), ResourceLocation.withDefaultNamespace("missing")),
                "A client cannot select an unknown pattern");
        embeddedPacket(helper, () -> WorkstationModuleProvider.selectPattern(fixture.menu(), selected));
        helper.assertTrue(!slots.getLast().getItem().isEmpty()
                        && selected.equals(WorkstationModuleProvider.selectedPattern(fixture.menu())),
                "Selecting an available pattern creates a server-owned result");
        var builder = new BannerPatternLayers.Builder();
        for (int i = 0; i < 6; i++) builder.add(patterns.getFirst(), DyeColor.BLUE);
        var full = new ItemStack(Items.WHITE_BANNER);
        full.set(DataComponents.BANNER_PATTERNS, builder.build());
        slots.get(0).setByPlayer(full);
        helper.assertTrue(WorkstationModuleProvider.hasMaximumPatterns(fixture.menu())
                        && !WorkstationModuleProvider.selectPattern(fixture.menu(), selected) && slots.getLast().getItem().isEmpty(),
                "A forged button packet cannot bypass the six-pattern limit");
        full.set(DataComponents.BANNER_PATTERNS, builder.build().removeLast());
        slots.get(0).setByPlayer(full.copy());
        embeddedPacket(helper, () -> WorkstationModuleProvider.selectPattern(fixture.menu(), selected));
        helper.assertTrue(slots.getLast().safeTake(1, 1, fixture.player()).get(DataComponents.BANNER_PATTERNS).layers().size() == 6,
                "A five-layer banner may receive its sixth pattern");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void cartographyCloneRequiresCompleteOutputAndConsumesBothInputs(GameTestHelper helper) {
        var fixture = station(helper, WorkstationKind.CARTOGRAPHY);
        var slots = slots(fixture, WorkstationKind.CARTOGRAPHY);
        var original = map(fixture, (byte) 1);
        var id = original.get(DataComponents.MAP_ID);
        slots.getFirst().setByPlayer(original.copyWithCount(2));
        slots.get(1).setByPlayer(new ItemStack(Items.MAP, 2));
        var output = slots.getLast();
        helper.assertTrue(output.getItem().getCount() == 2 && output.getItem().get(DataComponents.MAP_ID).equals(id),
                "Map cloning previews two maps sharing the original data");
        helper.assertTrue(output.safeTake(1, Integer.MAX_VALUE, fixture.player()).isEmpty()
                        && output.tryRemove(2, 1, fixture.player()).isEmpty(), "Partial clone extraction cannot duplicate maps");
        var result = output.safeTake(2, 2, fixture.player());
        helper.assertTrue(result.is(Items.FILLED_MAP) && result.getCount() == 2 && result.get(DataComponents.MAP_ID).equals(id)
                        && slots.getFirst().getItem().getCount() == 1 && slots.get(1).getItem().getCount() == 1,
                "A complete clone consumes one filled map and one blank map");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void cartographyZoomAndLockCreateNewSavedDataOnlyOnTake(GameTestHelper helper) {
        var fixture = station(helper, WorkstationKind.CARTOGRAPHY);
        var slots = slots(fixture, WorkstationKind.CARTOGRAPHY);
        var original = map(fixture, (byte) 1);
        var id = original.get(DataComponents.MAP_ID);
        var data = MapItem.getSavedData(original, fixture.player().level());
        data.setColor(50, 50, (byte) 17);
        slots.getFirst().setByPlayer(original.copy());
        slots.get(1).setByPlayer(new ItemStack(Items.PAPER, 2));
        helper.assertTrue(slots.getLast().getItem().get(DataComponents.MAP_POST_PROCESSING) == MapPostProcessing.SCALE
                        && data.scale == 1, "The zoom preview does not modify the source saved map");
        var zoom = slots.getLast().safeTake(1, 1, fixture.player());
        helper.assertTrue(!zoom.get(DataComponents.MAP_ID).equals(id) && !zoom.has(DataComponents.MAP_POST_PROCESSING)
                        && MapItem.getSavedData(zoom, fixture.player().level()).scale == 2 && data.scale == 1,
                "Taking performs native map scaling once and leaves the original map unchanged");
        slots.getFirst().setByPlayer(original.copy());
        slots.get(1).setByPlayer(new ItemStack(Items.GLASS_PANE, 2));
        var locked = slots.getLast().safeTake(1, 1, fixture.player());
        var lockedData = MapItem.getSavedData(locked, fixture.player().level());
        helper.assertTrue(!locked.get(DataComponents.MAP_ID).equals(id) && lockedData.locked && !data.locked
                        && lockedData.colors[50 + 50 * 128] == 17 && !locked.has(DataComponents.MAP_POST_PROCESSING),
                "Taking locks a new saved map with copied real pixel data, preserving the original");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void cartographyRejectsLockedAndMaximumScaleProcessing(GameTestHelper helper) {
        var fixture = station(helper, WorkstationKind.CARTOGRAPHY);
        var slots = slots(fixture, WorkstationKind.CARTOGRAPHY);
        var maximum = map(fixture, (byte) 4);
        slots.getFirst().setByPlayer(maximum);
        slots.get(1).setByPlayer(new ItemStack(Items.PAPER));
        helper.assertTrue(slots.getLast().getItem().isEmpty(), "Scale four cannot be enlarged");
        var original = map(fixture, (byte) 0);
        MapItem.lockMap(fixture.player().level(), original);
        slots.getFirst().setByPlayer(original);
        helper.assertTrue(slots.getLast().getItem().isEmpty(), "Locked maps cannot be enlarged");
        slots.get(1).setByPlayer(new ItemStack(Items.GLASS_PANE));
        helper.assertTrue(slots.getLast().getItem().isEmpty(), "Locked maps cannot be locked again");
        slots.get(1).setByPlayer(new ItemStack(Items.MAP));
        helper.assertTrue(slots.getLast().getItem().getCount() == 2, "Locked maps can still be cloned");
        slots.getFirst().setByPlayer(new ItemStack(Items.FILLED_MAP));
        helper.assertTrue(slots.getLast().getItem().isEmpty(), "A missing map ID cannot leave a previous preview");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void loomAndCartographyPreviewProtectionAndClosure(GameTestHelper helper) {
        for (var kind : List.of(WorkstationKind.LOOM, WorkstationKind.CARTOGRAPHY)) {
            var fixture = station(helper, kind);
            var slots = slots(fixture, kind);
            if (kind == WorkstationKind.LOOM) {
                slots.get(0).setByPlayer(new ItemStack(Items.WHITE_BANNER, 2));
                slots.get(1).setByPlayer(new ItemStack(Items.RED_DYE, 3));
                slots.get(2).setByPlayer(new ItemStack(Items.CREEPER_BANNER_PATTERN));
            } else {
                slots.get(0).setByPlayer(map(fixture, (byte) 0).copyWithCount(2));
                slots.get(1).setByPlayer(new ItemStack(Items.GLASS_PANE, 3));
            }
            var preview = slots.getLast().getItem().copy();
            var before = slots.subList(0, kind.inputCount()).stream().map(slot -> slot.getItem().copy()).toList();
            helper.assertTrue(!preview.isEmpty() && !fixture.menu().canTakeItemForPickAll(preview, slots.getLast()),
                    "Double-click collection must exclude the native module preview: " + kind);
            var ordinary = fixture.menu().getSlots(SlotSemantics.PLAYER_INVENTORY).getFirst();
            var empty = fixture.menu().getSlots(SlotSemantics.PLAYER_HOTBAR).getLast();
            ordinary.setByPlayer(preview.copyWithCount(3));
            fixture.menu().setCarried(preview.copyWithCount(1));
            fixture.menu().clicked(empty.index, 0, ClickType.PICKUP_ALL, fixture.player());
            helper.assertTrue(ordinary.getItem().isEmpty() && ItemStack.matches(fixture.menu().getCarried(), preview.copyWithCount(4)),
                    "Pick-all really collects matching ordinary inventory items: " + kind);
            helper.assertTrue(ItemStack.matches(preview, slots.getLast().getItem()), "Pick-all cannot consume the preview");
            for (int i = 0; i < before.size(); i++) {
                helper.assertTrue(ItemStack.matches(before.get(i), slots.get(i).getItem()), "Pick-all cannot consume input " + i);
            }
            fixture.menu().setCarried(ItemStack.EMPTY);
            fixture.menu().clicked(slots.getLast().index, 0, ClickType.PICKUP, fixture.player());
            var taken = fixture.menu().getCarried();
            helper.assertTrue(taken.getCount() == 1 && taken.is(preview.getItem()), "Normal output pickup still works: " + kind);
            if (kind == WorkstationKind.CARTOGRAPHY) {
                helper.assertTrue(MapItem.getSavedData(taken, fixture.player().level()).locked
                                && !taken.get(DataComponents.MAP_ID).equals(preview.get(DataComponents.MAP_ID)),
                        "Only normal pickup creates the new locked map");
            }
            for (int i = 0; i < before.size(); i++) {
                int consumed = kind == WorkstationKind.LOOM && i == 2 ? 0 : 1;
                helper.assertTrue(slots.get(i).getItem().getCount() == before.get(i).getCount() - consumed,
                        "Normal output pickup consumes each ingredient exactly once: " + kind + " input " + i);
            }
            fixture.menu().setCarried(ItemStack.EMPTY);
            var inputs = slots.subList(0, kind.inputCount()).stream().map(slot -> slot.getItem().copy()).toList();
            ItemStack card = TestTerminals.cardSlot(fixture.menu()).getItem().copy();
            fixture.menu().removed(fixture.player());
            var reopened = TestTerminals.menu(helper, fixture.player());
            TestTerminals.cardSlot(reopened).set(card);
            var reopenedSlots = MyotusAPI.terminalModules().slots(reopened, kind.card());
            for (int i = 0; i < inputs.size(); i++) {
                helper.assertTrue(ItemStack.matches(inputs.get(i), reopenedSlots.get(i).getItem()),
                        "Input persists across close and reopen: " + kind);
            }
        }
        helper.succeed();
    }

    private static TestTerminals.Fixture station(GameTestHelper helper, WorkstationKind kind) {
        var fixture = TestTerminals.create(helper);
        TestTerminals.install(fixture, kind.card());
        return fixture;
    }

    private static List<Slot> slots(TestTerminals.Fixture fixture, WorkstationKind kind) {
        return MyotusAPI.terminalModules().slots(fixture.menu(), kind.card());
    }

    private static ItemStack map(TestTerminals.Fixture fixture, byte scale) {
        return MapItem.create(fixture.player().level(), 0, 0, scale, true, false);
    }

    private static void embeddedPacket(GameTestHelper helper, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException error) {
            helper.assertTrue(error.getMessage() != null && error.getMessage().contains("may not be sent to the client"),
                    "Unexpected embedded-player error: " + error);
        }
    }
}
