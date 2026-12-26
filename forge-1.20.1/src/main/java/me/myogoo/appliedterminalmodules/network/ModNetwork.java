package me.myogoo.appliedterminalmodules.network;

import me.myogoo.appliedterminalmodules.AppliedTerminalModules;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL = "4";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(AppliedTerminalModules.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static boolean registered;

    private ModNetwork() {}

    public static void register() {
        if (registered) return;
        registered = true;
        int id = 0;
        TransferCraftingRecipePacket.register(CHANNEL, id++);
        TransferWorkstationRecipePacket.register(CHANNEL, id++);
        RestockPacket.register(CHANNEL, id++);
        ChestStatePacket.register(CHANNEL, id++);
        WorkstationPackets.register(CHANNEL, id);
    }
}
