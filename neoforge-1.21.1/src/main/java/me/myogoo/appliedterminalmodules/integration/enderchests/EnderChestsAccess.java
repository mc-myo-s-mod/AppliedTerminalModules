package me.myogoo.appliedterminalmodules.integration.enderchests;

import net.minecraft.server.level.ServerPlayer;
import shetiphian.core.common.Helpers;
import shetiphian.enderchests.Configs;

final class EnderChestsAccess {
    private EnderChestsAccess() {}

    static String getPlayerTeamId(ServerPlayer player) {
        return Helpers.getPlayerTeamID(player);
    }

    static boolean allowsPublicAccess() {
        var access = Configs.ACCESS_SETTINGS;
        return access.allowPublicChests.get() && access.allowPublicBags.get();
    }

    static boolean allowsTeamAccess() {
        var access = Configs.ACCESS_SETTINGS;
        return access.allowTeamChests.get() && access.allowTeamBags.get();
    }

    static boolean allowsPrivateAccess() {
        var access = Configs.ACCESS_SETTINGS;
        return access.allowPersonalChests.get() && access.allowPersonalBags.get();
    }
}
