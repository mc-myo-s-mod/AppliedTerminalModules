package me.myogoo.appliedterminalmodules.integration;

import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import me.myogoo.appliedterminalmodules.init.ModItems;
import me.myogoo.appliedterminalmodules.item.ChestModuleItem;
import org.jetbrains.annotations.Nullable;

public enum ChestKind {
    VANILLA("ender_chest", null),
    ENDER_CHESTS("ender_chests", "enderchests"),
    ENDER_STORAGE("ender_storage", "enderstorage"),
    DIM_STORAGE("dim_storage", "dimstorage");

    public final String id;
    public final @Nullable String mod;
    public final SlotSemantic semantic;

    ChestKind(String id, @Nullable String mod) {
        this.id = id;
        this.mod = mod;
        semantic = SlotSemantics.register("appliedterminalmodules_" + id, false);
    }

    public boolean supported() {
        return this != ENDER_CHESTS || EnderChestsSupport.AVAILABLE;
    }

    public ChestModuleItem card() {
        return switch (this) {
            case VANILLA -> ModItems.ENDER_CHEST_MODULE.get();
            case ENDER_CHESTS -> ModItems.ENDER_CHESTS_MODULE.get();
            case ENDER_STORAGE -> ModItems.ENDER_STORAGE_MODULE.get();
            case DIM_STORAGE -> ModItems.DIM_STORAGE_MODULE.get();
        };
    }
}
