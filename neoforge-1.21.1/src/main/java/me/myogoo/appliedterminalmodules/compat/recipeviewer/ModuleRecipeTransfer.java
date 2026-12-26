package me.myogoo.appliedterminalmodules.compat.recipeviewer;

import java.util.function.Predicate;

import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.menu.CraftingRecipeTransfer;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import me.myogoo.myotus.api.client.ITerminalModuleRecipeTransfer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.jetbrains.annotations.Nullable;

/** Myotus routes explicit module transfers. ATM validates and sends the requested fill mode. */
public record ModuleRecipeTransfer(Predicate<RecipeHolder<?>> accepts) implements ITerminalModuleRecipeTransfer {
    public static ModuleRecipeTransfer crafting() {
        return new ModuleRecipeTransfer(ModuleRecipeTransfer::supportsCrafting);
    }

    public static ModuleRecipeTransfer workstation(WorkstationKind kind) {
        return new ModuleRecipeTransfer(recipe -> CraftingRecipeTransfer.workstationKind(recipe) == kind);
    }

    private static boolean supportsCrafting(RecipeHolder<?> recipe) {
        return recipe.value() instanceof CraftingRecipe crafting
                && (crafting instanceof ShapedRecipe || crafting instanceof ShapelessRecipe)
                && crafting.canCraftInDimensions(3, 3) && crafting.getIngredients().size() <= 9;
    }

    @Override
    public boolean supports(MEStorageMenu menu, RecipeHolder<?> recipe) {
        return accepts.test(recipe);
    }

    @Override
    public @Nullable Component getError(MEStorageMenu menu, RecipeHolder<?> recipe) {
        return CraftingModuleTransfer.check(menu, recipe).error();
    }

    @Override
    public boolean transfer(MEStorageMenu menu, RecipeHolder<?> recipe, boolean maxTransfer) {
        return CraftingModuleTransfer.send(menu, recipe, maxTransfer);
    }
}
