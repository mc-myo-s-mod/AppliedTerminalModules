package me.myogoo.appliedterminalmodules.network;

import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import me.myogoo.appliedterminalmodules.menu.RestockModule;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record RestockPacket(int containerId, int action, int index, int delta) implements CustomPacketPayload {
    public static final Type<RestockPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            AppliedTerminalModules.MOD_ID, "restock"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RestockPacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RestockPacket::containerId, ByteBufCodecs.VAR_INT, RestockPacket::action,
            ByteBufCodecs.VAR_INT, RestockPacket::index, ByteBufCodecs.VAR_INT, RestockPacket::delta, RestockPacket::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (packet, context) ->
                RestockModule.handle(context.player(), packet.containerId(), packet.action(), packet.index(), packet.delta()));
    }

    @Override public Type<RestockPacket> type() { return TYPE; }
}
