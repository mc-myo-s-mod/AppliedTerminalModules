package me.myogoo.appliedterminalmodules.network;

import java.util.Optional;

import me.myogoo.appliedterminalmodules.menu.CraftingRecipeTransfer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;

/** The server resolves the recipe, workstation kind and inputs. No item stacks cross the wire. */
public record TransferWorkstationRecipePacket(int containerId, ResourceLocation recipeId, boolean maxTransfer) {
    public static void register(SimpleChannel channel, int id) {
        channel.registerMessage(id, TransferWorkstationRecipePacket.class,
                (packet, buf) -> {
                    buf.writeVarInt(packet.containerId);
                    buf.writeResourceLocation(packet.recipeId);
                    buf.writeBoolean(packet.maxTransfer);
                },
                buf -> new TransferWorkstationRecipePacket(buf.readVarInt(), buf.readResourceLocation(), buf.readBoolean()),
                (packet, supplier) -> {
                    var context = supplier.get();
                    context.enqueueWork(() -> {
                        var player = context.getSender();
                        if (player != null) {
                            CraftingRecipeTransfer.transferWorkstation(player, packet.containerId, packet.recipeId, packet.maxTransfer);
                        }
                    });
                    context.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
}
