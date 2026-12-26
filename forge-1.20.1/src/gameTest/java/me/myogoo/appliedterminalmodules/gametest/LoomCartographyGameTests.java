package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;
import java.util.Objects;

import appeng.menu.SlotSemantics;
import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import me.myogoo.appliedterminalmodules.menu.WorkstationModuleProvider;
import me.myogoo.myotus.api.MyotusAPI;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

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
        var output = output(slots).safeTake(1, 1, fixture.player());
        var layers = BannerBlockEntity.getItemPatterns(output);
        helper.assertTrue(output.is(Items.WHITE_BANNER) && output.getCount() == 1 && layers.size() == 1
                        && layers.getCompound(0).getInt("Color") == DyeColor.RED.getId(),
                "The crafted banner contains its selected red pattern");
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
        var selected = patterns.get(0).unwrapKey().orElseThrow().location();
        helper.assertTrue(!WorkstationModuleProvider.selectPattern(fixture.menu(), ResourceLocation.withDefaultNamespace("missing")),
                "A client cannot select an unknown pattern");
        embeddedPacket(helper, () -> WorkstationModuleProvider.selectPattern(fixture.menu(), selected));
        helper.assertTrue(!output(slots).getItem().isEmpty()
                        && selected.equals(WorkstationModuleProvider.selectedPattern(fixture.menu())),
                "Selecting an available pattern creates a server-owned result");
        var builder = new BannerPattern.Builder();
        for (int i = 0; i < 6; i++) builder.addPattern(patterns.get(0), DyeColor.BLUE);
        var full = new ItemStack(Items.WHITE_BANNER);
        var tag = new CompoundTag();
        tag.put("Patterns", builder.toListTag());
        BlockItem.setBlockEntityData(full, BlockEntityType.BANNER, tag);
        slots.get(0).setByPlayer(full);
        helper.assertTrue(WorkstationModuleProvider.hasMaximumPatterns(fixture.menu())
                        && !WorkstationModuleProvider.selectPattern(fixture.menu(), selected) && output(slots).getItem().isEmpty(),
                "A forged button packet cannot bypass the six-pattern limit");
        BannerBlockEntity.removeLastPattern(full);
        slots.get(0).setByPlayer(full.copy());
        embeddedPacket(helper, () -> WorkstationModuleProvider.selectPattern(fixture.menu(), selected));
        helper.assertTrue(BannerBlockEntity.getPatternCount(output(slots).safeTake(1, 1, fixture.player())) == 6,
                "A five-layer banner may receive its sixth pattern");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void cartographyCloneRequiresCompleteOutputAndConsumesBothInputs(GameTestHelper helper) {
        var fixture = station(helper, WorkstationKind.CARTOGRAPHY);
        var slots = slots(fixture, WorkstationKind.CARTOGRAPHY);
        var original = map(fixture, (byte) 1);
        Integer id = MapItem.getMapId(original);
        slots.get(0).setByPlayer(original.copyWithCount(2));
        slots.get(1).setByPlayer(new ItemStack(Items.MAP, 2));
        var output = output(slots);
        helper.assertTrue(output.getItem().getCount() == 2 && Objects.equals(MapItem.getMapId(output.getItem()), id),
                "Map cloning previews two maps sharing the original data");
        helper.assertTrue(output.safeTake(1, Integer.MAX_VALUE, fixture.player()).isEmpty()
                        && output.tryRemove(2, 1, fixture.player()).isEmpty(), "Partial clone extraction cannot duplicate maps");
        var result = output.safeTake(2, 2, fixture.player());
        helper.assertTrue(result.is(Items.FILLED_MAP) && result.getCount() == 2
                        && Objects.equals(MapItem.getMapId(result), id)
                        && slots.get(0).getItem().getCount() == 1 && slots.get(1).getItem().getCount() == 1,
                "A complete clone consumes one filled map and one blank map");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void cartographyZoomAndLockCreateNewSavedDataOnlyOnTake(GameTestHelper helper) {
        var fixture = station(helper, WorkstationKind.CARTOGRAPHY);
        var slots = slots(fixture, WorkstationKind.CARTOGRAPHY);
        var original = map(fixture, (byte) 1);
        Integer id = MapItem.getMapId(original);
        var data = MapItem.getSavedData(id, fixture.player().level());
        data.setColor(50, 50, (byte) 17);
        slots.get(0).setByPlayer(original.copy());
        slots.get(1).setByPlayer(new ItemStack(Items.PAPER, 2));
        var zoomPreview = output(slots).getItem();
        helper.assertTrue(zoomPreview.hasTag() && zoomPreview.getTag().getInt(MapItem.MAP_SCALE_TAG) > 0
                        && data.scale == 1, "The zoom preview does not modify the source saved map");
        var zoom = output(slots).safeTake(1, 1, fixture.player());
        helper.assertTrue(!Objects.equals(MapItem.getMapId(zoom), id)
                        && (!zoom.hasTag() || !zoom.getTag().contains(MapItem.MAP_SCALE_TAG))
                        && MapItem.getSavedData(zoom, fixture.player().level()).scale == 2 && data.scale == 1,
                "Taking performs native map scaling once and leaves the original map unchanged");
        slots.get(0).setByPlayer(original.copy());
        slots.get(1).setByPlayer(new ItemStack(Items.GLASS_PANE, 2));
        var locked = output(slots).safeTake(1, 1, fixture.player());
        var lockedData = MapItem.getSavedData(locked, fixture.player().level());
        helper.assertTrue(!Objects.equals(MapItem.getMapId(locked), id) && lockedData.locked && !data.locked
                        && lockedData.colors[50 + 50 * 128] == 17
                        && (!locked.hasTag() || !locked.getTag().contains(MapItem.MAP_LOCK_TAG)),
                "Taking locks a new saved map with copied real pixel data, preserving the original");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 20)
    public static void cartographyRejectsLockedAndMaximumScaleProcessing(GameTestHelper helper) {
        var fixture = station(helper, WorkstationKind.CARTOGRAPHY);
        var slots = slots(fixture, WorkstationKind.CARTOGRAPHY);
        var maximum = map(fixture, (byte) 4);
        slots.get(0).setByPlayer(maximum);
        slots.get(1).setByPlayer(new ItemStack(Items.PAPER));
        helper.assertTrue(output(slots).getItem().isEmpty(), "Scale four cannot be enlarged");
        var original = map(fixture, (byte) 0);
        MapItem.lockMap(fixture.player().level(), original);
        slots.get(0).setByPlayer(original);
        helper.assertTrue(output(slots).getItem().isEmpty(), "Locked maps cannot be enlarged");
        slots.get(1).setByPlayer(new ItemStack(Items.GLASS_PANE));
        helper.assertTrue(output(slots).getItem().isEmpty(), "Locked maps cannot be locked again");
        slots.get(1).setByPlayer(new ItemStack(Items.MAP));
        helper.assertTrue(output(slots).getItem().getCount() == 2, "Locked maps can still be cloned");
        slots.get(0).setByPlayer(new ItemStack(Items.FILLED_MAP));
        helper.assertTrue(output(slots).getItem().isEmpty(), "A missing map ID cannot leave a previous preview");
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
            var preview = output(slots).getItem().copy();
            var before = slots.subList(0, kind.inputCount()).stream().map(slot -> slot.getItem().copy()).toList();
            helper.assertTrue(!preview.isEmpty() && !fixture.menu().canTakeItemForPickAll(preview, output(slots)),
                    "Double-click collection must exclude the native module preview: " + kind);
            var ordinary = fixture.menu().getSlots(SlotSemantics.PLAYER_INVENTORY).get(0);
            var hotbar = fixture.menu().getSlots(SlotSemantics.PLAYER_HOTBAR);
            var empty = hotbar.get(hotbar.size() - 1);
            ordinary.setByPlayer(preview.copyWithCount(3));
            fixture.menu().setCarried(preview.copyWithCount(1));
            fixture.menu().clicked(empty.index, 0, ClickType.PICKUP_ALL, fixture.player());
            helper.assertTrue(ordinary.getItem().isEmpty() && ItemStack.matches(fixture.menu().getCarried(), preview.copyWithCount(4)),
                    "Pick-all really collects matching ordinary inventory items: " + kind);
            helper.assertTrue(ItemStack.matches(preview, output(slots).getItem()), "Pick-all cannot consume the preview");
            for (int i = 0; i < before.size(); i++) {
                helper.assertTrue(ItemStack.matches(before.get(i), slots.get(i).getItem()), "Pick-all cannot consume input " + i);
            }
            fixture.menu().setCarried(ItemStack.EMPTY);
            fixture.menu().clicked(output(slots).index, 0, ClickType.PICKUP, fixture.player());
            var taken = fixture.menu().getCarried();
            helper.assertTrue(taken.getCount() == 1 && taken.is(preview.getItem()), "Normal output pickup still works: " + kind);
            if (kind == WorkstationKind.CARTOGRAPHY) {
                helper.assertTrue(MapItem.getSavedData(taken, fixture.player().level()).locked
                                && !Objects.equals(MapItem.getMapId(taken), MapItem.getMapId(preview)),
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
            TestTerminals.remove(fixture);
            fixture.menu().removed(fixture.player());
            var reopened = TestTerminals.menu(helper, fixture.player());
            TestTerminals.cardSlot(reopened).set(card);
            var restored = MyotusAPI.terminalModules().slots(reopened, kind.card());
            for (int i = 0; i < inputs.size(); i++) {
                helper.assertTrue(ItemStack.matches(inputs.get(i), restored.get(i).getItem()),
                        "The card retains each input after reopening: " + kind + " input " + i);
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

    private static Slot output(List<Slot> slots) {
        return slots.get(slots.size() - 1);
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
