package me.myogoo.appliedterminalmodules.integration;

import java.util.EnumMap;

import me.myogoo.appliedterminalmodules.integration.dimstorage.DimStorageIntegration;
import me.myogoo.appliedterminalmodules.integration.enderstorage.EnderStorageIntegration;
import me.myogoo.appliedterminalmodules.menu.ChestModuleProvider;
import me.myogoo.myotus.api.MyotusAPI;
import org.jetbrains.annotations.Nullable;

public final class ChestIntegrations {
    private static final EnumMap<ChestKind, ChestIntegration> ADAPTERS = new EnumMap<>(ChestKind.class);

    private ChestIntegrations() {}

    public static void register() {
        for (var kind : ChestKind.values()) {
            if (!kind.card().isAvailable()) continue;
            // Keep optional classes out of field types and eager initializers on both physical sides.
            switch (kind) {
                case ENDER_STORAGE -> ADAPTERS.put(kind, new EnderStorageIntegration());
                case DIM_STORAGE -> ADAPTERS.put(kind, new DimStorageIntegration());
                case ENDER_CHESTS -> ADAPTERS.put(kind, EnderChestsSupport.create());
                case VANILLA -> { }
            }
            MyotusAPI.terminalModules().register(kind.card(), kind.semantic, new ChestModuleProvider(kind));
        }
    }

    public static @Nullable ChestIntegration get(ChestKind kind) {
        return ADAPTERS.get(kind);
    }
}
