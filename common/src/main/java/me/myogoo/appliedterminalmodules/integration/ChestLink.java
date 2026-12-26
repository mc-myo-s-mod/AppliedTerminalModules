package me.myogoo.appliedterminalmodules.integration;

import java.util.UUID;

/** A channel address, never a copy of its contents. Owner is interpreted by the specific integration. */
public record ChestLink(String owner, String frequency) {
    public static final String PUBLIC = "all";

    public static ChestLink parse(String owner, String frequency) {
        if (owner == null || owner.length() > 128 || owner.isBlank()
                || frequency == null || frequency.length() > 10 || frequency.isEmpty()) return null;
        for (int i = 0; i < frequency.length(); i++) {
            char c = frequency.charAt(i);
            if (!(c >= '0' && c <= '9' || c >= 'A' && c <= 'F' || c >= 'a' && c <= 'f')) return null;
        }
        return new ChestLink(owner, frequency);
    }

    public boolean publicAccess() {
        return PUBLIC.equals(owner);
    }

    public boolean allows(UUID player) {
        return publicAccess() || player.toString().equals(owner);
    }

    public int channel() {
        try {
            int channel = Integer.parseInt(frequency);
            return channel >= 0 && Integer.toString(channel).equals(frequency) ? channel : -1;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }
}
