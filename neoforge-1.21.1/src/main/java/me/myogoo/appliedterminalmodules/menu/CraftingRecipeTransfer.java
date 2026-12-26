package me.myogoo.appliedterminalmodules.menu;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.StreamSupport;

import appeng.api.config.FuzzyMode;
import appeng.api.networking.energy.IEnergySource;
import appeng.api.networking.security.IActionHost;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.me.helpers.ActionHostEnergySource;
import appeng.me.storage.NullInventory;
import appeng.menu.me.common.MEStorageMenu;
import appeng.util.CraftingRecipeUtil;
import appeng.util.prioritylist.IPartitionList;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.myotus.api.MyotusAPI;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.jetbrains.annotations.Nullable;

public final class CraftingRecipeTransfer {
    private CraftingRecipeTransfer() {}

    public static void transfer(ServerPlayer player, int containerId, ResourceLocation recipeId) {
        transfer(player, containerId, recipeId, false);
    }

    public static void transfer(ServerPlayer player, int containerId, ResourceLocation recipeId, boolean maxTransfer) {
        if (!player.isAlive() || player.isSpectator() || player.hasDisconnected()
                || !(player.containerMenu instanceof MEStorageMenu menu)
                || menu.containerId != containerId || !menu.isValidMenu() || !menu.stillValid(player)) return;
        var slots = MyotusAPI.terminalModules().slots(menu, ModItems.CRAFTING_MODULE.get());
        if (slots.size() != 10 || slots.stream().anyMatch(slot -> !slot.isActive())) return;
        var holder = player.level().getRecipeManager().byKey(recipeId).orElse(null);
        if (holder == null || !(holder.value() instanceof CraftingRecipe recipe)
                || !(recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe)
                || !recipe.canCraftInDimensions(3, 3) || recipe.getIngredients().isEmpty()
                || recipe.getIngredients().size() > 9) return;
        var ingredients = CraftingRecipeUtil.ensure3by3CraftingMatrix(recipe).stream()
                .map(ingredient -> ingredient.isEmpty() ? null : (Predicate<ItemStack>) ingredient).toList();
        fillInputs(menu, slots, ingredients, maxTransfer);
        CraftingModuleProvider.refresh(menu);
        // Vanilla broadcasts the slot changes at the end of the server tick.
    }

    public static void transferWorkstation(ServerPlayer player, int containerId, ResourceLocation recipeId) {
        transferWorkstation(player, containerId, recipeId, false);
    }

    public static void transferWorkstation(ServerPlayer player, int containerId, ResourceLocation recipeId, boolean maxTransfer) {
        if (!player.isAlive() || player.isSpectator() || player.hasDisconnected()
                || !(player.containerMenu instanceof MEStorageMenu menu)
                || menu.containerId != containerId || !menu.isValidMenu() || !menu.stillValid(player)) return;
        var holder = player.level().getRecipeManager().byKey(recipeId).orElse(null);
        var kind = workstationKind(holder);
        if (kind == null) return;
        var ingredients = workstationInputs(holder);
        if (ingredients.size() != kind.inputCount()) return;
        var slots = MyotusAPI.terminalModules().slots(menu, kind.card());
        if (slots.size() != kind.inputCount() + 1 || slots.stream().anyMatch(slot -> !slot.isActive())) return;
        fillInputs(menu, slots, ingredients, maxTransfer);
        if (kind == WorkstationKind.STONECUTTING) WorkstationModuleProvider.selectRecipe(menu, holder.id());
        WorkstationModuleProvider.refresh(menu, kind);
    }

    public static @Nullable WorkstationKind workstationKind(@Nullable RecipeHolder<?> holder) {
        if (holder == null) return null;
        if (holder.value() instanceof StonecutterRecipe) return WorkstationKind.STONECUTTING;
        if (holder.value() instanceof SmithingRecipe) return WorkstationKind.SMITHING;
        return null;
    }

    /** Smithing exposes three native predicates, not a public ingredient array in Minecraft 1.21.1. */
    public static List<Predicate<ItemStack>> workstationInputs(@Nullable RecipeHolder<?> holder) {
        if (holder == null || holder.value().isIncomplete()) return List.of();
        if (holder.value() instanceof StonecutterRecipe stonecutting) {
            var ingredients = stonecutting.getIngredients();
            return ingredients.size() == 1 && !ingredients.getFirst().isEmpty()
                    ? List.of(ingredients.getFirst()) : List.of();
        }
        if (holder.value() instanceof SmithingRecipe smithing) {
            return List.of(smithing::isTemplateIngredient, smithing::isBaseIngredient, smithing::isAdditionIngredient);
        }
        return List.of();
    }

    private static void fillInputs(MEStorageMenu menu, List<Slot> slots, List<Predicate<ItemStack>> ingredients,
            boolean maxTransfer) {
        var host = menu.getHost();
        var storage = host.getLinkStatus().connected() ? host.getInventory() : NullInventory.of();
        IEnergySource energy = host instanceof IEnergySource source ? source
                : host instanceof IActionHost actionHost ? new ActionHostEnergySource(actionHost) : IEnergySource.empty();
        new ModuleInputTransfer(menu, storage, energy, menu.getPlayerInventory().items)
                .fill(slots, ingredients, maxTransfer);
    }

    static List<AEItemKey> matchingKeys(Predicate<ItemStack> ingredient, IPartitionList filter, KeyCounter available) {
        // Keep crafting's ingredient-order/fuzzy candidate lookup; smithing supplies only native predicates.
        var candidates = ingredient instanceof Ingredient hint
                ? Arrays.stream(hint.getItems()).map(AEItemKey::of).filter(key -> key != null)
                        .flatMap(key -> available.findFuzzy(key, FuzzyMode.IGNORE_ALL).stream())
                : StreamSupport.stream(available.spliterator(), false);
        return candidates
                .filter(entry -> entry.getLongValue() > 0 && entry.getKey() instanceof AEItemKey key
                        && ingredient.test(key.getReadOnlyStack())
                        && (filter == null || filter.isListed(key)))
                .sorted((a, b) -> Long.compare(b.getLongValue(), a.getLongValue()))
                .map(entry -> (AEItemKey) entry.getKey()).distinct().toList();
    }
}
