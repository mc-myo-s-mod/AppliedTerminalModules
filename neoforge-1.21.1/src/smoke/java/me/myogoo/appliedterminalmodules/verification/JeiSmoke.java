package me.myogoo.appliedterminalmodules.verification;

import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;

@JeiPlugin
public final class JeiSmoke implements IModPlugin {
    private static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, "smoke");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime value) { runtime = value; }

    @Override
    public void onRuntimeUnavailable() { runtime = null; }

    public static boolean ready() { return runtime != null; }

    public static void check(MEStorageMenu menu, RecipeHolder<?> recipe, boolean active,
            boolean canTransfer, int missing, boolean maxTransfer) {
        var error = switch (recipe.value()) {
            case CraftingRecipe crafting -> preview(menu, RecipeTypes.CRAFTING,
                    new RecipeHolder<>(recipe.id(), crafting), maxTransfer);
            case StonecutterRecipe stone -> preview(menu, RecipeTypes.STONECUTTING,
                    new RecipeHolder<>(recipe.id(), stone), maxTransfer);
            case SmithingRecipe smithing -> preview(menu, RecipeTypes.SMITHING,
                    new RecipeHolder<>(recipe.id(), smithing), maxTransfer);
            default -> throw new IllegalArgumentException("Unsupported JEI recipe: " + recipe.id());
        };
        var expected = !active ? IRecipeTransferError.Type.INTERNAL
                : !canTransfer ? IRecipeTransferError.Type.USER_FACING
                : missing > 0 ? IRecipeTransferError.Type.COSMETIC : null;
        var actual = error == null ? null : error.getType();
        if (actual != expected) {
            throw new IllegalStateException("Registered JEI handler for " + recipe.id() + ": expected " + expected
                    + ", got " + actual);
        }
        if (canTransfer && missing > 0 && error.getMissingCountHint() != missing) {
            throw new IllegalStateException("JEI missing-count hint changed for " + recipe.id());
        }
    }

    private static <R> IRecipeTransferError preview(MEStorageMenu menu, RecipeType<R> type, R recipe,
            boolean maxTransfer) {
        var manager = runtime.getRecipeManager();
        var category = manager.getRecipeCategory(type);
        var focuses = runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup();
        var layout = manager.createRecipeLayoutDrawable(category, recipe, focuses)
                .orElseThrow(() -> new IllegalStateException("JEI could not build a recipe layout for " + type));
        var handler = runtime.getRecipeTransferManager().getRecipeTransferHandler(menu, category)
                .orElseThrow(() -> new IllegalStateException("Missing JEI transfer handler for " + type));
        // This fixture has no server-opened container. Exercise only the public preview contract.
        return handler.transferRecipe(menu, recipe, layout.getRecipeSlotsView(), menu.getPlayer(), maxTransfer, false);
    }
}
