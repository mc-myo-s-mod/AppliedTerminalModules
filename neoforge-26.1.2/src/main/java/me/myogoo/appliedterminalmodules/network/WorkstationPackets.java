package me.myogoo.appliedterminalmodules.network;

import java.util.Optional;

import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import me.myogoo.appliedterminalmodules.menu.WorkstationModuleProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class WorkstationPackets {
    private WorkstationPackets() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("3");
        registrar.playToServer(SelectRecipe.TYPE, SelectRecipe.CODEC, (packet, context) -> {
            var menu = validMenu(context.player(), packet.containerId());
            if (menu != null) WorkstationModuleProvider.selectRecipeIndex(menu, packet.index());
        });
        registrar.playToServer(Rename.TYPE, Rename.CODEC, (packet, context) -> {
            var menu = validMenu(context.player(), packet.containerId());
            if (menu != null) WorkstationModuleProvider.rename(menu, packet.name());
        });
        registrar.playToServer(SelectPattern.TYPE, SelectPattern.CODEC, (packet, context) -> {
            var menu = validMenu(context.player(), packet.containerId());
            if (menu != null) WorkstationModuleProvider.selectPattern(menu, packet.patternId());
        });
        registrar.playToClient(State.TYPE, State.CODEC, (packet, context) -> {
            if (context.player().containerMenu instanceof MEStorageMenu menu
                    && menu.containerId == packet.containerId()) {
                WorkstationModuleProvider.applyClientState(menu, packet.selectedRecipeIndex(),
                        packet.selectedRecipe().orElse(null), packet.anvilCost(),
                        packet.selectedPattern().orElse(null));
            }
        });
    }

    private static MEStorageMenu validMenu(Player player, int containerId) {
        return player instanceof ServerPlayer serverPlayer && !serverPlayer.hasDisconnected()
                && player.isAlive() && !player.isSpectator()
                && player.containerMenu instanceof MEStorageMenu menu
                && menu.containerId == containerId && menu.isValidMenu() && menu.stillValid(player) ? menu : null;
    }

    public static void sync(MEStorageMenu menu) {
        if (menu.getPlayer() instanceof ServerPlayer player && player.containerMenu == menu
                && player.connection != null && player.connection.hasChannel(State.TYPE)) {
            PacketDistributor.sendToPlayer(player, new State(menu.containerId,
                    WorkstationModuleProvider.selectedRecipeIndex(menu),
                    Optional.ofNullable(WorkstationModuleProvider.selectedRecipe(menu)),
                    WorkstationModuleProvider.anvilCost(menu),
                    Optional.ofNullable(WorkstationModuleProvider.selectedPattern(menu))));
        }
    }

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> id(String name) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, name));
    }

    public record SelectRecipe(int containerId, int index) implements CustomPacketPayload {
        public static final Type<SelectRecipe> TYPE = id("select_stonecutting_recipe");
        public static final StreamCodec<RegistryFriendlyByteBuf, SelectRecipe> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SelectRecipe::containerId, ByteBufCodecs.VAR_INT,
                SelectRecipe::index, SelectRecipe::new);
        @Override public Type<SelectRecipe> type() { return TYPE; }
    }

    public record Rename(int containerId, String name) implements CustomPacketPayload {
        public static final Type<Rename> TYPE = id("rename_anvil_item");
        public static final StreamCodec<RegistryFriendlyByteBuf, Rename> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Rename::containerId, ByteBufCodecs.stringUtf8(50), Rename::name, Rename::new);
        @Override public Type<Rename> type() { return TYPE; }
    }

    public record SelectPattern(int containerId, Identifier patternId) implements CustomPacketPayload {
        public static final Type<SelectPattern> TYPE = id("select_loom_pattern");
        public static final StreamCodec<RegistryFriendlyByteBuf, SelectPattern> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, SelectPattern::containerId, Identifier.STREAM_CODEC,
                SelectPattern::patternId, SelectPattern::new);
        @Override public Type<SelectPattern> type() { return TYPE; }
    }

    public record State(int containerId, int selectedRecipeIndex, Optional<Identifier> selectedRecipe, int anvilCost,
            Optional<Identifier> selectedPattern) implements CustomPacketPayload {
        public static final Type<State> TYPE = id("workstation_state");
        public static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, State::containerId,
                ByteBufCodecs.VAR_INT, State::selectedRecipeIndex,
                ByteBufCodecs.optional(Identifier.STREAM_CODEC), State::selectedRecipe,
                ByteBufCodecs.VAR_INT, State::anvilCost,
                ByteBufCodecs.optional(Identifier.STREAM_CODEC), State::selectedPattern,
                State::new);
        @Override public Type<State> type() { return TYPE; }
    }
}
