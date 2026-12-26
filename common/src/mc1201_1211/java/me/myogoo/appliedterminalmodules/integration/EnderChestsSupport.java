package me.myogoo.appliedterminalmodules.integration;

import me.myogoo.appliedterminalmodules.integration.enderchests.EnderChestsIntegration;

final class EnderChestsSupport {
    static final boolean AVAILABLE = true;

    private EnderChestsSupport() {}

    static ChestIntegration create() {
        return new EnderChestsIntegration();
    }
}
