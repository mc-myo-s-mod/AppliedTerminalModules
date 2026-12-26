package me.myogoo.appliedterminalmodules.network;

import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import me.myogoo.appliedterminalmodules.menu.ChestModuleProvider;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Only the per-viewer access result and slot count. Minecraft synchronizes the items. */
public record ChestStatePacket(int menuId, String kind, int status) implements CustomPacketPayload {
    private static final Type<ChestStatePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, "chest_state"));
    private static final StreamCodec<RegistryFriendlyByteBuf, ChestStatePacket> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChestStatePacket::menuId, ByteBufCodecs.stringUtf8(32), ChestStatePacket::kind,
            ByteBufCodecs.VAR_INT, ChestStatePacket::status, ChestStatePacket::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (packet, context) -> {
            if (context.player().containerMenu instanceof MEStorageMenu menu && menu.containerId == packet.menuId) {
                ChestModuleProvider.syncClient(menu, packet.kind, packet.status);
            }
        });
    }

    public static void send(ServerPlayer player, int menuId, String kind, int status) {
        PacketDistributor.sendToPlayer(player, new ChestStatePacket(menuId, kind, status));
    }

    @Override
    public Type<ChestStatePacket> type() { return TYPE; }
}
