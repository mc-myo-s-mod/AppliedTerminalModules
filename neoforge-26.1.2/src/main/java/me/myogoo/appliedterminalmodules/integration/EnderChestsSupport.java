package me.myogoo.appliedterminalmodules.integration;

final class EnderChestsSupport {
    static final boolean AVAILABLE = false;

    private EnderChestsSupport() {}

    static ChestIntegration create() {
        throw new IllegalStateException("No EnderChests release for 26.1.2");
    }
}
