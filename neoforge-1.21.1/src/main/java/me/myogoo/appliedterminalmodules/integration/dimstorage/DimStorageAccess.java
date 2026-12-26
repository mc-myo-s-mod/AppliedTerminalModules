package me.myogoo.appliedterminalmodules.integration.dimstorage;

import edivad.dimstorage.api.Frequency;
import edivad.dimstorage.blockentities.BlockEntityDimChest;
import edivad.dimstorage.manager.DimStorageManager;
import edivad.dimstorage.storage.DimChestStorage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

final class DimStorageAccess {
    private DimStorageAccess() {}

    static @Nullable Frequency frequency(ServerPlayer player, BlockEntity chest) {
        return chest instanceof BlockEntityDimChest tile && tile.canAccess(player) ? tile.getFrequency() : null;
    }

    static int channel(Frequency frequency) {
        return frequency.channel();
    }

    static @Nullable DimChestStorage storage(ServerPlayer player, Frequency frequency) {
        var manager = DimStorageManager.instance(player.level());
        return manager.getStorage(player.registryAccess(), frequency, "item") instanceof DimChestStorage chest ? chest : null;
    }
}
