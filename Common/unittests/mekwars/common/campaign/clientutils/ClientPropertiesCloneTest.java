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

package mekwars.common.campaign.clientutils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Set;

import org.junit.jupiter.api.Test;

/** Tests copies of the settings of a player. */
class ClientPropertiesCloneTest {
    @Test
    void copyIsIndependent() {
        ClientProperties original = new ClientProperties();
        original.setProperty("MAP_TAB", "yes");
        ClientProperties copy = (ClientProperties) original.clone();

        copy.setProperty("CHATCOLOR", "red");
        copy.setProperty("MAPTAB", "no");
        original.setProperty("CHAT_COLOR", "blue");

        assertEquals("yes", original.getProperty("MAPTAB"));
        assertEquals("no", copy.getProperty("MAP_TAB"));
        assertEquals("blue", original.getProperty("CHATCOLOR"));
        assertEquals("red", copy.getProperty("CHAT_COLOR"));
        assertNull(copy.getProperty("OTHER"));
        // a shared list of spellings would store the color of the original as CHATCOLOR
        assertEquals(Set.of("MAP_TAB", "CHAT_COLOR"), original.keySet());
        assertEquals(Set.of("MAP_TAB", "CHATCOLOR"), copy.keySet());
    }
}
