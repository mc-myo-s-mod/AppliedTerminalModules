package me.myogoo.appliedterminalmodules.item;

import me.myogoo.appliedterminalmodules.integration.ChestLink;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

final class ChestData {
    private static final String KEY = "appliedterminalmodules:chest_v1";

    private ChestData() {}

    static @Nullable ChestLink read(ItemStack stack) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var tag = data.getCompoundOrEmpty(KEY);
        return ChestLink.parse(tag.getStringOr("owner", ""), tag.getStringOr("frequency", ""));
    }

    static void write(ItemStack stack, ChestLink link) {
        var tag = new CompoundTag();
        tag.putString("owner", link.owner());
        tag.putString("frequency", link.frequency());
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        data.put(KEY, tag);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
    }

    static void notify(ServerPlayer player, Component text) {
        player.sendOverlayMessage(text);
    }
}
