package me.myogoo.appliedterminalmodules.gametest;

import java.util.List;

import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.ModuleSemantics;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import me.myogoo.appliedterminalmodules.menu.WorkstationModuleProvider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.TagValueOutput;

final class WorkstationModuleGameTests {
    private WorkstationModuleGameTests() {}

    static List<GameTestMod.TestRegistration> registrations() {
        return List.of(
                new GameTestMod.TestRegistration("workstation_stonecutting_selects_crafts_and_persists",
                        WorkstationModuleGameTests::stonecutting),
                new GameTestMod.TestRegistration("workstation_anvil_renames_charges_xp_and_persists",
                        WorkstationModuleGameTests::anvil),
                new GameTestMod.TestRegistration("workstation_smithing_upgrades_and_persists",
                        WorkstationModuleGameTests::smithing),
                new GameTestMod.TestRegistration("workstation_grindstone_disenchants_and_spawns_xp",
                        WorkstationModuleGameTests::grindstone),
                new GameTestMod.TestRegistration("workstation_actions_reject_stale_and_client_state",
                        WorkstationModuleGameTests::rejectsStaleAndClientState)
        );
    }

    private static void stonecutting(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper);
        var input = fixture.slot(ModuleSemantics.STONECUTTING, 0);
        var initialOutput = fixture.slot(ModuleSemantics.STONECUTTING, 1);
        input.set(ItemStack.EMPTY);
        initialOutput.set(ItemStack.EMPTY);
        helper.assertTrue(!input.isActive() && !initialOutput.isActive()
                && input.getItem().isEmpty() && initialOutput.getItem().isEmpty(),
                "Inactive slots should accept and expose empty synchronization");
        fixture.installCard(ModItems.STONECUTTING_MODULE.get());
        helper.assertTrue(fixture.slot(ModuleSemantics.STONECUTTING, 0) == input
                && fixture.slot(ModuleSemantics.STONECUTTING, 1) == initialOutput && input.isActive(),
                "Installing after empty synchronization keeps the original native slot indices");
        input.set(new ItemStack(Items.STONE, 4));
        fixture.tick();

        var recipeId = Identifier.withDefaultNamespace("stone_bricks_from_stone_stonecutting");
        helper.assertTrue(WorkstationModuleProvider.selectRecipe(fixture.menu(), recipeId),
                "Expected stone bricks stonecutting recipe to be selectable");
        fixture.tick();

        var output = fixture.slot(ModuleSemantics.STONECUTTING, 1);
        helper.assertTrue(output.getItem().is(Items.STONE_BRICKS),
                "Stonecutter output should be stone bricks, got " + output.getItem());
        fixture.click(output, ContainerInput.PICKUP);
        helper.assertTrue(fixture.menu().getCarried().is(Items.STONE_BRICKS), "Should pick up stone bricks");
        fixture.menu().setCarried(ItemStack.EMPTY);

        fixture.reopen();
        helper.assertTrue(fixture.slot(ModuleSemantics.STONECUTTING, 0).getItem().getCount() == 3,
                "Stonecutting inputs must persist after reopening");
        ItemStack card = fixture.removeCard(ModItems.STONECUTTING_MODULE.get());
        fixture.installCard(card);
        helper.assertTrue(fixture.slot(ModuleSemantics.STONECUTTING, 0).getItem().getCount() == 3,
                "Stonecutting inputs must stay on the removed card");
        fixture.close();
        helper.succeed();
    }

    private static void anvil(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.ANVIL_MODULE.get());
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(10);
        fixture.slot(ModuleSemantics.ANVIL, 0).set(sword);
        fixture.tick();

        helper.assertTrue(WorkstationModuleProvider.rename(fixture.menu(), "Skyblade"),
                "Anvil rename should succeed");
        fixture.tick();
        int cost = WorkstationModuleProvider.anvilCost(fixture.menu());
        helper.assertTrue(cost > 0, "Anvil cost should be positive");
        var output = fixture.slot(ModuleSemantics.ANVIL, 2);
        helper.assertTrue(output.getItem().is(Items.IRON_SWORD), "Expected renamed iron sword preview");
        helper.assertTrue(!output.mayPickup(fixture.player()), "Survival player without XP cannot take anvil output");

        fixture.player().giveExperienceLevels(cost + 1);
        fixture.click(output, ContainerInput.QUICK_MOVE);
        var crafted = fixture.player().getInventory().getNonEquipmentItems().stream()
                .filter(s -> s.is(Items.IRON_SWORD)).findFirst().orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.has(DataComponents.CUSTOM_NAME)
                && "Skyblade".equals(crafted.getHoverName().getString()), "Taken sword should keep renamed title");
        helper.assertTrue(fixture.player().experienceLevel == 1, "Anvil craft should consume XP levels");

        fixture.slot(ModuleSemantics.ANVIL, 0).set(new ItemStack(Items.IRON_INGOT));
        fixture.reopen();
        helper.assertTrue(fixture.slot(ModuleSemantics.ANVIL, 0).getItem().is(Items.IRON_INGOT),
                "Anvil input must persist after reopening");
        fixture.close();
        helper.succeed();
    }

    private static void smithing(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.SMITHING_MODULE.get());
        fixture.slot(ModuleSemantics.SMITHING, 0).set(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, 2));
        fixture.slot(ModuleSemantics.SMITHING, 1).set(new ItemStack(Items.DIAMOND_CHESTPLATE));
        fixture.slot(ModuleSemantics.SMITHING, 2).set(new ItemStack(Items.NETHERITE_INGOT, 2));
        fixture.tick();

        var output = fixture.slot(ModuleSemantics.SMITHING, 3);
        helper.assertTrue(output.getItem().is(Items.NETHERITE_CHESTPLATE),
                "Smithing output should be netherite chestplate");
        fixture.click(output, ContainerInput.QUICK_MOVE);
        boolean hasNetherite = fixture.player().getInventory().getNonEquipmentItems().stream()
                .anyMatch(s -> s.is(Items.NETHERITE_CHESTPLATE));
        helper.assertTrue(hasNetherite, "Player should receive upgraded netherite chestplate");

        fixture.reopen();
        helper.assertTrue(fixture.slot(ModuleSemantics.SMITHING, 0).getItem().getCount() == 1
                && fixture.slot(ModuleSemantics.SMITHING, 2).getItem().getCount() == 1,
                "Smithing inputs must persist after reopening");
        fixture.close();
        helper.succeed();
    }

    private static void grindstone(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.GRINDSTONE_MODULE.get());
        var enchants = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        ItemStack enchanted = new ItemStack(Items.IRON_SWORD);
        enchanted.enchant(enchants.getOrThrow(Enchantments.SHARPNESS), 3);

        fixture.slot(ModuleSemantics.GRINDSTONE, 0).set(enchanted);
        fixture.tick();
        var output = fixture.slot(ModuleSemantics.GRINDSTONE, 2);
        helper.assertTrue(output.getItem().is(Items.IRON_SWORD) && !output.getItem().isEnchanted(),
                "Grindstone should strip non-curse enchantments");

        int orbsBefore = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class,
                fixture.player().getBoundingBox().inflate(8.0)).size();
        fixture.click(output, ContainerInput.QUICK_MOVE);
        var orbsAfter = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class,
                fixture.player().getBoundingBox().inflate(8.0));
        helper.assertTrue(orbsAfter.size() > orbsBefore, "Grindstone disenchantment should spawn XP orb(s)");
        int totalXp = 0;
        for (var orb : orbsAfter) {
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                    fixture.player().registryAccess());
            orb.saveWithoutId(out);
            CompoundTag tag = out.buildResult();
            totalXp += tag.getIntOr("Value", tag.getIntOr("Count", 1));
        }
        helper.assertTrue(totalXp > 0, "Spawned XP orbs should carry positive XP");
        fixture.close();
        helper.succeed();
    }

    private static void rejectsStaleAndClientState(GameTestHelper helper) {
        var fixture = TestTerminals.open(helper, ModItems.STONECUTTING_MODULE.get(), ModItems.ANVIL_MODULE.get());
        fixture.slot(ModuleSemantics.STONECUTTING, 0).set(new ItemStack(Items.STONE));
        fixture.slot(ModuleSemantics.ANVIL, 0).set(new ItemStack(Items.IRON_SWORD));
        fixture.tick();

        Identifier recipe = Identifier.withDefaultNamespace("stone_bricks_from_stone_stonecutting");
        WorkstationModuleProvider.applyClientState(fixture.menu(), recipe, 100);
        helper.assertTrue(WorkstationModuleProvider.selectedRecipe(fixture.menu()) == null,
                "Server must ignore client state sync helper");
        helper.assertTrue(WorkstationModuleProvider.anvilCost(fixture.menu()) == 0,
                "Server anvil cost must remain authoritative");

        fixture.removeCard(ModItems.STONECUTTING_MODULE.get());
        helper.assertTrue(!WorkstationModuleProvider.selectRecipe(fixture.menu(), recipe),
                "Removed stonecutting card must reject recipe selection");

        fixture.close();
        helper.assertTrue(!WorkstationModuleProvider.rename(fixture.menu(), "ClosedRename"),
                "Closed menu must reject anvil rename");
        helper.succeed();
    }
}
