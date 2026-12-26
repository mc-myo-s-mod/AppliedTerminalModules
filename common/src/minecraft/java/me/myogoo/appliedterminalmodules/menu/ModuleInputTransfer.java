package me.myogoo.appliedterminalmodules.menu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.energy.IEnergySource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.api.storage.StorageHelper;
import appeng.items.storage.ViewCellItem;
import appeng.menu.me.common.MEStorageMenu;
import appeng.util.prioritylist.IPartitionList;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Server-side ingredient movement shared by crafting, stonecutting and smithing. */
record ModuleInputTransfer(MEStorageMenu menu, MEStorage storage, IEnergySource energy, List<ItemStack> inventory) {
    void fill(List<Slot> slots, List<Predicate<ItemStack>> ingredients, boolean maximum) {
        boolean blocked = false;
        // Return mismatches first so that a previous input can be reused in another slot.
        for (int i = 0; i < ingredients.size(); i++) {
            Slot slot = slots.get(i);
            ItemStack stack = slot.getItem();
            if (stack.isEmpty() || ingredients.get(i) != null && ingredients.get(i).test(stack)) continue;
            stack = stack.copy();
            var key = AEItemKey.of(stack);
            long inserted = StorageHelper.poweredInsert(energy, storage, key, stack.getCount(), menu.getActionSource());
            stack.shrink((int) inserted);
            returnToPlayer(stack, key);
            blocked |= !stack.isEmpty();
            slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
        }

        var filter = ViewCellItem.createItemFilter(menu.getViewCells());
        var available = storage.getAvailableStacks();
        if (!maximum || blocked || !fillMaximum(slots, ingredients, available, filter)) {
            // Keep the original one-set partial fill if a complete set cannot be assembled.
            fillSingle(slots, ingredients, available, filter);
        }
        menu.getPlayerInventory().setChanged();
    }

    private void fillSingle(List<Slot> slots, List<Predicate<ItemStack>> ingredients,
            KeyCounter available, IPartitionList filter) {
        for (int i = 0; i < ingredients.size(); i++) {
            var slot = slots.get(i);
            var ingredient = ingredients.get(i);
            if (slot.hasItem() || ingredient == null) continue;
            for (var key : CraftingRecipeTransfer.matchingKeys(ingredient, filter, available)) {
                if (!menu.isKeyVisible(key) || !slot.mayPlace(key.getReadOnlyStack())) continue;
                if (StorageHelper.poweredExtraction(energy, storage, key, 1, menu.getActionSource()) == 1) {
                    slot.setByPlayer(key.toStack(1));
                    break;
                }
            }
            if (slot.hasItem()) continue;
            for (int j = 0; j < inventory.size(); j++) {
                if (menu.isPlayerInventorySlotLocked(j)) continue;
                var stack = inventory.get(j);
                if (!stack.isEmpty() && ingredient.test(stack) && slot.mayPlace(stack)) {
                    slot.setByPlayer(stack.split(1));
                    break;
                }
            }
        }
    }

    private boolean fillMaximum(List<Slot> slots, List<Predicate<ItemStack>> ingredients,
            KeyCounter available, IPartitionList filter) {
        var inputs = new ArrayList<RecipeFillPlan.Input<AEItemKey>>();
        var network = new HashMap<AEItemKey, Integer>();
        var stock = new HashMap<AEItemKey, Integer>();
        for (int i = 0; i < inventory.size(); i++) {
            var stack = inventory.get(i);
            if (!stack.isEmpty() && !menu.isPlayerInventorySlotLocked(i)) {
                stock.merge(AEItemKey.of(stack), stack.getCount(), Integer::sum);
            }
        }
        var local = Map.copyOf(stock);
        for (int i = 0; i < ingredients.size(); i++) {
            var ingredient = ingredients.get(i);
            if (ingredient == null) continue;
            var slot = slots.get(i);
            var current = slot.getItem();
            var limits = new LinkedHashMap<AEItemKey, Integer>();
            if (!current.isEmpty()) {
                var key = AEItemKey.of(current);
                if (menu.isKeyVisible(key) && (filter == null || filter.isListed(key))) {
                    reserveNetwork(key, available, network, stock, ingredients.size());
                }
                limits.put(key, slot.mayPlace(current) ? limit(slot, key) : current.getCount());
            } else {
                for (var key : CraftingRecipeTransfer.matchingKeys(ingredient, filter, available)) {
                    if (!menu.isKeyVisible(key) || !slot.mayPlace(key.getReadOnlyStack())) continue;
                    reserveNetwork(key, available, network, stock, ingredients.size());
                    if (network.get(key) > 0) limits.put(key, limit(slot, key));
                }
                for (int j = 0; j < inventory.size(); j++) {
                    var stack = inventory.get(j);
                    if (stack.isEmpty() || menu.isPlayerInventorySlotLocked(j)
                            || !ingredient.test(stack) || !slot.mayPlace(stack)) continue;
                    var key = AEItemKey.of(stack);
                    limits.putIfAbsent(key, limit(slot, key));
                }
            }
            inputs.add(new RecipeFillPlan.Input<>(i, current.getCount(), limits));
        }
        // All AEItemKeys cost one operation per item. A separate powered simulation for each
        // key would promise the same energy to several ingredients.
        int demand = inputs.stream().mapToInt(input -> input.limits().values().stream()
                .mapToInt(Integer::intValue).max().orElse(0)).sum();
        int budget = network.isEmpty() ? 0
                : (int) (energy.extractAEPower(demand, Actionable.SIMULATE, PowerMultiplier.CONFIG) + 0.9);
        var additions = new RecipeFillPlan<>(inputs, stock, budget < demand ? local : Map.of(), budget).maximum();
        if (additions.isEmpty()) return false;
        if (budget < demand) {
            // Reserve enough power for the keys that cannot come from the player.
            var needed = new HashMap<AEItemKey, Integer>();
            for (var addition : additions) needed.merge(addition.key(), addition.amount(), Integer::sum);
            needed.forEach((key, count) -> network.put(key, Math.max(0, count - local.getOrDefault(key, 0))));
        }
        for (var addition : additions) {
            var slot = slots.get(addition.slot());
            var key = addition.key();
            var current = slot.getItem();
            if (!slot.isActive() || !slot.mayPlace(key.getReadOnlyStack())
                    || !current.isEmpty() && !key.matches(current)) continue;
            int requested = Math.min(addition.amount(), limit(slot, key) - current.getCount());
            if (requested <= 0) continue;
            int fromME = Math.min(requested, network.getOrDefault(key, 0));
            int moved = fromME == 0 ? 0 : (int) StorageHelper.poweredExtraction(
                    energy, storage, key, fromME, menu.getActionSource());
            if (fromME > 0) network.put(key, network.get(key) - moved);
            for (int i = 0; moved < requested && i < inventory.size(); i++) {
                if (menu.isPlayerInventorySlotLocked(i)) continue;
                var stack = inventory.get(i);
                if (key.matches(stack)) moved += stack.split(requested - moved).getCount();
            }
            // Storage permissions and available power can change after simulation.
            if (moved > 0) slot.setByPlayer(key.toStack(current.getCount() + moved));
        }
        return true;
    }

    private static int limit(Slot slot, AEItemKey key) {
        return Math.min(key.getMaxStackSize(), slot.getMaxStackSize(key.getReadOnlyStack()));
    }

    private void reserveNetwork(AEItemKey key, KeyCounter available, Map<AEItemKey, Integer> network,
            Map<AEItemKey, Integer> stock, int slots) {
        if (network.containsKey(key)) return;
        long wanted = Math.min(available.get(key), (long) slots * key.getMaxStackSize());
        int count = wanted <= 0 ? 0 : (int) storage.extract(
                key, wanted, Actionable.SIMULATE, menu.getActionSource());
        network.put(key, count);
        stock.merge(key, count, Integer::sum);
    }

    private void returnToPlayer(ItemStack remainder, AEItemKey key) {
        // Inventory.add discards overflow for creative players. Leave any remainder in the module.
        for (int pass = 0; pass < 2 && !remainder.isEmpty(); pass++) {
            for (int i = 0; i < inventory.size() && !remainder.isEmpty(); i++) {
                if (menu.isPlayerInventorySlotLocked(i)) continue;
                var current = inventory.get(i);
                if (pass == 0 && key.matches(current)) {
                    int count = Math.min(remainder.getCount(), current.getMaxStackSize() - current.getCount());
                    if (count > 0) { current.grow(count); remainder.shrink(count); }
                } else if (pass == 1 && current.isEmpty()) {
                    menu.getPlayerInventory().setItem(i, remainder.split(Math.min(remainder.getCount(), remainder.getMaxStackSize())));
                }
            }
        }
    }
}
