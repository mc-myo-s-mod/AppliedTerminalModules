package me.myogoo.appliedterminalmodules.network;

import java.util.Optional;

import me.myogoo.appliedterminalmodules.menu.RestockModule;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;

public record RestockPacket(int containerId, int action, int index, int delta) {
    public static void register(SimpleChannel channel, int id) {
        channel.registerMessage(id, RestockPacket.class,
                (packet, buf) -> {
                    buf.writeVarInt(packet.containerId);
                    buf.writeVarInt(packet.action);
                    buf.writeVarInt(packet.index);
                    buf.writeVarInt(packet.delta);
                },
                buf -> new RestockPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()),
                (packet, supplier) -> {
                    var context = supplier.get();
                    context.enqueueWork(() -> {
                        var player = context.getSender();
                        if (player != null) {
                            RestockModule.handle(player, packet.containerId, packet.action, packet.index, packet.delta);
                        }
                    });
                    context.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
}
