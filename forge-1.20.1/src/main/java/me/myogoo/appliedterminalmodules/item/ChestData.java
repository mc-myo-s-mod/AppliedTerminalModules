package me.myogoo.appliedterminalmodules.item;

import me.myogoo.appliedterminalmodules.integration.ChestLink;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

final class ChestData {
    private static final String KEY = "appliedterminalmodules:chest_v1";

    private ChestData() {}

    static @Nullable ChestLink read(ItemStack stack) {
        var tag = stack.getTagElement(KEY);
        if (tag == null) return null;
        return ChestLink.parse(tag.getString("owner"), tag.getString("frequency"));
    }

    static void write(ItemStack stack, ChestLink link) {
        var tag = new CompoundTag();
        tag.putString("owner", link.owner());
        tag.putString("frequency", link.frequency());
        stack.getOrCreateTag().put(KEY, tag);
    }

    static void notify(ServerPlayer player, Component text) {
        player.displayClientMessage(text, true);
    }
}
