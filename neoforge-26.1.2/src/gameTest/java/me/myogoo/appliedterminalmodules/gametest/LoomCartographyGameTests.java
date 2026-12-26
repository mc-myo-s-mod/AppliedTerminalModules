package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;

import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.ModuleSemantics;
import me.myogoo.appliedterminalmodules.menu.WorkstationModuleProvider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.block.entity.BannerPatternLayers;

final class LoomCartographyGameTests {
    private LoomCartographyGameTests() {}

    static List<GameTestMod.TestRegistration> registrations() {
        return List.of(
                new GameTestMod.TestRegistration("loom_selects_pattern_crafts_and_enforces_limit",
                        LoomCartographyGameTests::loom),
                new GameTestMod.TestRegistration("cartography_clones_scales_locks_and_persists_inputs",
                        LoomCartographyGameTests::cartography)
        );
    }

    private static void loom(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.LOOM_MODULE.get());
        fixture.slot(ModuleSemantics.LOOM, 0).set(new ItemStack(Items.WHITE_BANNER));
        fixture.slot(ModuleSemantics.LOOM, 1).set(new ItemStack(Items.BLACK_DYE, 8));
        fixture.tick();

        var patterns = WorkstationModuleProvider.patterns(fixture.menu());
        helper.assertTrue(!patterns.isEmpty(), "Expected selectable loom patterns");
        Identifier firstId = patterns.getFirst().unwrapKey().orElseThrow().identifier();
        helper.assertTrue(WorkstationModuleProvider.selectPattern(fixture.menu(), firstId),
                "Selecting first banner pattern should succeed");
        fixture.tick();

        var output = fixture.slot(ModuleSemantics.LOOM, 3);
        helper.assertTrue(output.getItem().is(Items.WHITE_BANNER), "Expected patterned banner output");
        fixture.click(output, ContainerInput.PICKUP);
        ItemStack banner = fixture.menu().getCarried().copy();
        fixture.menu().setCarried(ItemStack.EMPTY);
        helper.assertTrue(banner.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY)
                .layers().size() == 1, "Crafted banner should have 1 pattern layer");

        for (int i = 1; i < 6; i++) {
            fixture.slot(ModuleSemantics.LOOM, 0).set(banner);
            fixture.tick();
            helper.assertTrue(WorkstationModuleProvider.selectPattern(fixture.menu(), firstId),
                    "Should allow layer " + (i + 1));
            fixture.tick();
            fixture.click(output, ContainerInput.PICKUP);
            banner = fixture.menu().getCarried().copy();
            fixture.menu().setCarried(ItemStack.EMPTY);
        }

        fixture.slot(ModuleSemantics.LOOM, 0).set(banner);
        fixture.tick();
        helper.assertTrue(WorkstationModuleProvider.hasMaximumPatterns(fixture.menu()),
                "Banner with 6 patterns must hit limit");
        helper.assertTrue(!WorkstationModuleProvider.selectPattern(fixture.menu(), firstId),
                "Loom must block selecting another pattern past max layers");

        fixture.reopen();
        helper.assertTrue(fixture.slot(ModuleSemantics.LOOM, 0).getItem().is(Items.WHITE_BANNER),
                "Loom banner must persist after reopening");
        fixture.close();
        helper.succeed();
    }

    private static void cartography(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.CARTOGRAPHY_MODULE.get());
        ItemStack filledMap = MapItem.create(helper.getLevel(), 0, 0, (byte) 0, true, false);
        var originalId = filledMap.get(DataComponents.MAP_ID);
        helper.assertTrue(originalId != null, "Created map must have MAP_ID");

        // Clone map
        fixture.slot(ModuleSemantics.CARTOGRAPHY, 0).set(filledMap.copy());
        fixture.slot(ModuleSemantics.CARTOGRAPHY, 1).set(new ItemStack(Items.MAP));
        fixture.tick();
        var output = fixture.slot(ModuleSemantics.CARTOGRAPHY, 2);
        helper.assertTrue(output.getItem().is(Items.FILLED_MAP) && output.getItem().getCount() == 2,
                "Cartography clone should yield 2 filled maps");
        fixture.click(output, ContainerInput.QUICK_MOVE);

        // Scale map
        fixture.slot(ModuleSemantics.CARTOGRAPHY, 0).set(filledMap.copy());
        fixture.slot(ModuleSemantics.CARTOGRAPHY, 1).set(new ItemStack(Items.PAPER));
        fixture.tick();
        helper.assertTrue(output.getItem().is(Items.FILLED_MAP), "Cartography zoom should yield filled map");
        fixture.click(output, ContainerInput.PICKUP);
        ItemStack scaled = fixture.menu().getCarried().copy();
        fixture.menu().setCarried(ItemStack.EMPTY);
        var scaledData = MapItem.getSavedData(scaled, helper.getLevel());
        helper.assertTrue(scaledData != null && scaledData.scale == 1, "Scaled map should increase scale to 1");

        // Lock map
        fixture.slot(ModuleSemantics.CARTOGRAPHY, 0).set(filledMap.copy());
        fixture.slot(ModuleSemantics.CARTOGRAPHY, 1).set(new ItemStack(Items.GLASS_PANE, 2));
        fixture.tick();
        helper.assertTrue(output.getItem().is(Items.FILLED_MAP), "Cartography lock should yield filled map");
        fixture.click(output, ContainerInput.PICKUP);
        ItemStack locked = fixture.menu().getCarried().copy();
        fixture.menu().setCarried(ItemStack.EMPTY);
        var lockedData = MapItem.getSavedData(locked, helper.getLevel());
        helper.assertTrue(lockedData != null && lockedData.locked, "Locked map should be locked");

        fixture.reopen();
        helper.assertTrue(fixture.slot(ModuleSemantics.CARTOGRAPHY, 1).getItem().is(Items.GLASS_PANE)
                && fixture.slot(ModuleSemantics.CARTOGRAPHY, 1).getItem().getCount() == 1,
                "Cartography input must persist after reopening");
        fixture.close();
        helper.succeed();
    }
}
