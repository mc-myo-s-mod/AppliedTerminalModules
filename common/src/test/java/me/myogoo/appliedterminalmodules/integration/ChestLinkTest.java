package me.myogoo.appliedterminalmodules.integration;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChestLinkTest {
    @Test
    void publicPrivateAndTeamAddressesStayDistinct() {
        var owner = UUID.randomUUID();
        var viewer = UUID.randomUUID();
        assertTrue(new ChestLink("all", "FFF").allows(viewer));
        var owned = new ChestLink(owner.toString(), "000");
        assertTrue(owned.allows(owner));
        assertFalse(owned.allows(viewer));
        assertFalse(new ChestLink("#builders", "000").allows(owner));
        assertFalse(new ChestLink("ALL", "000").publicAccess());
    }

    @Test
    void malformedDataCannotBeDisplayedAsAChannel() {
        for (var invalid : new String[] { "", " ", "FFF\n", "F:G", "12345678901", "-1", "１２３", "0/a" }) {
            assertNull(ChestLink.parse("all", invalid));
        }
        assertNull(ChestLink.parse(" ", "123"));
        assertNull(ChestLink.parse("a".repeat(129), "123"));
        assertNull(ChestLink.parse(null, "123"));
        assertNull(ChestLink.parse("all", null));
        assertEquals("0Af", ChestLink.parse("all", "0Af").frequency());
    }

    @Test
    void decimalChannelsNeverAliasColourCodesOrOverflow() {
        for (var invalid : new String[] { "000", "01", "fff", "-1", "+1", "2147483648" }) {
            assertEquals(-1, new ChestLink("all", invalid).channel());
        }
        assertEquals(0, new ChestLink("all", "0").channel());
        assertEquals(1024, new ChestLink("all", "1024").channel());
    }
}
