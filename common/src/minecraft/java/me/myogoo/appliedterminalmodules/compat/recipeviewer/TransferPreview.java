package me.myogoo.appliedterminalmodules.compat.recipeviewer;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import appeng.api.stacks.AEItemKey;
import appeng.items.storage.ViewCellItem;
import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.menu.WorkstationKind;
import me.myogoo.myotus.api.MyotusAPI;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** One non-mutating estimate for viewer buttons and Myotus module transfers. */
public record TransferPreview<I>(@Nullable I recipeId, Set<Integer> missingSlots, @Nullable Component error) {
    public boolean canTransfer() { return error == null && recipeId != null; }

    public Component tooltip() {
        return error != null ? error : text(missingSlots.isEmpty() ? "transfer_hint" : "partial_transfer");
    }

    static <I> TransferPreview<I> failed(String key) {
        return new TransferPreview<>(null, Set.of(), text(key));
    }

    public static boolean isActive(MEStorageMenu menu) {
        var api = MyotusAPI.terminalModules();
        var slots = slots(menu, null);
        return api.isInstalled(menu, ModItems.CRAFTING_MODULE.get()) && slots.size() == 10
                && slots.stream().allMatch(Slot::isActive);
    }

    public static boolean isActive(MEStorageMenu menu, WorkstationKind kind) {
        var api = MyotusAPI.terminalModules();
        var slots = slots(menu, kind);
        return (kind == WorkstationKind.STONECUTTING || kind == WorkstationKind.SMITHING)
                && api.isInstalled(menu, kind.card()) && slots.size() == kind.inputCount() + 1
                && slots.stream().allMatch(Slot::isActive);
    }

    public static Component text(String key) {
        return Component.translatable("appliedterminalmodules.recipe_transfer." + key);
    }

    static @Nullable String unavailableReason(MEStorageMenu menu, @Nullable WorkstationKind kind) {
        if (kind == null ? !isActive(menu) : !isActive(menu, kind)) return "module_required";
        var player = Minecraft.getInstance().player;
        if (player == null || player.containerMenu != menu || !player.isAlive() || player.isSpectator()) {
            return "menu_unavailable";
        }
        // An installed card may still lack room for its panel. Keep the existing off-screen slot guard.
        return slots(menu, kind).stream().anyMatch(slot -> slot.x <= -1000 || slot.y <= -1000)
                ? "panel_unavailable" : null;
    }

    private static List<? extends Slot> slots(MEStorageMenu menu, @Nullable WorkstationKind kind) {
        return MyotusAPI.terminalModules().slots(menu, kind == null ? ModItems.CRAFTING_MODULE.get() : kind.card());
    }

    static <I> TransferPreview<I> estimate(MEStorageMenu menu, @Nullable WorkstationKind kind, I recipeId,
            List<Predicate<ItemStack>> ingredients, boolean connected, List<ItemStack> inventory) {
        var slots = slots(menu, kind);
        var sources = availableStacks(menu, connected, inventory);
        // The server keeps matching inputs in place. Only mismatches can become available elsewhere.
        for (int i = 0; i < ingredients.size(); i++) {
            var stack = slots.get(i).getItem();
            if (!stack.isEmpty() && (ingredients.get(i) == null || !ingredients.get(i).test(stack))) {
                sources.add(stack.copy());
            }
        }
        Set<Integer> missing = new LinkedHashSet<>();
        int required = 0;
        for (int i = 0; i < ingredients.size(); i++) {
            var ingredient = ingredients.get(i);
            if (ingredient == null) continue;
            required++;
            if (ingredient.test(slots.get(i).getItem())) continue;
            boolean found = false;
            for (var source : sources) {
                if (!source.isEmpty() && ingredient.test(source)) {
                    source.shrink(1);
                    found = true;
                    break;
                }
            }
            if (!found) missing.add(i);
        }
        if (missing.size() == required && connected && menu.getClientRepo() == null) {
            return failed("network_pending");
        }
        var error = missing.size() == required ? text("missing_ingredients") : null;
        return new TransferPreview<>(recipeId, Set.copyOf(missing), error);
    }

    /** Copies are safe for preflight reservation and EMI's inventory aggregation. Never includes craftable-only keys. */
    static List<ItemStack> availableStacks(MEStorageMenu menu, boolean connected, List<ItemStack> items) {
        List<ItemStack> sources = new ArrayList<>();
        var repo = menu.getClientRepo();
        if (repo != null && connected) {
            var filter = ViewCellItem.createItemFilter(menu.getViewCells());
            for (var entry : repo.getAllEntries()) {
                if (entry.getStoredAmount() > 0 && entry.getWhat() instanceof AEItemKey key
                        && menu.isKeyVisible(key) && (filter == null || filter.isListed(key))) {
                    // At most nine units are needed to estimate one recipe set.
                    sources.add(key.toStack((int) Math.min(9, entry.getStoredAmount())));
                }
            }
        }
        for (int i = 0; i < items.size(); i++) {
            if (!menu.isPlayerInventorySlotLocked(i)) sources.add(items.get(i).copy());
        }
        return sources;
    }
}
