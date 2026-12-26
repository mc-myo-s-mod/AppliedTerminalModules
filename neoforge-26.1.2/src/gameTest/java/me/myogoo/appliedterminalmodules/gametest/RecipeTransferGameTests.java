package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;

import appeng.api.config.PowerMultiplier;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.CraftingRecipeTransfer;
import me.myogoo.appliedterminalmodules.menu.ModuleSemantics;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class RecipeTransferGameTests {
    private RecipeTransferGameTests() {}

    static List<GameTestMod.TestRegistration> registrations() {
        return List.of(
                new GameTestMod.TestRegistration("recipe_transfer_fills_shaped_and_shapeless_recipes",
                        RecipeTransferGameTests::fillsShapedAndShapeless),
                new GameTestMod.TestRegistration("recipe_transfer_guards_invalid_and_preserves_on_full_inventory",
                        RecipeTransferGameTests::guardsInvalidAndFullInventory),
                new GameTestMod.TestRegistration("recipe_transfer_max_shares_power",
                        RecipeTransferGameTests::maxTransferSharesPowerAcrossIngredients),
                new GameTestMod.TestRegistration("recipe_transfer_max_balances_repeated_ingredients",
                        RecipeTransferGameTests::maxTransferBalancesRepeatedIngredientsAcrossFilledSlots)
        );
    }

    private static void fillsShapedAndShapeless(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.CRAFTING_MODULE.get());
        fixture.storage().add(Items.OAK_PLANKS, 6);
        fixture.player().getInventory().getNonEquipmentItems().set(0, new ItemStack(Items.OAK_PLANKS, 3));

        CraftingRecipeTransfer.transfer(fixture.player(), fixture.menu().containerId,
                Identifier.withDefaultNamespace("chest"));
        fixture.tick();

        var slots = fixture.slots(ModuleSemantics.CRAFTING);
        for (int i = 0; i < 9; i++) {
            if (i == 4) {
                helper.assertTrue(slots.get(i).getItem().isEmpty(), "Center slot of chest recipe must remain empty");
            } else {
                helper.assertTrue(slots.get(i).getItem().is(Items.OAK_PLANKS),
                        "Perimeter slot " + i + " should hold oak planks");
            }
        }
        helper.assertTrue(slots.get(9).getItem().is(Items.CHEST), "Output slot should preview chest");

        fixture.storage().add(Items.OAK_LOG, 1);
        CraftingRecipeTransfer.transfer(fixture.player(), fixture.menu().containerId,
                Identifier.withDefaultNamespace("oak_planks"));
        fixture.tick();
        helper.assertTrue(slots.get(0).getItem().is(Items.OAK_LOG),
                "Shapeless transfer should place oak log in grid");
        helper.assertTrue(slots.get(9).getItem().is(Items.OAK_PLANKS) && slots.get(9).getItem().getCount() == 4,
                "Output should switch to 4 oak planks");
        helper.assertTrue(fixture.storage().amount(Items.OAK_PLANKS) >= 8,
                "Displaced chest planks should return to ME storage");

        fixture.close();
        helper.succeed();
    }

    private static void maxTransferSharesPowerAcrossIngredients(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.CRAFTING_MODULE.get());
        fixture.host().setStoredPower(PowerMultiplier.CONFIG.multiply(5));
        fixture.storage().add(Items.COAL, 8);
        fixture.storage().add(Items.STICK, 8);
        var inventory = fixture.player().getInventory().getNonEquipmentItems();
        inventory.set(0, new ItemStack(Items.COAL, 1));

        CraftingRecipeTransfer.transfer(fixture.player(), fixture.menu().containerId,
                Identifier.withDefaultNamespace("torch"), true);
        fixture.tick();
        var grid = fixture.slots(ModuleSemantics.CRAFTING);
        helper.assertTrue(grid.get(0).getItem().is(Items.COAL) && grid.get(0).getItem().getCount() == 3
                        && grid.get(3).getItem().is(Items.STICK) && grid.get(3).getItem().getCount() == 3
                        && grid.get(9).getItem().is(Items.TORCH) && grid.get(9).getItem().getCount() == 4,
                "Five powered extractions plus one inventory item must fill three torch recipes");
        helper.assertTrue(fixture.storage().amount(Items.COAL) == 6 && fixture.storage().amount(Items.STICK) == 5
                        && inventory.stream().noneMatch(stack -> stack.is(Items.COAL)),
                "The module must reserve enough energy for sticks when coal is also in the inventory");
        fixture.close();
        helper.succeed();
    }

    private static void maxTransferBalancesRepeatedIngredientsAcrossFilledSlots(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.CRAFTING_MODULE.get());
        var inventory = fixture.player().getInventory().getNonEquipmentItems();
        var chest = Identifier.withDefaultNamespace("chest");
        fixture.storage().add(Items.OAK_PLANKS, 11);
        inventory.set(0, new ItemStack(Items.OAK_PLANKS, 6));

        CraftingRecipeTransfer.transfer(fixture.player(), fixture.menu().containerId, chest);
        fixture.tick();
        var grid = fixture.slots(ModuleSemantics.CRAFTING);
        for (int i = 0; i < 9; i++) {
            if (i != 4) {
                var stack = grid.get(i).getItem();
                helper.assertTrue(stack.is(Items.OAK_PLANKS) && stack.getCount() == 1,
                        "Normal transfer must place one plank in perimeter slot " + i);
            }
        }

        for (int attempt = 0; attempt < 2; attempt++) {
            CraftingRecipeTransfer.transfer(fixture.player(), fixture.menu().containerId, chest, true);
            fixture.tick();
            for (int i = 0; i < 9; i++) {
                var stack = grid.get(i).getItem();
                if (i == 4) {
                    helper.assertTrue(stack.isEmpty(), "Maximum transfer must leave the center empty");
                } else {
                    helper.assertTrue(stack.is(Items.OAK_PLANKS) && stack.getCount() == 2,
                            "Maximum transfer must leave two planks in perimeter slot " + i);
                }
            }
            var result = grid.get(9).getItem();
            helper.assertTrue(result.is(Items.CHEST) && result.getCount() == 1, "Expected one chest in the preview");
            int playerPlanks = inventory.stream().filter(stack -> stack.is(Items.OAK_PLANKS))
                    .mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(fixture.storage().amount(Items.OAK_PLANKS) + playerPlanks == 1,
                    "Seventeen planks must leave one spare after filling two complete chest recipes");
            helper.assertTrue(fixture.storage().amount(Items.CHEST) == 0
                            && inventory.stream().noneMatch(stack -> stack.is(Items.CHEST))
                            && fixture.menu().getCarried().isEmpty(),
                    "Maximum transfer must leave the result as a preview");
        }

        fixture.close();
        helper.succeed();
    }

    private static void guardsInvalidAndFullInventory(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.CRAFTING_MODULE.get());
        fixture.slot(ModuleSemantics.CRAFTING, 0).set(new ItemStack(Items.DIAMOND, 2));
        fixture.tick();

        // Special recipe is rejected
        CraftingRecipeTransfer.transfer(fixture.player(), fixture.menu().containerId,
                Identifier.withDefaultNamespace("armor_dye"));
        helper.assertTrue(fixture.slot(ModuleSemantics.CRAFTING, 0).getItem().is(Items.DIAMOND),
                "Special recipe transfer must leave grid untouched");

        // Stale container id is ignored
        CraftingRecipeTransfer.transfer(fixture.player(), fixture.menu().containerId + 99,
                Identifier.withDefaultNamespace("stick"));
        helper.assertTrue(fixture.slot(ModuleSemantics.CRAFTING, 0).getItem().is(Items.DIAMOND),
                "Stale containerId must leave grid untouched");

        // Full inventory + disconnected storage keeps displaced diamond safely in grid
        fixture.host().setConnected(false);
        for (int i = 0; i < fixture.player().getInventory().getNonEquipmentItems().size(); i++) {
            fixture.player().getInventory().getNonEquipmentItems().set(i, new ItemStack(Items.STONE));
        }
        CraftingRecipeTransfer.transfer(fixture.player(), fixture.menu().containerId,
                Identifier.withDefaultNamespace("stick"));
        helper.assertTrue(fixture.slot(ModuleSemantics.CRAFTING, 0).getItem().is(Items.DIAMOND)
                        && fixture.slot(ModuleSemantics.CRAFTING, 0).getItem().getCount() == 2,
                "Disconnected storage + full inventory must not drop displaced diamonds");

        fixture.removeCard(ModItems.CRAFTING_MODULE.get());
        CraftingRecipeTransfer.transfer(fixture.player(), fixture.menu().containerId,
                Identifier.withDefaultNamespace("chest"));
        fixture.close();
        helper.succeed();
    }
}
