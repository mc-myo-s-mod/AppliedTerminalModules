package me.myogoo.appliedterminalmodules.data;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import me.myogoo.appliedterminalmodules.init.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.conditions.AndCondition;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import org.jetbrains.annotations.NotNull;

public final class ModuleDataGenerators {
    private ModuleDataGenerators() {}

    public static void gatherData(GatherDataEvent.Server event) {
        var pack = event.getGenerator().getVanillaPack(true);
        pack.addProvider(output -> new Recipes.Runner(output, event.getLookupProvider()));
    }

    private static final class Recipes extends RecipeProvider {
        private Recipes(HolderLookup.Provider registries, RecipeOutput output) {
            super(registries, output);
        }

        @Override
        protected void buildRecipes() {
            shapeless(RecipeCategory.MISC, ModItems.EQUIPMENT_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.IRON_CHESTPLATE).requires(Items.SHIELD)
                    .requires(AEItems.LOGIC_PROCESSOR)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, key("equipment_module"));
            shapeless(RecipeCategory.MISC, ModItems.CRAFTING_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.CRAFTING_TABLE)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, key("crafting_module"));
            shapeless(RecipeCategory.MISC, ModItems.CURIOS_MODULE.get())
                    .requires(AEItems.ADVANCED_CARD).requires(Items.ENDER_PEARL)
                    .requires(AEItems.LOGIC_PROCESSOR)
                    .unlockedBy("has_advanced_card", has(AEItems.ADVANCED_CARD))
                    .save(output.withConditions(new AndCondition(List.of(
                            new ModLoadedCondition("curios"),
                            new NotCondition(new ModLoadedCondition("accessories_compat_layer"))))), key("curios_module"));
            shapeless(RecipeCategory.MISC, ModItems.STONECUTTING_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.STONECUTTER)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, key("stonecutting_module"));
            shapeless(RecipeCategory.MISC, ModItems.ANVIL_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.ANVIL)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, key("anvil_module"));
            shapeless(RecipeCategory.MISC, ModItems.CHARGING_MODULE.get())
                    .requires(AEItems.ADVANCED_CARD).requires(AEBlocks.CHARGER)
                    .requires(AEItems.ENGINEERING_PROCESSOR)
                    .unlockedBy("has_advanced_card", has(AEItems.ADVANCED_CARD))
                    .save(output, key("charging_module"));
            shapeless(RecipeCategory.MISC, ModItems.SMITHING_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.SMITHING_TABLE)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, key("smithing_module"));
            shapeless(RecipeCategory.MISC, ModItems.GRINDSTONE_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.GRINDSTONE)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, key("grindstone_module"));
            shapeless(RecipeCategory.MISC, ModItems.ACCESSORIES_MODULE.get())
                    .requires(AEItems.ADVANCED_CARD).requires(Items.ENDER_PEARL)
                    .requires(AEItems.CALCULATION_PROCESSOR)
                    .unlockedBy("has_advanced_card", has(AEItems.ADVANCED_CARD))
                    .save(output.withConditions(new ModLoadedCondition("accessories")), key("accessories_module"));
            shapeless(RecipeCategory.MISC, ModItems.RESTOCK_MODULE.get())
                    .requires(AEItems.ADVANCED_CARD).requires(Items.HOPPER)
                    .requires(AEItems.CALCULATION_PROCESSOR)
                    .unlockedBy("has_advanced_card", has(AEItems.ADVANCED_CARD))
                    .save(output, key("restock_module"));
            shapeless(RecipeCategory.MISC, ModItems.LOOM_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.LOOM)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, key("loom_module"));
            shapeless(RecipeCategory.MISC, ModItems.CARTOGRAPHY_MODULE.get())
                    .requires(AEItems.BASIC_CARD).requires(Items.CARTOGRAPHY_TABLE)
                    .unlockedBy("has_basic_card", has(AEItems.BASIC_CARD))
                    .save(output, key("cartography_module"));
            shapeless(RecipeCategory.MISC, ModItems.ENDER_CHEST_MODULE.get())
                    .requires(AEItems.ADVANCED_CARD).requires(Items.ENDER_CHEST)
                    .unlockedBy("has_advanced_card", has(AEItems.ADVANCED_CARD))
                    .save(output, key("ender_chest_module"));
            shapeless(RecipeCategory.MISC, ModItems.ENDER_STORAGE_MODULE.get())
                    .requires(ModItems.ENDER_CHEST_MODULE.get()).requires(AEItems.CALCULATION_PROCESSOR)
                    .unlockedBy("has_ender_chest_module", has(ModItems.ENDER_CHEST_MODULE.get()))
                    .save(output.withConditions(new ModLoadedCondition("enderstorage")), key("ender_storage_module"));
            shapeless(RecipeCategory.MISC, ModItems.DIM_STORAGE_MODULE.get())
                    .requires(ModItems.ENDER_CHEST_MODULE.get()).requires(AEItems.ENGINEERING_PROCESSOR)
                    .unlockedBy("has_ender_chest_module", has(ModItems.ENDER_CHEST_MODULE.get()))
                    .save(output.withConditions(new ModLoadedCondition("dimstorage")), key("dim_storage_module"));
        }

        private static ResourceKey<Recipe<?>> key(String path) {
            return ResourceKey.create(Registries.RECIPE,
                    Identifier.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, path));
        }

        private static final class Runner extends RecipeProvider.Runner {
            private Runner(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
                super(output, registries);
            }

            @Override
            protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
                return new Recipes(registries, output);
            }

            @Override
            public @NotNull String getName() {
                return "Applied Terminal Modules Recipes";
            }
        }
    }
}
