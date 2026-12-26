package me.myogoo.appliedterminalmodules.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.network.WorkstationPackets;
import me.myogoo.myotus.api.MyotusAPI;
import me.myogoo.myotus.api.terminal.ITerminalModuleProvider;
import me.myogoo.myotus.api.terminal.TerminalModuleContainer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BannerPatternTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SelectableRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** Native workstation inputs mirror the installed module card. */
public final class WorkstationModuleProvider implements ITerminalModuleProvider {
    private final WorkstationKind kind;

    public WorkstationModuleProvider(WorkstationKind kind) {
        this.kind = kind;
    }

    @Override
    public List<? extends Slot> createSlots(MEStorageMenu menu) {
        var state = MyotusAPI.terminalModules().getOrCreateState(menu, kind.card(), WorkstationState.class,
                target -> new WorkstationState(target, kind));
        List<Slot> slots = new ArrayList<>(kind.inputCount() + 1);
        for (int i = 0; i < kind.inputCount(); i++) {
            slots.add(new InputSlot(state, i));
        }
        slots.add(new OutputSlot(state));
        return slots;
    }

    @Override
    public boolean canTakeItemForPickAll(MEStorageMenu menu, Slot slot, ItemStack carried) {
        return !(slot instanceof OutputSlot) && ITerminalModuleProvider.super.canTakeItemForPickAll(menu, slot, carried);
    }

    @Override
    public void onMenuClose(MEStorageMenu menu) {
        close(menu, kind);
    }

    @Override
    public ItemStack getCloneStack(Slot slot) {
        return slot instanceof OutputSlot ? ItemStack.EMPTY : ITerminalModuleProvider.super.getCloneStack(slot);
    }

    public static void refresh(MEStorageMenu menu, WorkstationKind kind) {
        var state = state(menu, kind);
        if (state == null || menu.isClientSide() || !state.prepare()) return;
        state.refreshStale();
        if (kind == WorkstationKind.CARTOGRAPHY) {
            syncMap(state);
            return;
        }
        if (kind != WorkstationKind.STONECUTTING && kind != WorkstationKind.ANVIL && kind != WorkstationKind.LOOM) return;
        int selectedIndex = selectedRecipeIndex(menu);
        var selected = selectedRecipe(menu);
        var pattern = selectedPattern(menu);
        int cost = anvilCost(menu);
        if (!state.synced || state.lastSelectedIndex != selectedIndex || !Objects.equals(state.lastSelected, selected)
                || state.lastCost != cost || !Objects.equals(state.lastPattern, pattern)) {
            state.synced = true;
            state.lastSelectedIndex = selectedIndex;
            state.lastSelected = selected;
            state.lastCost = cost;
            state.lastPattern = pattern;
            WorkstationPackets.sync(menu);
        }
    }

    private static void syncMap(WorkstationState state) {
        if (!(state.menu.getPlayer() instanceof ServerPlayer player) || player.containerMenu != state.menu) return;
        var input = state.delegate.slots.getFirst().getItem();
        var id = input.get(DataComponents.MAP_ID);
        var data = MapItem.getSavedData(input, player.level());
        if (id == null || data == null) {
            state.lastMap = null;
            return;
        }
        if (!id.equals(state.lastMap)) {
            state.lastMap = id;
            var decorations = new ArrayList<net.minecraft.world.level.saveddata.maps.MapDecoration>();
            data.getDecorations().forEach(decorations::add);
            player.connection.send(new ClientboundMapItemDataPacket(id, data.scale, data.locked,
                    decorations, new MapItemSavedData.MapPatch(0, 0, 128, 128, data.colors.clone())));
        }
        data.getHoldingPlayer(player);
        var packet = data.getUpdatePacket(id, player);
        if (packet != null) player.connection.send(packet);
    }

    public static List<Holder<BannerPattern>> patterns(MEStorageMenu menu) {
        var state = state(menu, WorkstationKind.LOOM);
        if (state == null || !state.prepare()) return List.of();
        if (!menu.isClientSide()) return List.copyOf(((LoomMenu) state.delegate).getSelectablePatterns());
        if (!state.delegate.slots.get(0).hasItem() || !state.delegate.slots.get(1).hasItem()) return List.of();
        var item = state.delegate.slots.get(2).getItem();
        if (item.isEmpty()) {
            return menu.getPlayer().registryAccess().lookupOrThrow(Registries.BANNER_PATTERN)
                    .get(BannerPatternTags.NO_ITEM_REQUIRED)
                    .map(holders -> holders.stream().toList()).orElse(List.of());
        }
        if (item.is(ItemTags.LOOM_PATTERNS) && item.has(DataComponents.PROVIDES_BANNER_PATTERNS)) {
            var provided = item.get(DataComponents.PROVIDES_BANNER_PATTERNS);
            return provided == null ? List.of() : provided.stream().toList();
        }
        return List.of();
    }

    public static boolean hasMaximumPatterns(MEStorageMenu menu) {
        var state = state(menu, WorkstationKind.LOOM);
        return state != null && state.prepare() && state.delegate.slots.getFirst().getItem()
                .getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY).layers().size() >= 6;
    }

    public static boolean selectPattern(MEStorageMenu menu, Identifier patternId) {
        var state = state(menu, WorkstationKind.LOOM);
        if (!canChange(state) || patternId == null || hasMaximumPatterns(menu)) return false;
        var loom = (LoomMenu) state.delegate;
        var patterns = loom.getSelectablePatterns();
        for (int i = 0; i < patterns.size(); i++) {
            if (patterns.get(i).unwrapKey().orElseThrow().identifier().equals(patternId)) {
                if (loom.getSelectedBannerPatternIndex() == i) return false;
                loom.clickMenuButton(menu.getPlayer(), i);
                refresh(menu, WorkstationKind.LOOM);
                return true;
            }
        }
        return false;
    }

    public static @Nullable Identifier selectedPattern(MEStorageMenu menu) {
        var state = state(menu, WorkstationKind.LOOM);
        if (state == null) return null;
        if (menu.isClientSide()) return state.clientPattern;
        if (!state.prepare()) return null;
        var loom = (LoomMenu) state.delegate;
        int index = loom.getSelectedBannerPatternIndex();
        return index >= 0 && index < loom.getSelectablePatterns().size()
                ? loom.getSelectablePatterns().get(index).unwrapKey().orElseThrow().identifier() : null;
    }

    public static void open(MEStorageMenu menu, WorkstationKind kind) {
        var state = state(menu, kind);
        if (state != null) state.open();
    }

    public static void close(MEStorageMenu menu, WorkstationKind kind) {
        var state = state(menu, kind);
        if (state != null) state.close();
    }

    public static boolean selectRecipe(MEStorageMenu menu, Identifier recipeId) {
        var state = state(menu, WorkstationKind.STONECUTTING);
        if (!canChange(state) || recipeId == null) return false;
        var stonecutter = (StonecutterMenu) state.delegate;
        var entries = stonecutter.getVisibleRecipes().entries();
        for (int i = 0; i < entries.size(); i++) {
            var holder = entries.get(i).recipe().recipe().orElse(null);
            if (holder != null && holder.id().identifier().equals(recipeId)) {
                if (stonecutter.getSelectedRecipeIndex() == i) return false;
                stonecutter.clickMenuButton(menu.getPlayer(), i);
                refresh(menu, WorkstationKind.STONECUTTING);
                return true;
            }
        }
        return false;
    }

    public static boolean selectRecipeIndex(MEStorageMenu menu, int index) {
        var state = state(menu, WorkstationKind.STONECUTTING);
        if (!canChange(state)) return false;
        var stonecutter = (StonecutterMenu) state.delegate;
        if (index < 0 || index >= stonecutter.getVisibleRecipes().size() || stonecutter.getSelectedRecipeIndex() == index) {
            return false;
        }
        stonecutter.clickMenuButton(menu.getPlayer(), index);
        refresh(menu, WorkstationKind.STONECUTTING);
        return true;
    }

    public static boolean rename(MEStorageMenu menu, String name) {
        var state = state(menu, WorkstationKind.ANVIL);
        if (!canChange(state) || name == null || !state.delegate.slots.getFirst().hasItem()) return false;
        boolean changed = ((AnvilMenu) state.delegate).setItemName(name);
        if (changed) refresh(menu, WorkstationKind.ANVIL);
        return changed;
    }

    public static List<RecipeHolder<StonecutterRecipe>> recipes(MEStorageMenu menu) {
        var state = state(menu, WorkstationKind.STONECUTTING);
        if (state == null || menu.isClientSide() || !state.prepare()) return List.of();
        return ((StonecutterMenu) state.delegate).getVisibleRecipes().entries().stream()
                .map(entry -> entry.recipe().recipe().orElse(null))
                .filter(Objects::nonNull)
                .toList();
    }

    public static List<SelectableRecipe.SingleInputEntry<StonecutterRecipe>> recipeEntries(MEStorageMenu menu) {
        var state = state(menu, WorkstationKind.STONECUTTING);
        if (state == null || !state.prepare()) return List.of();
        if (!menu.isClientSide()) return ((StonecutterMenu) state.delegate).getVisibleRecipes().entries();
        // Client input synchronization must never invoke native result recomputation or clear the server preview.
        var input = state.delegate.slots.getFirst().getItem();
        if (input.isEmpty()) return List.of();
        return menu.getPlayer().level().recipeAccess().stonecutterRecipes().selectByInput(input).entries();
    }

    public static int selectedRecipeIndex(MEStorageMenu menu) {
        var state = state(menu, WorkstationKind.STONECUTTING);
        if (state == null) return -1;
        if (menu.isClientSide()) return state.clientSelectedIndex;
        if (!state.prepare()) return -1;
        return ((StonecutterMenu) state.delegate).getSelectedRecipeIndex();
    }

    public static @Nullable Identifier selectedRecipe(MEStorageMenu menu) {
        var state = state(menu, WorkstationKind.STONECUTTING);
        if (state == null) return null;
        if (menu.isClientSide()) return state.clientSelected;
        if (!state.prepare()) return null;
        var stonecutter = (StonecutterMenu) state.delegate;
        int index = stonecutter.getSelectedRecipeIndex();
        var entries = stonecutter.getVisibleRecipes().entries();
        if (index < 0 || index >= entries.size()) return null;
        return entries.get(index).recipe().recipe().map(holder -> holder.id().identifier()).orElse(null);
    }

    public static int anvilCost(MEStorageMenu menu) {
        var state = state(menu, WorkstationKind.ANVIL);
        if (state == null) return 0;
        if (menu.isClientSide()) return state.clientCost;
        return state.prepare() ? ((AnvilMenu) state.delegate).getCost() : 0;
    }

    public static void applyClientState(MEStorageMenu menu, @Nullable Identifier selectedRecipeId, int anvilCost) {
        applyClientState(menu, -1, selectedRecipeId, anvilCost, null);
    }

    public static void applyClientState(MEStorageMenu menu, int selectedRecipeIndex, @Nullable Identifier selectedRecipeId,
            int anvilCost, @Nullable Identifier selectedPatternId) {
        if (!menu.isClientSide()) return;
        var stonecutter = state(menu, WorkstationKind.STONECUTTING);
        if (stonecutter != null) {
            stonecutter.clientSelectedIndex = selectedRecipeIndex;
            stonecutter.clientSelected = selectedRecipeId;
        }
        var anvil = state(menu, WorkstationKind.ANVIL);
        if (anvil != null) anvil.clientCost = Math.max(0, anvilCost);
        var loom = state(menu, WorkstationKind.LOOM);
        if (loom != null) loom.clientPattern = selectedPatternId;
    }

    private static boolean canChange(@Nullable WorkstationState state) {
        if (state == null || state.menu.isClientSide()) return false;
        var player = state.menu.getPlayer();
        return player.isAlive() && !player.isSpectator() && player.containerMenu == state.menu
                && state.menu.stillValid(player) && MyotusAPI.terminalModules().isInstalled(state.menu, state.kind.card())
                && state.prepare();
    }

    private static @Nullable WorkstationState state(MEStorageMenu menu, WorkstationKind kind) {
        return MyotusAPI.terminalModules().getState(menu, kind.card(), WorkstationState.class).orElse(null);
    }

    private static final class WorkstationState {
        private final MEStorageMenu menu;
        private final WorkstationKind kind;
        private AbstractContainerMenu delegate;
        private Slot output;
        private int clientCost;
        private final TerminalModuleContainer storage;
        private Container inputs;
        private boolean syncingStorage;
        private long lastAppliedRevision;
        private AutoCloseable listenerHandle;
        private boolean synced;
        private int lastSelectedIndex = -1;
        private @Nullable Identifier lastSelected;
        private int lastCost;
        private int clientSelectedIndex = -1;
        private @Nullable Identifier clientSelected;
        private @Nullable Identifier lastPattern;
        private @Nullable Identifier clientPattern;
        private @Nullable MapId lastMap;

        private WorkstationState(MEStorageMenu menu, WorkstationKind kind) {
            this.menu = menu;
            this.kind = kind;
            storage = MyotusAPI.terminalModules().getOrCreateContainer(menu, kind.card(), kind.inputCount());
        }

        private void createDelegate() {
            if (delegate != null) return;
            var inventory = menu.getPlayerInventory();
            // Grindstone's NeoForge take hook consumes inputs inside this access callback.
            var access = menu.isClientSide() ? ContainerLevelAccess.NULL
                    : ContainerLevelAccess.create(menu.getPlayer().level(), menu.getPlayer().blockPosition());
            delegate = switch (kind) {
                case STONECUTTING -> new StonecutterMenu(menu.containerId, inventory, access) {
                    @Override
                    public void slotsChanged(Container container) {
                        if (!menu.isClientSide()) {
                            super.slotsChanged(container);
                            pushToStorage();
                        }
                    }
                };
                case ANVIL -> new AnvilMenu(menu.containerId, inventory, ContainerLevelAccess.NULL) {
                    private ItemStack previousInput = ItemStack.EMPTY;

                    @Override
                    public void slotsChanged(Container container) {
                        if (menu.isClientSide()) return;
                        ItemStack input = getSlot(0).getItem();
                        if (!ItemStack.matches(previousInput, input)) {
                            previousInput = input.copy();
                            // Vanilla AnvilScreen supplies this name on input changes; preserve it without that screen.
                            if (setItemName(input.isEmpty() ? "" : input.getHoverName().getString())) {
                                pushToStorage();
                                return;
                            }
                        }
                        super.slotsChanged(container);
                        pushToStorage();
                    }
                };
                case SMITHING -> new SmithingMenu(menu.containerId, inventory, access) {
                    @Override
                    public void slotsChanged(Container container) {
                        if (!menu.isClientSide()) {
                            super.slotsChanged(container);
                            pushToStorage();
                        }
                    }
                };
                case GRINDSTONE -> new GrindstoneMenu(menu.containerId, inventory, access) {
                    @Override
                    public void slotsChanged(Container container) {
                        if (!menu.isClientSide()) {
                            super.slotsChanged(container);
                            pushToStorage();
                        }
                    }
                };
                case LOOM -> new LoomMenu(menu.containerId, inventory, access) {
                    @Override
                    public void slotsChanged(Container container) {
                        if (!menu.isClientSide()) {
                            super.slotsChanged(container);
                            pushToStorage();
                        }
                    }
                };
                case CARTOGRAPHY -> new CartographyTableMenu(menu.containerId, inventory, access) {
                    @Override
                    public void slotsChanged(Container container) {
                        if (menu.isClientSide()) return;
                        // Vanilla leaves a prior result when the replacement map has no saved data.
                        if (MapItem.getSavedData(getSlot(0).getItem(), menu.getPlayer().level()) == null && getSlot(2).hasItem()) {
                            getSlot(2).set(ItemStack.EMPTY);
                        }
                        super.slotsChanged(container);
                        pushToStorage();
                    }
                };
            };
            output = delegate.slots.get(kind.inputCount());
            inputs = delegate.slots.getFirst().container;
        }

        private boolean prepare() {
            if (delegate == null && storage.isCardBound()) open();
            return delegate != null;
        }

        private void open() {
            if (menu.isClientSide() || !storage.isCardBound() || listenerHandle != null) return;
            createDelegate();
            listenerHandle = storage.addChangeListener(() -> { if (!syncingStorage) pullFromStorage(); });
            pullFromStorage();
        }

        private void pullFromStorage() {
            if (menu.isClientSide() || delegate == null) return;
            syncingStorage = true;
            try {
                for (int i = 0; i < kind.inputCount(); i++) inputs.setItem(i, storage.getItem(i).copy());
                lastAppliedRevision = storage.getRevision();
                delegate.slotsChanged(inputs);
            } finally {
                syncingStorage = false;
            }
        }

        private void pushToStorage() {
            if (menu.isClientSide() || syncingStorage || inputs == null) return;
            syncingStorage = true;
            try {
                for (int i = 0; i < kind.inputCount(); i++) storage.setItem(i, inputs.getItem(i).copy());
                storage.setChanged();
                lastAppliedRevision = storage.getRevision();
            } finally {
                syncingStorage = false;
            }
        }

        private void refreshStale() {
            if (!menu.isClientSide() && lastAppliedRevision != storage.getRevision()) pullFromStorage();
        }

        private void close() {
            if (delegate == null) return;
            if (listenerHandle != null) {
                try { listenerHandle.close(); } catch (Exception e) { throw new IllegalStateException(e); }
                listenerHandle = null;
            }
            syncingStorage = true;
            try {
                for (int i = 0; i < kind.inputCount(); i++) inputs.setItem(i, ItemStack.EMPTY);
                output.container.clearContent();
            } finally {
                syncingStorage = false;
            }
        }
    }

    /** Permanent menu slot; empty synchronization must not instantiate a vanilla workstation. */
    private static class DeferredSlot extends Slot {
        protected final WorkstationState state;
        private final int nativeIndex;

        private DeferredSlot(WorkstationState state, Container container, int index, int nativeIndex) {
            super(container, index, -10000, -10000);
            this.state = state;
            this.nativeIndex = nativeIndex;
        }

        protected final @Nullable Slot current() {
            return state.prepare() ? state.delegate.getSlot(nativeIndex) : null;
        }

        @Override public ItemStack getItem() {
            var slot = current();
            return slot == null ? ItemStack.EMPTY : slot.getItem();
        }

        @Override public void set(ItemStack stack) {
            if (state.menu.isClientSide() && !stack.isEmpty()) state.createDelegate();
            var slot = current();
            if (slot != null) {
                state.refreshStale();
                slot.set(stack);
            }
        }

        @Override public boolean mayPickup(Player player) {
            var slot = current();
            if (slot == null) return false;
            state.refreshStale();
            return slot.mayPickup(player);
        }

        @Override public int getMaxStackSize() {
            var slot = current();
            return slot == null ? super.getMaxStackSize() : slot.getMaxStackSize();
        }

        @Override public int getMaxStackSize(ItemStack stack) {
            var slot = current();
            return slot == null ? super.getMaxStackSize(stack) : slot.getMaxStackSize(stack);
        }

        @Override public void setChanged() {
            var slot = current();
            if (slot != null) slot.setChanged();
        }

        @Override public ItemStack remove(int amount) {
            var slot = current();
            if (slot == null) return ItemStack.EMPTY;
            state.refreshStale();
            return slot.remove(amount);
        }

        @Override public void onTake(Player player, ItemStack stack) {
            var slot = current();
            if (slot != null) slot.onTake(player, stack);
        }
    }

    private static final class InputSlot extends DeferredSlot {
        private final int index;

        private InputSlot(WorkstationState state, int index) {
            super(state, state.storage, index, index);
            this.index = index;
        }

        @Override public boolean mayPlace(ItemStack stack) {
            if (!state.storage.canPlaceItem(index, stack)) return false;
            if (state.menu.isClientSide()) state.createDelegate();
            var slot = current();
            if (slot == null) return false;
            state.refreshStale();
            return slot.mayPlace(stack);
        }
    }

    private static final class OutputSlot extends DeferredSlot {
        private OutputSlot(WorkstationState state) {
            super(state, new ResultContainer(), 0, state.kind.inputCount());
        }

        @Override
        public boolean mayPlace(ItemStack stack) { return false; }

        @Override
        public boolean mayPickup(Player player) {
            state.refreshStale();
            if (player != state.menu.getPlayer()) return false;
            if (!state.menu.isClientSide()) return super.mayPickup(player);
            // Smithing's selected recipe is server-owned. Client predictions use its authoritative preview.
            return hasItem() && (state.kind != WorkstationKind.ANVIL
                    || anvilCost(state.menu) > 0 && (player.hasInfiniteMaterials()
                            || player.experienceLevel >= anvilCost(state.menu)));
        }

        @Override
        public Optional<ItemStack> tryRemove(int amount, int limit, Player player) {
            state.refreshStale();
            int batch = getItem().getCount();
            if (amount <= 0 || batch == 0 || limit < batch) return Optional.empty();
            return super.tryRemove(batch, limit, player);
        }

        @Override
        public ItemStack safeTake(int amount, int limit, Player player) {
            state.refreshStale();
            if (amount < getItem().getCount()) return ItemStack.EMPTY;
            return super.safeTake(amount, limit, player);
        }

        @Override
        public ItemStack remove(int amount) {
            return !hasItem() || amount <= 0 || amount < getItem().getCount() ? ItemStack.EMPTY : super.remove(amount);
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            if (!state.menu.isClientSide() && state.prepare()) {
                state.refreshStale();
                state.output.onTake(player, stack);
                state.pushToStorage();
            }
        }

        @Override
        public void onQuickCraft(ItemStack oldStack, ItemStack newStack) {
            if (!state.menu.isClientSide() && state.prepare()) {
                state.refreshStale();
                state.output.onQuickCraft(oldStack, newStack);
                state.pushToStorage();
            }
        }
    }
}
