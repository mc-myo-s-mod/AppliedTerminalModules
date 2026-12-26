package me.myogoo.appliedterminalmodules.network;

import java.util.Optional;

import appeng.menu.me.common.MEStorageMenu;
import me.myogoo.appliedterminalmodules.menu.WorkstationModuleProvider;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class WorkstationPackets {
    private WorkstationPackets() {}

    public static void register(SimpleChannel channel, int startId) {
        channel.registerMessage(startId, SelectRecipe.class,
                (packet, buf) -> {
                    buf.writeVarInt(packet.containerId);
                    buf.writeResourceLocation(packet.recipeId);
                },
                buf -> new SelectRecipe(buf.readVarInt(), buf.readResourceLocation()),
                (packet, supplier) -> {
                    var context = supplier.get();
                    context.enqueueWork(() -> {
                        var menu = validMenu(context.getSender(), packet.containerId);
                        if (menu != null) WorkstationModuleProvider.selectRecipe(menu, packet.recipeId);
                    });
                    context.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        channel.registerMessage(startId + 1, Rename.class,
                (packet, buf) -> {
                    buf.writeVarInt(packet.containerId);
                    buf.writeUtf(packet.name, 50);
                },
                buf -> new Rename(buf.readVarInt(), buf.readUtf(50)),
                (packet, supplier) -> {
                    var context = supplier.get();
                    context.enqueueWork(() -> {
                        var menu = validMenu(context.getSender(), packet.containerId);
                        if (menu != null) WorkstationModuleProvider.rename(menu, packet.name);
                    });
                    context.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        channel.registerMessage(startId + 2, SelectPattern.class,
                (packet, buf) -> {
                    buf.writeVarInt(packet.containerId);
                    buf.writeResourceLocation(packet.patternId);
                },
                buf -> new SelectPattern(buf.readVarInt(), buf.readResourceLocation()),
                (packet, supplier) -> {
                    var context = supplier.get();
                    context.enqueueWork(() -> {
                        var menu = validMenu(context.getSender(), packet.containerId);
                        if (menu != null) WorkstationModuleProvider.selectPattern(menu, packet.patternId);
                    });
                    context.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        channel.registerMessage(startId + 3, State.class,
                (packet, buf) -> {
                    buf.writeVarInt(packet.containerId);
                    buf.writeOptional(packet.selectedRecipe, FriendlyByteBuf::writeResourceLocation);
                    buf.writeVarInt(packet.anvilCost);
                    buf.writeOptional(packet.selectedPattern, FriendlyByteBuf::writeResourceLocation);
                },
                buf -> new State(buf.readVarInt(),
                        buf.readOptional(FriendlyByteBuf::readResourceLocation),
                        buf.readVarInt(),
                        buf.readOptional(FriendlyByteBuf::readResourceLocation)),
                (packet, supplier) -> {
                    var context = supplier.get();
                    context.enqueueWork(() -> {
                        if (FMLEnvironment.dist.isClient()) ClientHandler.handle(packet);
                    });
                    context.setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private static MEStorageMenu validMenu(Player player, int containerId) {
        return player instanceof ServerPlayer serverPlayer && !serverPlayer.hasDisconnected()
                && player.isAlive() && !player.isSpectator()
                && player.containerMenu instanceof MEStorageMenu menu
                && menu.containerId == containerId && menu.isValidMenu() && menu.stillValid(player) ? menu : null;
    }

    public static void sync(MEStorageMenu menu) {
        if (menu.getPlayer() instanceof ServerPlayer player && player.containerMenu == menu) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new State(menu.containerId,
                    Optional.ofNullable(WorkstationModuleProvider.selectedRecipe(menu)),
                    WorkstationModuleProvider.anvilCost(menu),
                    Optional.ofNullable(WorkstationModuleProvider.selectedPattern(menu))));
        }
    }

    private static final class ClientHandler {
        private static void handle(State packet) {
            var player = Minecraft.getInstance().player;
            if (player != null && player.containerMenu instanceof MEStorageMenu menu
                    && menu.containerId == packet.containerId()) {
                WorkstationModuleProvider.applyClientState(menu, packet.selectedRecipe().orElse(null), packet.anvilCost(),
                        packet.selectedPattern().orElse(null));
            }
        }
    }

    public record SelectRecipe(int containerId, ResourceLocation recipeId) {}

    public record Rename(int containerId, String name) {}

    public record SelectPattern(int containerId, ResourceLocation patternId) {}

    public record State(int containerId, Optional<ResourceLocation> selectedRecipe, int anvilCost,
            Optional<ResourceLocation> selectedPattern) {}
}
