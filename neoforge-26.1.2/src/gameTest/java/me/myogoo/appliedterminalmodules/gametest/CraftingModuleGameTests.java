package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;

import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.ModuleSemantics;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class CraftingModuleGameTests {
    private CraftingModuleGameTests() {}

    static List<GameTestMod.TestRegistration> registrations() {
        return List.of(
                new GameTestMod.TestRegistration("crafting_module_crafts_and_shift_crafts",
                        CraftingModuleGameTests::craftsAndShiftCrafts),
                new GameTestMod.TestRegistration("crafting_module_persists_inputs_and_remainders",
                        CraftingModuleGameTests::persistsInputsAndRemainders)
        );
    }

    private static void craftsAndShiftCrafts(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.CRAFTING_MODULE.get());
        fixture.slot(ModuleSemantics.CRAFTING, 0).set(new ItemStack(Items.OAK_PLANKS, 4));
        fixture.slot(ModuleSemantics.CRAFTING, 3).set(new ItemStack(Items.OAK_PLANKS, 4));
        fixture.tick();

        var output = fixture.slot(ModuleSemantics.CRAFTING, 9);
        helper.assertTrue(output.getItem().is(Items.STICK) && output.getItem().getCount() == 4,
                "Expected 4 sticks in crafting output");

        fixture.click(output, ContainerInput.PICKUP);
        helper.assertTrue(fixture.menu().getCarried().is(Items.STICK)
                && fixture.menu().getCarried().getCount() == 4, "Single craft should pick up 4 sticks");
        fixture.menu().setCarried(ItemStack.EMPTY);

        fixture.click(output, ContainerInput.QUICK_MOVE);
        int sticks = fixture.player().getInventory().getNonEquipmentItems().stream()
                .filter(s -> s.is(Items.STICK)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(sticks == 4 && fixture.slot(ModuleSemantics.CRAFTING, 0).getItem().getCount() == 2,
                "Shift craft should craft 1 batch (4 sticks) leaving 2 planks, got " + sticks);
        fixture.click(output, ContainerInput.QUICK_MOVE);
        fixture.click(output, ContainerInput.QUICK_MOVE);
        sticks = fixture.player().getInventory().getNonEquipmentItems().stream()
                .filter(s -> s.is(Items.STICK)).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(sticks == 12, "Additional shift crafts should craft remaining batches into inventory (got " + sticks + ")");
        helper.assertTrue(fixture.slot(ModuleSemantics.CRAFTING, 0).getItem().isEmpty(),
                "Inputs should be exhausted after shift crafts");
        fixture.close();
        helper.succeed();
    }

    private static void persistsInputsAndRemainders(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.CRAFTING_MODULE.get());
        fixture.slot(ModuleSemantics.CRAFTING, 0).set(new ItemStack(Items.MILK_BUCKET));
        fixture.slot(ModuleSemantics.CRAFTING, 1).set(new ItemStack(Items.MILK_BUCKET));
        fixture.slot(ModuleSemantics.CRAFTING, 2).set(new ItemStack(Items.MILK_BUCKET));
        fixture.slot(ModuleSemantics.CRAFTING, 3).set(new ItemStack(Items.SUGAR));
        fixture.slot(ModuleSemantics.CRAFTING, 4).set(new ItemStack(Items.EGG));
        fixture.slot(ModuleSemantics.CRAFTING, 5).set(new ItemStack(Items.SUGAR));
        fixture.slot(ModuleSemantics.CRAFTING, 6).set(new ItemStack(Items.WHEAT));
        fixture.slot(ModuleSemantics.CRAFTING, 7).set(new ItemStack(Items.WHEAT));
        fixture.slot(ModuleSemantics.CRAFTING, 8).set(new ItemStack(Items.WHEAT));
        fixture.tick();

        var output = fixture.slot(ModuleSemantics.CRAFTING, 9);
        helper.assertTrue(output.getItem().is(Items.CAKE), "Expected cake output");
        helper.assertTrue(!fixture.menu().canTakeItemForPickAll(new ItemStack(Items.CAKE), output),
                "Pick-all must be blocked on crafting output");
        fixture.click(output, ContainerInput.QUICK_MOVE);
        helper.assertTrue(fixture.slot(ModuleSemantics.CRAFTING, 0).getItem().is(Items.BUCKET),
                "Cake recipe should leave empty bucket remainder in matrix");

        fixture.reopen();
        helper.assertTrue(fixture.slot(ModuleSemantics.CRAFTING, 0).getItem().is(Items.BUCKET)
                && fixture.slot(ModuleSemantics.CRAFTING, 2).getItem().is(Items.BUCKET),
                "Crafting remainders must persist after reopening");
        ItemStack card = fixture.removeCard(ModItems.CRAFTING_MODULE.get());
        fixture.installCard(card);
        helper.assertTrue(fixture.slot(ModuleSemantics.CRAFTING, 1).getItem().is(Items.BUCKET),
                "Crafting remainders must stay on the removed card");
        fixture.close();
        helper.succeed();
    }
}
