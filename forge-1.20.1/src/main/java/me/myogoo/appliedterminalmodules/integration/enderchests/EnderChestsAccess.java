package me.myogoo.appliedterminalmodules.integration.enderchests;

import net.minecraft.server.level.ServerPlayer;
import shetiphian.core.common.Function;
import shetiphian.enderchests.Configuration;

final class EnderChestsAccess {
    private EnderChestsAccess() {}

    static String getPlayerTeamId(ServerPlayer player) {
        return Function.getPlayerTeamID(player);
    }

    static boolean allowsPublicAccess() {
        var access = Configuration.ACCESS_SETTINGS;
        return access.allowPublicChests.get() && access.allowPublicBags.get();
    }

    static boolean allowsTeamAccess() {
        var access = Configuration.ACCESS_SETTINGS;
        return access.allowTeamChests.get() && access.allowTeamBags.get();
    }

    static boolean allowsPrivateAccess() {
        var access = Configuration.ACCESS_SETTINGS;
        return access.allowPersonalChests.get() && access.allowPersonalBags.get();
    }
}
