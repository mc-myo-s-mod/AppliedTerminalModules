package me.myogoo.appliedterminalmodules.menu;

import appeng.menu.SlotSemantic;
import me.myogoo.appliedterminalmodules.init.ModItems;
import net.minecraft.world.item.Item;

public enum WorkstationKind {
    STONECUTTING, ANVIL, SMITHING, GRINDSTONE, LOOM, CARTOGRAPHY;

    public Item card() {
        return switch (this) {
            case STONECUTTING -> ModItems.STONECUTTING_MODULE.get();
            case ANVIL -> ModItems.ANVIL_MODULE.get();
            case SMITHING -> ModItems.SMITHING_MODULE.get();
            case GRINDSTONE -> ModItems.GRINDSTONE_MODULE.get();
            case LOOM -> ModItems.LOOM_MODULE.get();
            case CARTOGRAPHY -> ModItems.CARTOGRAPHY_MODULE.get();
        };
    }

    public SlotSemantic semantic() {
        return switch (this) {
            case STONECUTTING -> ModuleSemantics.STONECUTTING;
            case ANVIL -> ModuleSemantics.ANVIL;
            case SMITHING -> ModuleSemantics.SMITHING;
            case GRINDSTONE -> ModuleSemantics.GRINDSTONE;
            case LOOM -> ModuleSemantics.LOOM;
            case CARTOGRAPHY -> ModuleSemantics.CARTOGRAPHY;
        };
    }

    public int inputCount() {
        return switch (this) {
            case STONECUTTING -> 1;
            case ANVIL, GRINDSTONE, CARTOGRAPHY -> 2;
            case SMITHING, LOOM -> 3;
        };
    }
}
