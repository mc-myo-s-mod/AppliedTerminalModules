package me.myogoo.appliedterminalmodules.compat.recipeviewer;

import java.util.List;
import java.util.function.Predicate;

import appeng.menu.me.common.MEStorageMenu;
import appeng.util.CraftingRecipeUtil;
import me.myogoo.appliedterminalmodules.menu.CraftingRecipeTransfer;
import me.myogoo.appliedterminalmodules.network.TransferCraftingRecipePacket;
import me.myogoo.appliedterminalmodules.network.TransferWorkstationRecipePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import static me.myogoo.appliedterminalmodules.compat.recipeviewer.TransferPreview.failed;

/** Client estimates only; extraction, permissions and final slot contents belong to the server. */
public final class CraftingModuleTransfer {
    private CraftingModuleTransfer() {}

    public static TransferPreview<ResourceLocation> check(MEStorageMenu menu, @Nullable RecipeHolder<?> displayRecipe) {
        var kind = CraftingRecipeTransfer.workstationKind(displayRecipe);
        var reason = TransferPreview.unavailableReason(menu, kind);
        if (reason != null) return failed(reason);
        if (displayRecipe == null) return failed("server_recipe_required");
        var holder = menu.getPlayer().level().getRecipeManager().byKey(displayRecipe.id()).orElse(null);
        List<Predicate<ItemStack>> ingredients;
        if (kind != null) {
            if (CraftingRecipeTransfer.workstationKind(holder) != kind) return failed("server_recipe_required");
            ingredients = CraftingRecipeTransfer.workstationInputs(holder);
            if (ingredients.size() != kind.inputCount()) return failed("server_recipe_required");
        } else {
            if (holder == null || !(holder.value() instanceof CraftingRecipe recipe)
                    || !(recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe)) {
                return failed("server_recipe_required");
            }
            if (!recipe.canCraftInDimensions(3, 3) || recipe.getIngredients().size() > 9) {
                return failed("recipe_too_large");
            }
            if (recipe.getIngredients().stream().allMatch(ingredient -> ingredient.isEmpty())) {
                return failed("server_recipe_required");
            }
            ingredients = CraftingRecipeUtil.ensure3by3CraftingMatrix(recipe).stream()
                    .map(ingredient -> ingredient.isEmpty() ? null : (Predicate<ItemStack>) ingredient).toList();
        }

        return TransferPreview.estimate(menu, kind, holder.id(), ingredients,
                menu.getLinkStatus().connected(), menu.getPlayerInventory().items);
    }

    public static List<ItemStack> availableStacks(MEStorageMenu menu) {
        return TransferPreview.availableStacks(menu, menu.getLinkStatus().connected(), menu.getPlayerInventory().items);
    }

    /** Rechecks on click. A true return means a request was sent, not that server extraction succeeded. */
    public static boolean send(MEStorageMenu menu, @Nullable RecipeHolder<?> recipe, boolean maxTransfer) {
        var check = check(menu, recipe);
        if (!check.canTransfer()) return false;
        if (CraftingRecipeTransfer.workstationKind(recipe) != null) {
            PacketDistributor.sendToServer(new TransferWorkstationRecipePacket(menu.containerId, check.recipeId(), maxTransfer));
        } else {
            PacketDistributor.sendToServer(new TransferCraftingRecipePacket(menu.containerId, check.recipeId(), maxTransfer));
        }
        return true;
    }
}
