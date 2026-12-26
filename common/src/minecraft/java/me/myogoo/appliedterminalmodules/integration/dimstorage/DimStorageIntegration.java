package me.myogoo.appliedterminalmodules.integration.dimstorage;

import edivad.dimstorage.api.Frequency;
import edivad.dimstorage.storage.DimChestStorage;
import me.myogoo.appliedterminalmodules.integration.ChestIntegration;
import me.myogoo.appliedterminalmodules.integration.ChestLink;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

public final class DimStorageIntegration implements ChestIntegration {
    @Override
    public @Nullable ChestLink bind(ServerPlayer player, BlockEntity chest) {
        Frequency frequency = DimStorageAccess.frequency(player, chest);
        if (frequency == null || !frequency.canAccess(player)) return null;
        return new ChestLink(frequency.hasOwner() ? player.getUUID().toString() : ChestLink.PUBLIC,
                Integer.toString(DimStorageAccess.channel(frequency)));
    }

    @Override
    public @Nullable Container resolve(ServerPlayer player, ChestLink link) {
        int channel = link.channel();
        if (channel < 0 || !link.allows(player.getUUID())) return null;
        var frequency = link.publicAccess() ? new Frequency(channel) : new Frequency(player, channel);
        return frequency.canAccess(player) ? DimStorageAccess.storage(player, frequency) : null;
    }

    @Override
    public void opened(Container inventory) { ((DimChestStorage) inventory).openInventory(); }

    @Override
    public void closed(Container inventory) { ((DimChestStorage) inventory).closeInventory(); }
}
