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

package mekwars.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Tests the settings of subfactions and the technicians of players. */
class SubFactionAndPlayerTest {
    @Test
    void settingsAreTheSameAfterSaving() {
        SubFaction subFaction = new SubFaction("Guards", "3");
        subFaction.setConfig("MinExp", "20");

        SubFaction copy = new SubFaction();
        copy.fromString(subFaction.toString());

        assertEquals("Guards", copy.getName());
        assertEquals("3", copy.getConfig("AccessLevel"));
        assertEquals("20", copy.getConfig("MinExp"));
    }

    @Test
    void missingSettingsHaveDefaults() {
        SubFaction subFaction = new SubFaction("Guards");
        subFaction.fromString("MinELO");

        assertEquals("0", subFaction.getConfig("MinELO"));
        assertEquals("true", subFaction.getConfig("CanBuyNewAssaultMek"));
        assertEquals("-1", subFaction.getConfig("NoSuchSetting"));
    }

    @Test
    void technicianCountIsNeverNegativeAndResetsThePay() {
        Player player = new Player();
        player.setCurrentTechPayment(500);
        player.addTechnicians(3);
        assertEquals(3, player.getTechnicians());
        assertEquals(-1, player.getCurrentTechPayment());

        player.addTechnicians(-10);
        assertEquals(0, player.getTechnicians());
    }
}
