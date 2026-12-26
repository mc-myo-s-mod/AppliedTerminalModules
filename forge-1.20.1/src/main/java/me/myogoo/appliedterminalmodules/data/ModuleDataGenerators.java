package me.myogoo.appliedterminalmodules.data;

import java.util.function.Consumer;

import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import me.myogoo.appliedterminalmodules.init.ModItems;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.crafting.ConditionalRecipe;
import net.minecraftforge.common.crafting.conditions.AndCondition;
import net.minecraftforge.common.crafting.conditions.ModLoadedCondition;
import net.minecraftforge.common.crafting.conditions.NotCondition;
import net.minecraftforge.data.event.GatherDataEvent;

public final class ModuleDataGenerators {
    private ModuleDataGenerators() {}

    public static void gatherData(GatherDataEvent event) {
        event.getGenerator().addProvider(event.includeServer(),
                new Recipes(event.getGenerator().getPackOutput()));
    }

    private static final class Recipes extends RecipeProvider {
        private Recipes(PackOutput output) {
            super(output);
        }

        @Override
        protected void buildRecipes(Consumer<FinishedRecipe> output) {
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.EQUIPMENT_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.IRON_CHESTPLATE).requires(Items.SHIELD)
                    .requires(AEItems.LOGIC_PROCESSOR)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, id("equipment_module"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.CRAFTING_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.CRAFTING_TABLE)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, id("crafting_module"));
            ConditionalRecipe.builder()
                    .addCondition(new AndCondition(
                            new ModLoadedCondition("curios"),
                            new NotCondition(new ModLoadedCondition("accessories_compat_layer"))))
                    .addRecipe(consumer -> ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.CURIOS_MODULE.get())
                            .requires(AEItems.ADVANCED_CARD).requires(Items.ENDER_PEARL)
                            .requires(AEItems.LOGIC_PROCESSOR)
                            .unlockedBy("has_advanced_card", has(AEItems.ADVANCED_CARD))
                            .save(consumer, id("curios_module")))
                    .generateAdvancement()
                    .build(output, id("curios_module"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.STONECUTTING_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.STONECUTTER)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, id("stonecutting_module"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.ANVIL_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.ANVIL)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, id("anvil_module"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.CHARGING_MODULE.get())
                    .requires(AEItems.ADVANCED_CARD).requires(AEBlocks.CHARGER)
                    .requires(AEItems.ENGINEERING_PROCESSOR)
                    .unlockedBy("has_advanced_card", has(AEItems.ADVANCED_CARD))
                    .save(output, id("charging_module"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.SMITHING_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.SMITHING_TABLE)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, id("smithing_module"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.GRINDSTONE_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.GRINDSTONE)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, id("grindstone_module"));
            ConditionalRecipe.builder()
                    .addCondition(new ModLoadedCondition("accessories"))
                    .addRecipe(consumer -> ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.ACCESSORIES_MODULE.get())
                            .requires(AEItems.ADVANCED_CARD).requires(Items.ENDER_PEARL)
                            .requires(AEItems.CALCULATION_PROCESSOR)
                            .unlockedBy("has_advanced_card", has(AEItems.ADVANCED_CARD))
                            .save(consumer, id("accessories_module")))
                    .generateAdvancement()
                    .build(output, id("accessories_module"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.RESTOCK_MODULE.get())
                    .requires(AEItems.ADVANCED_CARD).requires(Items.HOPPER)
                    .requires(AEItems.CALCULATION_PROCESSOR)
                    .unlockedBy("has_advanced_card", has(AEItems.ADVANCED_CARD))
                    .save(output, id("restock_module"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.LOOM_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.LOOM)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, id("loom_module"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.CARTOGRAPHY_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.CARTOGRAPHY_TABLE)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, id("cartography_module"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.ENDER_CHEST_MODULE.get())
                    .requires(AEItems.ADVANCED_CARD).requires(Items.ENDER_CHEST)
                    .unlockedBy("has_advanced_card", has(AEItems.ADVANCED_CARD))
                    .save(output, id("ender_chest_module"));
            ConditionalRecipe.builder()
                    .addCondition(new ModLoadedCondition("enderchests"))
                    .addRecipe(consumer -> ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.ENDER_CHESTS_MODULE.get())
                            .requires(ModItems.ENDER_CHEST_MODULE.get()).requires(AEItems.LOGIC_PROCESSOR)
                            .unlockedBy("has_ender_chest_module", has(ModItems.ENDER_CHEST_MODULE.get()))
                            .save(consumer, id("ender_chests_module")))
                    .generateAdvancement()
                    .build(output, id("ender_chests_module"));
            ConditionalRecipe.builder()
                    .addCondition(new ModLoadedCondition("enderstorage"))
                    .addRecipe(consumer -> ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.ENDER_STORAGE_MODULE.get())
                            .requires(ModItems.ENDER_CHEST_MODULE.get()).requires(AEItems.CALCULATION_PROCESSOR)
                            .unlockedBy("has_ender_chest_module", has(ModItems.ENDER_CHEST_MODULE.get()))
                            .save(consumer, id("ender_storage_module")))
                    .generateAdvancement()
                    .build(output, id("ender_storage_module"));
            ConditionalRecipe.builder()
                    .addCondition(new ModLoadedCondition("dimstorage"))
                    .addRecipe(consumer -> ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.DIM_STORAGE_MODULE.get())
                            .requires(ModItems.ENDER_CHEST_MODULE.get()).requires(AEItems.ENGINEERING_PROCESSOR)
                            .unlockedBy("has_ender_chest_module", has(ModItems.ENDER_CHEST_MODULE.get()))
                            .save(consumer, id("dim_storage_module")))
                    .generateAdvancement()
                    .build(output, id("dim_storage_module"));
        }

        private static ResourceLocation id(String path) {
            return ResourceLocation.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, path);
        }
    }
}
