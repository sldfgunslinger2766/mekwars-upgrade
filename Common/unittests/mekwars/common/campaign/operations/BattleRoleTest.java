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

import mekwars.common.campaign.operations.BattleRole.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the message that tells a host what a player may do. */
class BattleRoleTest {
    @ParameterizedTest
    @EnumSource(Role.class)
    void hostReadsWhatTheServerSends(Role role) {
        BattleRole sent = new BattleRole("Hanse", role, "a1b2");

        assertEquals("BTR|Hanse|" + role + "|a1b2", sent.toMessage());
        assertEquals(sent, BattleRole.parse("Hanse|" + role + "|a1b2"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "Hanse", "Hanse|", "Hanse|FIGHTER", "Hanse|fighter|", "Hanse|2|" })
    void invalidMessageAdmitsNobody(String message) {
        assertEquals(new BattleRole("Hanse", Role.NONE, ""), BattleRole.parse(message));
    }

    @Test
    void emptyMessageIsHarmless() {
        assertEquals(Role.NONE, BattleRole.parse("").role());
    }
}
