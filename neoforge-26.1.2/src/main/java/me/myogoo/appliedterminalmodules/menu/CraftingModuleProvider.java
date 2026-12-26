package me.myogoo.appliedterminalmodules.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.myotus.api.MyotusAPI;
import me.myogoo.myotus.api.terminal.ITerminalModuleProvider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import me.myogoo.myotus.api.terminal.TerminalModuleContainer;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

/** Crafting grid backed by the installed module card. */
public final class CraftingModuleProvider implements ITerminalModuleProvider {
    @Override
    public List<? extends Slot> createSlots(MEStorageMenu menu) {
        var state = MyotusAPI.terminalModules().getOrCreateState(menu, ModItems.CRAFTING_MODULE.get(),
                CraftingState.class, CraftingState::new);
        List<Slot> slots = new ArrayList<>(10);
        for (int i = 0; i < 9; i++) {
            slots.add(new Slot(state.grid, i, -10000, -10000));
        }
        slots.add(new CraftingOutputSlot(state));
        return slots;
    }

    @Override
    public void onMenuClose(MEStorageMenu menu) {
        close(menu);
    }

    public static void refresh(MEStorageMenu menu) {
        var state = state(menu);
        if (state != null) state.updateResult();
    }

    public static void open(MEStorageMenu menu) {
        var state = state(menu);
        if (state != null) state.open();
    }

    public static void close(MEStorageMenu menu) {
        var state = state(menu);
        if (state == null) return;
        state.close();
    }

    private static CraftingState state(MEStorageMenu menu) {
        return MyotusAPI.terminalModules().getState(menu, ModItems.CRAFTING_MODULE.get(), CraftingState.class).orElse(null);
    }

    private static final class CraftingGrid implements CraftingContainer {
        private final TerminalModuleContainer storage;

        private CraftingGrid(TerminalModuleContainer storage) { this.storage = storage; }
        @Override public int getContainerSize() { return storage.getContainerSize(); }
        @Override public boolean isEmpty() { return storage.isEmpty(); }
        @Override public ItemStack getItem(int slot) { return storage.getItem(slot); }
        @Override public ItemStack removeItem(int slot, int count) { return storage.removeItem(slot, count); }
        @Override public ItemStack removeItemNoUpdate(int slot) { return storage.removeItemNoUpdate(slot); }
        @Override public void setItem(int slot, ItemStack stack) { storage.setItem(slot, stack); }
        @Override public void clearContent() { storage.clearContent(); }
        @Override public void setChanged() { storage.setChanged(); }
        @Override public boolean stillValid(Player player) { return storage.stillValid(player); }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return storage.canPlaceItem(slot, stack); }
        @Override public int getWidth() { return 3; }
        @Override public int getHeight() { return 3; }
        @Override public List<ItemStack> getItems() {
            List<ItemStack> items = new ArrayList<>(getContainerSize());
            for (int i = 0; i < getContainerSize(); i++) items.add(getItem(i));
            return items;
        }
        @Override public void fillStackedContents(StackedItemContents contents) {
            for (ItemStack stack : this) contents.accountSimpleStack(stack);
        }
    }

    private static final class CraftingState {
        private final MEStorageMenu menu;
        private final CraftingGrid grid;
        private AutoCloseable listenerHandle;
        private final ResultContainer result = new ResultContainer();
        private boolean updating;

        private CraftingState(MEStorageMenu menu) {
            this.menu = menu;
            var storage = MyotusAPI.terminalModules().getOrCreateContainer(menu, ModItems.CRAFTING_MODULE.get(), 9);
            grid = new CraftingGrid(storage);
            open();
        }

        private void open() {
            if (menu.isClientSide()) return;
            if (listenerHandle == null) listenerHandle = grid.storage.addChangeListener(this::updateResult);
            updateResult();
        }

        private void close() {
            if (listenerHandle != null) {
                try { listenerHandle.close(); } catch (Exception e) { throw new IllegalStateException(e); }
                listenerHandle = null;
            }
            result.clearContent();
        }

        private void updateResult() {
            // The client receives the authoritative preview through the permanent result slot.
            if (updating || menu.isClientSide()) return;
            if (!grid.storage.isCardBound()) {
                result.setRecipeUsed(null);
                result.clearContent();
                return;
            }
            var level = (ServerLevel) menu.getPlayer().level();
            var input = grid.asCraftInput();
            var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).orElse(null);
            ItemStack output = ItemStack.EMPTY;
            result.setRecipeUsed(null);
            if (recipe != null && result.setRecipeUsed((ServerPlayer) menu.getPlayer(), recipe)) {
                output = recipe.value().assemble(input);
                if (!output.isItemEnabled(level.enabledFeatures())) output = ItemStack.EMPTY;
            }
            result.setItem(0, output);
        }
    }

    private static final class CraftingOutputSlot extends ResultSlot {
        private final CraftingState state;

        private CraftingOutputSlot(CraftingState state) {
            super(state.menu.getPlayer(), state.grid, state.result, 0, -10000, -10000);
            this.state = state;
        }

        @Override
        public Optional<ItemStack> tryRemove(int count, int limit, Player player) {
            state.updateResult();
            int batch = getItem().getCount();
            if (count <= 0 || batch == 0 || limit < batch) return Optional.empty();
            // Right-click takes a complete recipe, as ResultContainer does in the vanilla crafting menu.
            return super.tryRemove(batch, limit, player);
        }

        @Override
        public ItemStack safeTake(int count, int limit, Player player) {
            state.updateResult();
            // Myotus shift-click supplies the available inventory capacity as count, not limit.
            if (count < getItem().getCount()) return ItemStack.EMPTY;
            return super.safeTake(count, limit, player);
        }

        @Override
        public ItemStack remove(int count) {
            return count <= 0 || count < getItem().getCount() ? ItemStack.EMPTY : super.remove(count);
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            state.updating = true;
            try {
                super.onTake(player, stack);
            } finally {
                state.updating = false;
                state.updateResult();
            }
        }
    }
}
