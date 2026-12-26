package me.myogoo.appliedterminalmodules.menu;

import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.integration.ChestIntegration;
import me.myogoo.appliedterminalmodules.integration.ChestIntegrations;
import me.myogoo.appliedterminalmodules.integration.ChestKind;
import me.myogoo.appliedterminalmodules.integration.ChestLink;
import me.myogoo.appliedterminalmodules.network.ChestStatePacket;
import me.myogoo.myotus.api.MyotusAPI;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Per viewer. Only the client owns a slot mirror. On the server the original inventory stays authoritative. */
final class ChestView implements Container {
    private final MEStorageMenu menu;
    private final ChestKind kind;
    private final int capacity;
    private final @Nullable ChestIntegration adapter;
    private final @Nullable SimpleContainer mirror;
    private @Nullable Container inventory;
    // Keep the first address for this menu ID, even across an empty-card tick.
    private @Nullable ChestLink attachedLink;
    private int status;
    private boolean closed;

    ChestView(MEStorageMenu menu, ChestKind kind) {
        this.menu = menu;
        this.kind = kind;
        capacity = kind == ChestKind.VANILLA ? 27 : 54;
        adapter = ChestIntegrations.get(kind);
        mirror = menu.isClientSide() ? new SimpleContainer(capacity) : null;
    }

    /** Runs before server slot synchronization, including a card changed in another viewer's menu. */
    boolean refresh() {
        if (closed || !(menu.getPlayer() instanceof ServerPlayer player) || player.containerMenu != menu) return true;
        var card = MyotusAPI.terminalCards().installedCard(menu, kind.card());
        if (card.isEmpty()) {
            detach();
            updateStatus(player, 0);
            return true;
        }
        if (player.isSpectator() || !player.isAlive() || player.hasDisconnected()) return false;
        var nextLink = kind == ChestKind.VANILLA ? null : kind.card().link(card.get());
        Container next = kind == ChestKind.VANILLA ? player.getEnderChestInventory()
                : adapter == null || nextLink == null ? null : adapter.resolve(player, nextLink);
        int count = next == null ? 0 : next.getContainerSize();
        if (count < 1 || count > capacity) next = null;
        // An inaccessible address has no slots. Invalidate the old menu before activating a different one.
        if (next != null && attachedLink != null && !attachedLink.equals(nextLink)) return false;
        if (inventory != null && next != inventory) return false;
        if (next != null && inventory == null) {
            attachedLink = nextLink;
            inventory = next;
            if (adapter != null) adapter.opened(next);
        }
        int unavailable = nextLink == null ? ChestModuleProvider.UNBOUND : ChestModuleProvider.DENIED;
        updateStatus(player, next == null ? unavailable : count);
        return true;
    }

    private void updateStatus(ServerPlayer player, int update) {
        if (status == update) return;
        status = update;
        ChestStatePacket.send(player, menu.containerId, kind.id, status);
    }

    int status() { return status; }

    void sync(int update) {
        if (mirror == null || update < ChestModuleProvider.DENIED || update > capacity) return;
        status = update;
        if (update <= 0) mirror.clearContent();
    }

    private void detach() {
        var old = inventory;
        inventory = null;
        if (old != null && adapter != null) adapter.closed(old);
    }

    void close() {
        closed = true;
        status = 0;
        detach();
    }

    boolean active(int slot) {
        if (slot < 0 || slot >= status || closed) return false;
        if (mirror != null) return true;
        if (!(menu.getPlayer() instanceof ServerPlayer player) || !stillValid(player) || inventory == null
                || slot >= inventory.getContainerSize()) return false;
        if (kind == ChestKind.VANILLA) {
            return inventory == player.getEnderChestInventory() && MyotusAPI.terminalCards().hasCard(menu, kind.card());
        }
        var card = MyotusAPI.terminalCards().installedCard(menu, kind.card());
        return card.isPresent() && adapter != null && attachedLink != null
                && attachedLink.equals(kind.card().link(card.get())) && adapter.resolve(player, attachedLink) == inventory;
    }

    @Override
    public boolean stillValid(Player player) {
        return !closed && player == menu.getPlayer() && player.containerMenu == menu && player.isAlive()
                && !player.isSpectator() && menu.isValidMenu();
    }

    @Override
    public int getContainerSize() { return capacity; }

    @Override
    public boolean isEmpty() {
        if (mirror != null) return mirror.isEmpty();
        return !active(0) || inventory.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        if (mirror != null) return mirror.getItem(slot);
        return active(slot) ? inventory.getItem(slot) : ItemStack.EMPTY;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return active(slot) && (mirror != null || inventory.canPlaceItem(slot, stack));
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (mirror != null) mirror.setItem(slot, stack);
        else if (active(slot)) inventory.setItem(slot, stack);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (mirror != null) return mirror.removeItem(slot, amount);
        return active(slot) ? inventory.removeItem(slot, amount) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        if (mirror != null) return mirror.removeItemNoUpdate(slot);
        return active(slot) ? inventory.removeItemNoUpdate(slot) : ItemStack.EMPTY;
    }

    @Override
    public int getMaxStackSize() {
        return inventory == null ? Container.super.getMaxStackSize() : inventory.getMaxStackSize();
    }

    @Override
    public void setChanged() {
        if (inventory != null) inventory.setChanged();
    }

    @Override
    public void clearContent() {
        // A menu cleanup must never clear the remote storage.
        if (mirror != null) mirror.clearContent();
    }
}
