package me.myogoo.appliedterminalmodules.integration.enderstorage;

import codechicken.enderstorage.api.Frequency;
import codechicken.enderstorage.manager.EnderStorageManager;
import codechicken.enderstorage.storage.EnderItemStorage;
import codechicken.enderstorage.tile.TileEnderChest;
import codechicken.lib.colour.EnumColour;
import me.myogoo.appliedterminalmodules.integration.ChestIntegration;
import me.myogoo.appliedterminalmodules.integration.ChestLink;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

public final class EnderStorageIntegration implements ChestIntegration {
    private static final EnumColour[] COLOURS = EnumColour.values();

    @Override
    public @Nullable ChestLink bind(ServerPlayer player, BlockEntity chest) {
        if (!(chest instanceof TileEnderChest tile)) return null;
        Frequency frequency = tile.getFrequency();
        if (frequency.hasOwner() && !EnderStorageAccess.owns(player, frequency)) return null;
        var colours = frequency.toArray();
        StringBuilder code = new StringBuilder(3);
        for (var colour : colours) code.append(Character.forDigit(colour.ordinal(), 16));
        return new ChestLink(frequency.hasOwner() ? player.getUUID().toString() : ChestLink.PUBLIC, code.toString());
    }

    @Override
    public @Nullable Container resolve(ServerPlayer player, ChestLink link) {
        // Never fall back from a private address to the public channel of the same colours.
        if (!link.allows(player.getUUID()) || link.frequency().length() != 3) return null;
        var code = link.frequency();
        int left = Character.digit(code.charAt(0), 16);
        int middle = Character.digit(code.charAt(1), 16);
        int right = Character.digit(code.charAt(2), 16);
        if (left < 0 || middle < 0 || right < 0) return null;
        var frequency = new Frequency(COLOURS[left], COLOURS[middle], COLOURS[right]);
        if (!link.publicAccess()) frequency = EnderStorageAccess.owned(player, frequency);
        return EnderStorageManager.instance(false).getStorage(frequency, EnderItemStorage.TYPE);
    }

    @Override
    public void opened(Container inventory) { ((EnderItemStorage) inventory).openInventory(); }

    @Override
    public void closed(Container inventory) { ((EnderItemStorage) inventory).closeInventory(); }
}
