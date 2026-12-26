package me.myogoo.appliedterminalmodules.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import appeng.api.implementations.menuobjects.ItemMenuHost;
import appeng.api.networking.energy.IEnergySource;
import appeng.api.networking.security.IActionHost;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageHelper;
import appeng.items.storage.ViewCellItem;
import appeng.me.helpers.ActionHostEnergySource;
import appeng.menu.SlotSemantics;
import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.myotus.api.MyotusAPI;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Ghost templates live on the card; only the explicit fill action moves real items. */
public final class RestockModule {
    public static final int SIZE = 9;
    public static final int MAX_TARGET = 2304;
    public static final int CONFIGURE = 0, CLEAR = 1, ADJUST = 2, FILL = 3;
    private static final String DATA_KEY = "appliedterminalmodules:restock";

    public record Entry(ItemStack template, int target) {}

    private RestockModule() {}

    public static ItemStack cardSnapshot(MEStorageMenu menu) {
        return MyotusAPI.terminalCards().installedCard(menu, ModItems.RESTOCK_MODULE.get()).orElse(ItemStack.EMPTY);
    }

    public static List<Entry> entries(MEStorageMenu menu) {
        return entries(menu, cardSnapshot(menu));
    }

    public static List<Entry> entries(MEStorageMenu menu, ItemStack card) {
        var list = card
                .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getListOrEmpty(DATA_KEY);
        var ops = menu.getPlayer().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var entries = new ArrayList<Entry>(SIZE);
        for (int i = 0; i < SIZE; i++) {
            var data = i < list.size() ? list.getCompoundOrEmpty(i) : new CompoundTag();
            int target = data.getIntOr("target", 0);
            var template = target >= 1 && target <= MAX_TARGET
                    ? data.read("item", ItemStack.CODEC, ops).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
            if (!template.isEmpty()) template.setCount(1);
            entries.add(new Entry(template, template.isEmpty() ? 0 : target));
        }
        return entries;
    }

    public static int count(MEStorageMenu menu, ItemStack template) {
        if (template.isEmpty()) return 0;
        return menu.getPlayerInventory().getNonEquipmentItems().stream()
                .filter(stack -> ItemStack.isSameItemSameComponents(stack, template)).mapToInt(ItemStack::getCount).sum();
    }

    public static void handle(Player player, int containerId, int action, int index, int delta) {
        if (!(player.containerMenu instanceof MEStorageMenu menu) || menu.containerId != containerId
                || menu.getPlayer() != player) return;
        var cards = MyotusAPI.terminalCards();
        var module = ModItems.RESTOCK_MODULE.get();
        if (action == FILL) {
            if (index != 0 || delta != 0 || !cards.canEditInstalledCard(menu, module)) return;
            int supplied = fill(menu);
            player.sendOverlayMessage(Component.translatable("gui.appliedterminalmodules.restock.result", supplied));
            return;
        }
        if (index < 0 || index >= SIZE) return;
        cards.updateInstalledCard(menu, module, card -> configure(menu, card, action, index, delta));
    }

    private static void configure(MEStorageMenu menu, ItemStack card, int action, int index, int delta) {
        var entries = entries(menu, card);
        var entry = entries.get(index);
        switch (action) {
            case CONFIGURE -> {
                var carried = menu.getCarried();
                if (delta != 0 || carried.isEmpty() || carried.is(ModItems.RESTOCK_MODULE.get())) return;
                entries.set(index, new Entry(carried.copyWithCount(1), Math.clamp(carried.getCount(), 1, MAX_TARGET)));
            }
            case CLEAR -> {
                if (delta != 0) return;
                entries.set(index, new Entry(ItemStack.EMPTY, 0));
            }
            case ADJUST -> {
                if (entry.template().isEmpty() || delta != -64 && delta != -1 && delta != 1 && delta != 64) return;
                entries.set(index, new Entry(entry.template(), Math.clamp(entry.target() + delta, 1, MAX_TARGET)));
            }
            default -> { return; }
        }
        var ops = menu.getPlayer().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var saved = new ListTag();
        for (var value : entries) {
            var tag = new CompoundTag();
            if (!value.template().isEmpty()) {
                tag.store("item", ItemStack.CODEC, ops, value.template());
                tag.putInt("target", value.target());
            }
            saved.add(tag);
        }
        var data = card.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        data.put(DATA_KEY, saved);
        card.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    }

    private static int fill(MEStorageMenu menu) {
        var host = menu.getHost();
        if (!host.getLinkStatus().connected()) return 0;
        var storage = host.getInventory();
        IEnergySource energy = host instanceof IEnergySource source ? source
                : host instanceof IActionHost actionHost ? new ActionHostEnergySource(actionHost) : IEnergySource.empty();
        var filter = ViewCellItem.createItemFilter(menu.getViewCells());
        var destinations = Stream.concat(menu.getSlots(SlotSemantics.PLAYER_HOTBAR).stream(),
                menu.getSlots(SlotSemantics.PLAYER_INVENTORY).stream()).toList();
        int supplied = 0;
        for (var entry : entries(menu)) {
            var key = AEItemKey.of(entry.template());
            if (key == null || !menu.isKeyVisible(key) || filter != null && !filter.isListed(key)) continue;
            int missing = entry.target() - count(menu, entry.template());
            for (int pass = 0; pass < 2 && missing > 0; pass++) {
                for (var slot : destinations) {
                    if (missing <= 0) break;
                    if (menu.isPlayerInventorySlotLocked(slot.getContainerSlot()) || !slot.isActive()
                            || !slot.mayPlace(entry.template())) continue;
                    var current = slot.getItem();
                    if (host instanceof ItemMenuHost<?> itemHost && !current.isEmpty() && current == itemHost.getItemStack()) continue;
                    if (pass == 0 ? current.isEmpty() || !key.matches(current) : !current.isEmpty()) continue;
                    int room = Math.min(key.getMaxStackSize(), slot.getMaxStackSize(entry.template())) - current.getCount();
                    if (room <= 0) continue;
                    int extracted = (int) StorageHelper.poweredExtraction(energy, storage, key,
                            Math.min(missing, room), menu.getActionSource());
                    if (extracted == 0) break;
                    slot.setByPlayer(key.toStack(current.getCount() + extracted));
                    missing -= extracted;
                    supplied += extracted;
                }
            }
        }
        return supplied;
    }
}
