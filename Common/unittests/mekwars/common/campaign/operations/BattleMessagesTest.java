/*
 * Copyright (C) 2026 The MegaMek Team. All Rights Reserved.
 *
 * This file is part of MekWars.
 *
 * MekWars is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License (GPL),
 * version 3 or (at your option) any later version,
 * as published by the Free Software Foundation.
 *
 * MekWars is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty
 * of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * A copy of the GPL should have been included with this project;
 * if not, see <https://www.gnu.org/licenses/>.
 *
 * NOTICE: The MegaMek organization is a non-profit group of volunteers
 * creating free software for the BattleTech community.
 *
 * MechWarrior, BattleMech, `Mech and AeroTech are registered trademarks
 * of The Topps Company, Inc. All Rights Reserved.
 *
 * Catalyst Game Labs and the Catalyst Game Labs logo are trademarks of
 * InMediaRes Productions, LLC.
 *
 * MechWarrior Copyright Microsoft Corporation. MekWars was created under
 * Microsoft's "Game Content Usage Rules"
 * <https://www.xbox.com/en-US/developers/rules> and it is not endorsed by or
 * affiliated with Microsoft.
 */

package mekwars.common.campaign.operations;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the messages with the ticket of a player and with the number of new maps. */
class BattleMessagesTest {
    @Test
    void playerReadsTheTicket() {
        BattleTicket sent = new BattleTicket("[Dedicated] Galax", "a1b2");

        assertEquals("BTK|[Dedicated] Galax|a1b2", sent.toMessage());
        assertEquals(sent, BattleTicket.parse("[Dedicated] Galax|a1b2"));
        assertEquals(new BattleTicket("Galax", ""), BattleTicket.parse("Galax"));
    }

    @Test
    void ticketsStayOutOfLogs() {
        assertEquals("BTK|Galax|<hidden>", BattleTicket.hideIn(new BattleTicket("Galax", "a1b2").toMessage()));
        assertEquals("BTR|Hanse|FIGHTER|<hidden>",
              BattleTicket.hideIn(new BattleRole("Hanse", BattleRole.Role.FIGHTER, "a1b2").toMessage()));
        assertEquals("CH|Hanse|Hello", BattleTicket.hideIn("CH|Hanse|Hello"));
    }

    @Test
    void hostReadsTheAllowance() {
        MapAllowance sent = new MapAllowance("Hanse", 12, 2);

        assertEquals("MRA|Hanse|12|2", sent.toMessage());
        assertEquals(sent, MapAllowance.parse("Hanse|12|2"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "Hanse", "Hanse|0", "Hanse|0|", "Hanse|0|many", "Hanse|0|-3" })
    void invalidAllowanceGivesNoNewMaps(String message) {
        assertEquals(new MapAllowance("Hanse", 0, 0), MapAllowance.parse(message));
    }
}
