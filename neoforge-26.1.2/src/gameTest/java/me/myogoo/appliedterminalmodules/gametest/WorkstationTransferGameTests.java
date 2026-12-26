package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;

import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.CraftingRecipeTransfer;
import me.myogoo.appliedterminalmodules.menu.ModuleSemantics;
import me.myogoo.appliedterminalmodules.menu.WorkstationModuleProvider;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class WorkstationTransferGameTests {
    private WorkstationTransferGameTests() {}

    static List<GameTestMod.TestRegistration> registrations() {
        return List.of(
                new GameTestMod.TestRegistration("workstation_transfer_fills_stonecutter_and_selects",
                        WorkstationTransferGameTests::stonecutterTransfer),
                new GameTestMod.TestRegistration("workstation_transfer_fills_smithing_and_guards_invalid",
                        WorkstationTransferGameTests::smithingTransferAndGuards),
                new GameTestMod.TestRegistration("workstation_transfer_max_tops_up_stonecutting_input",
                        WorkstationTransferGameTests::maxStonecuttingTopsUpToTheInputStackLimit),
                new GameTestMod.TestRegistration("workstation_transfer_max_respects_non_stackable_smithing_base",
                        WorkstationTransferGameTests::maxSmithingIsLimitedByTheNonStackableBase)
        );
    }

    private static void stonecutterTransfer(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.STONECUTTING_MODULE.get());
        fixture.storage().add(Items.STONE, 4);

        Identifier stoneBricks = Identifier.withDefaultNamespace("stone_bricks_from_stone_stonecutting");
        CraftingRecipeTransfer.transferWorkstation(fixture.player(), fixture.menu().containerId, stoneBricks);
        fixture.tick();

        assertStack(helper, fixture.slot(ModuleSemantics.STONECUTTING, 0).getItem(), Items.STONE, 1);
        helper.assertTrue(fixture.storage().amount(Items.STONE) == 3,
                "Normal stonecutting transfer must use one stone");
        helper.assertTrue(stoneBricks.equals(WorkstationModuleProvider.selectedRecipe(fixture.menu())),
                "Stonecutter transfer should select target recipe");
        helper.assertTrue(fixture.slot(ModuleSemantics.STONECUTTING, 1).getItem().is(Items.STONE_BRICKS),
                "Stonecutter output should preview stone bricks");

        Identifier chiseled = Identifier.withDefaultNamespace("chiseled_stone_bricks_from_stone_stonecutting");
        CraftingRecipeTransfer.transferWorkstation(fixture.player(), fixture.menu().containerId, chiseled);
        fixture.tick();
        helper.assertTrue(chiseled.equals(WorkstationModuleProvider.selectedRecipe(fixture.menu())),
                "Second stonecutter transfer should switch selected recipe");
        helper.assertTrue(fixture.slot(ModuleSemantics.STONECUTTING, 1).getItem().is(Items.CHISELED_STONE_BRICKS),
                "Stonecutter output should update to chiseled stone bricks");

        fixture.close();
        helper.succeed();
    }

    private static void maxStonecuttingTopsUpToTheInputStackLimit(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.STONECUTTING_MODULE.get());
        var input = fixture.slot(ModuleSemantics.STONECUTTING, 0);
        input.set(new ItemStack(Items.STONE, 60));
        fixture.storage().add(Items.STONE, 10);
        fixture.tick();

        var recipe = Identifier.withDefaultNamespace("stone_slab_from_stone_stonecutting");
        CraftingRecipeTransfer.transferWorkstation(fixture.player(), fixture.menu().containerId, recipe, true);
        fixture.tick();

        assertStack(helper, input.getItem(), Items.STONE, 64);
        assertStack(helper, fixture.slot(ModuleSemantics.STONECUTTING, 1).getItem(), Items.STONE_SLAB, 2);
        helper.assertTrue(recipe.equals(WorkstationModuleProvider.selectedRecipe(fixture.menu())),
                "Maximum transfer must select the requested stonecutting recipe");
        helper.assertTrue(fixture.storage().amount(Items.STONE) == 6
                        && fixture.storage().amount(Items.STONE_SLAB) == 0
                        && fixture.player().getInventory().getNonEquipmentItems().stream()
                                .noneMatch(stack -> stack.is(Items.STONE_SLAB))
                        && fixture.menu().getCarried().isEmpty(),
                "The extra stone must remain in storage and the slabs must remain a preview");
        fixture.close();
        helper.succeed();
    }

    private static void maxSmithingIsLimitedByTheNonStackableBase(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.SMITHING_MODULE.get());
        fixture.storage().add(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 4);
        fixture.storage().add(Items.DIAMOND_CHESTPLATE, 2);
        fixture.storage().add(Items.NETHERITE_INGOT, 4);

        var recipe = Identifier.withDefaultNamespace("netherite_chestplate_smithing");
        CraftingRecipeTransfer.transferWorkstation(fixture.player(), fixture.menu().containerId, recipe, true);
        fixture.tick();

        var slots = fixture.slots(ModuleSemantics.SMITHING);
        assertStack(helper, slots.get(0).getItem(), Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 1);
        assertStack(helper, slots.get(1).getItem(), Items.DIAMOND_CHESTPLATE, 1);
        assertStack(helper, slots.get(2).getItem(), Items.NETHERITE_INGOT, 1);
        assertStack(helper, slots.get(3).getItem(), Items.NETHERITE_CHESTPLATE, 1);
        helper.assertTrue(fixture.storage().amount(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE) == 3
                        && fixture.storage().amount(Items.DIAMOND_CHESTPLATE) == 1
                        && fixture.storage().amount(Items.NETHERITE_INGOT) == 3
                        && fixture.storage().amount(Items.NETHERITE_CHESTPLATE) == 0
                        && fixture.player().getInventory().getNonEquipmentItems().stream()
                                .noneMatch(stack -> stack.is(Items.NETHERITE_CHESTPLATE))
                        && fixture.menu().getCarried().isEmpty(),
                "The base limits all three slots to one set and transfer leaves the output as a preview");
        fixture.close();
        helper.succeed();
    }

    private static void assertStack(GameTestHelper helper, ItemStack stack, Item item, int count) {
        helper.assertTrue(stack.is(item) && stack.getCount() == count, "Expected " + count + " " + item + ", got " + stack);
    }

    private static void smithingTransferAndGuards(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.SMITHING_MODULE.get());
        fixture.storage().add(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 1);
        fixture.storage().add(Items.DIAMOND_CHESTPLATE, 1);
        fixture.storage().add(Items.NETHERITE_INGOT, 1);

        Identifier smithingId = Identifier.withDefaultNamespace("netherite_chestplate_smithing");
        CraftingRecipeTransfer.transferWorkstation(fixture.player(), fixture.menu().containerId, smithingId);
        fixture.tick();

        helper.assertTrue(fixture.slot(ModuleSemantics.SMITHING, 0).getItem().is(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
                "Slot 0 should contain netherite upgrade template");
        helper.assertTrue(fixture.slot(ModuleSemantics.SMITHING, 1).getItem().is(Items.DIAMOND_CHESTPLATE),
                "Slot 1 should contain diamond chestplate");
        helper.assertTrue(fixture.slot(ModuleSemantics.SMITHING, 2).getItem().is(Items.NETHERITE_INGOT),
                "Slot 2 should contain netherite ingot");
        helper.assertTrue(fixture.slot(ModuleSemantics.SMITHING, 3).getItem().is(Items.NETHERITE_CHESTPLATE),
                "Slot 3 should preview netherite chestplate");

        fixture.removeCard(ModItems.SMITHING_MODULE.get());
        CraftingRecipeTransfer.transferWorkstation(fixture.player(), fixture.menu().containerId, smithingId);
        helper.assertTrue(fixture.slot(ModuleSemantics.SMITHING, 3).getItem().isEmpty(),
                "Removed smithing card must not retain preview or accept transfer");

        fixture.close();
        helper.succeed();
    }
}
