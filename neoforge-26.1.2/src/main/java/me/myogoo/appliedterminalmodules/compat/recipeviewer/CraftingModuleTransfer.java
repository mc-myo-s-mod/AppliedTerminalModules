package me.myogoo.appliedterminalmodules.compat.recipeviewer;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import appeng.menu.me.common.MEStorageMenu;
import appeng.util.CraftingRecipeUtil;
import me.myogoo.appliedterminalmodules.menu.CraftingRecipeTransfer;
import me.myogoo.appliedterminalmodules.network.TransferCraftingRecipePacket;
import me.myogoo.appliedterminalmodules.network.TransferWorkstationRecipePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jetbrains.annotations.Nullable;

import static me.myogoo.appliedterminalmodules.compat.recipeviewer.TransferPreview.failed;

/** Client estimates only; extraction, permissions and final slot contents belong to the server. */
public final class CraftingModuleTransfer {
    private CraftingModuleTransfer() {}

    public static TransferPreview<Identifier> check(MEStorageMenu menu, @Nullable RecipeHolder<?> displayRecipe) {
        var kind = CraftingRecipeTransfer.workstationKind(displayRecipe);
        var reason = TransferPreview.unavailableReason(menu, kind);
        if (reason != null) return failed(reason);
        if (displayRecipe == null) return failed("server_recipe_required");
        List<Predicate<ItemStack>> ingredients;
        if (kind != null) {
            ingredients = CraftingRecipeTransfer.workstationInputs(displayRecipe);
            if (ingredients.size() != kind.inputCount()) return failed("server_recipe_required");
        } else {
            if (!(displayRecipe.value() instanceof CraftingRecipe recipe)
                    || !(recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe)
                    || recipe.isSpecial() || recipe.placementInfo().isImpossibleToPlace()) {
                return failed("server_recipe_required");
            }
            if (recipe instanceof ShapedRecipe shaped && (shaped.getWidth() > 3 || shaped.getHeight() > 3)) {
                return failed("recipe_too_large");
            }
            var rawIngredients = CraftingRecipeUtil.getIngredients(recipe);
            if (rawIngredients.size() > 9) {
                return failed("recipe_too_large");
            }
            if (rawIngredients.stream().allMatch(Optional::isEmpty)) {
                return failed("server_recipe_required");
            }
            ingredients = CraftingRecipeUtil.ensure3by3CraftingMatrix(recipe).stream()
                    .<Predicate<ItemStack>>map(opt -> opt.orElse(null)).toList();
        }

        return TransferPreview.estimate(menu, kind, displayRecipe.id().identifier(), ingredients,
                menu.getLinkStatus().connected(), menu.getPlayerInventory().getNonEquipmentItems());
    }

    public static List<ItemStack> availableStacks(MEStorageMenu menu) {
        return TransferPreview.availableStacks(menu, menu.getLinkStatus().connected(),
                menu.getPlayerInventory().getNonEquipmentItems());
    }

    /** Rechecks on click. A true return means a request was sent, not that server extraction succeeded. */
    public static boolean send(MEStorageMenu menu, @Nullable RecipeHolder<?> recipe, boolean maxTransfer) {
        var check = check(menu, recipe);
        if (!check.canTransfer()) return false;
        if (CraftingRecipeTransfer.workstationKind(recipe) != null) {
            ClientPacketDistributor.sendToServer(new TransferWorkstationRecipePacket(menu.containerId, check.recipeId(), maxTransfer));
        } else {
            ClientPacketDistributor.sendToServer(new TransferCraftingRecipePacket(menu.containerId, check.recipeId(), maxTransfer));
        }
        return true;
    }
}
