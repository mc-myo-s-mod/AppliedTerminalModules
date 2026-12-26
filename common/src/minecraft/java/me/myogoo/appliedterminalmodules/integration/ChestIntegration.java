package me.myogoo.appliedterminalmodules.integration;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/** Server-only adapters. Resolve permissions for the current viewer, even for an already bound card. */
public interface ChestIntegration {
    @Nullable ChestLink bind(ServerPlayer player, BlockEntity chest);
    @Nullable Container resolve(ServerPlayer player, ChestLink link);

    default void opened(Container inventory) {}
    default void closed(Container inventory) {}
}
