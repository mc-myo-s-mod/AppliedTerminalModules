package me.myogoo.appliedterminalmodules.menu;

import java.util.ArrayList;
import java.util.List;

import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.integration.ChestKind;
import me.myogoo.myotus.api.MyotusAPI;
import me.myogoo.myotus.api.terminal.ITerminalModuleProvider;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Permanent indices: scrolling never reassigns an incoming click to another slot or frequency. */
public final class ChestModuleProvider implements ITerminalModuleProvider {
    public static final int UNBOUND = -1;
    public static final int DENIED = -2;

    private final ChestKind kind;

    public ChestModuleProvider(ChestKind kind) {
        this.kind = kind;
    }

    @Override
    public List<? extends Slot> createSlots(MEStorageMenu menu) {
        var view = new ChestView(menu, kind);
        List<Slot> slots = new ArrayList<>(view.getContainerSize());
        for (int i = 0; i < view.getContainerSize(); i++) {
            slots.add(new Slot(view, i, -10000, -10000) {
                @Override
                public boolean isActive() { return view.active(getContainerSlot()); }

                @Override
                public boolean mayPlace(ItemStack stack) { return view.canPlaceItem(getContainerSlot(), stack); }
            });
        }
        return slots;
    }

    private static ChestView view(MEStorageMenu menu, ChestKind kind) {
        var slots = MyotusAPI.terminalModules().slots(menu, kind.card());
        return slots.isEmpty() ? null : (ChestView) slots.get(0).container;
    }

    @Override
    public boolean isLayoutValid(MEStorageMenu menu) {
        var view = view(menu, kind);
        return view == null || view.refresh();
    }

    @Override
    public boolean canTakeItemForPickAll(MEStorageMenu menu, Slot slot, ItemStack carried) {
        // A double click elsewhere in this menu must not drain other chests or scrolled-out rows.
        return false;
    }

    @Override
    public void onMenuClose(MEStorageMenu menu) {
        var view = view(menu, kind);
        if (view != null) view.close();
    }

    public static void syncClient(MEStorageMenu menu, String id, int status) {
        if (!menu.isClientSide()) return;
        for (var kind : ChestKind.values()) {
            if (!kind.id.equals(id)) continue;
            var view = view(menu, kind);
            if (view != null) view.sync(status);
            return;
        }
    }

    public static int status(MEStorageMenu menu, ChestKind kind) {
        var view = view(menu, kind);
        return view == null ? 0 : view.status();
    }
}
