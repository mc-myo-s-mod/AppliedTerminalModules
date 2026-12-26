package me.myogoo.appliedterminalmodules.integration.enderstorage;

import codechicken.enderstorage.api.Frequency;
import net.minecraft.server.level.ServerPlayer;

final class EnderStorageAccess {
    private EnderStorageAccess() {}

    static boolean owns(ServerPlayer player, Frequency frequency) {
        return player.getUUID().equals(frequency.getOwner());
    }

    static Frequency owned(ServerPlayer player, Frequency frequency) {
        return frequency.setOwner(player);
    }
}
