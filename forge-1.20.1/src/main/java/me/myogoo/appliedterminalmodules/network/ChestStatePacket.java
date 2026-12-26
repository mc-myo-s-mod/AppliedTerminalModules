package me.myogoo.appliedterminalmodules.network;

import java.util.Optional;

import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.menu.ChestModuleProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Only the per-viewer access result and slot count. Minecraft synchronizes the items. */
public record ChestStatePacket(int menuId, String kind, int status) {
    static void register(SimpleChannel channel, int id) {
        channel.registerMessage(id, ChestStatePacket.class,
                (packet, buf) -> {
                    buf.writeVarInt(packet.menuId);
                    buf.writeUtf(packet.kind, 32);
                    buf.writeVarInt(packet.status);
                },
                buf -> new ChestStatePacket(buf.readVarInt(), buf.readUtf(32), buf.readVarInt()),
                (packet, supplier) -> {
                    var context = supplier.get();
                    context.enqueueWork(() -> Client.apply(packet));
                    context.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void send(ServerPlayer player, int menuId, String kind, int status) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ChestStatePacket(menuId, kind, status));
    }

    private static final class Client {
        static void apply(ChestStatePacket packet) {
            var player = Minecraft.getInstance().player;
            if (player != null && player.containerMenu instanceof MEStorageMenu menu && menu.containerId == packet.menuId) {
                ChestModuleProvider.syncClient(menu, packet.kind, packet.status);
            }
        }
    }
}
