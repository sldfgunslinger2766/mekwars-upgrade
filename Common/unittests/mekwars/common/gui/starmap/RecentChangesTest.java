/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.common.gui.starmap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import mekwars.common.Influences;
import org.junit.jupiter.api.Test;

class RecentChangesTest {
    private final Map<Integer, Influences> changes = new ConcurrentHashMap<>();
    private final RecentChanges recentChanges = new RecentChanges(changes, 2);

    @Test
    void changesAreForgottenAfterTheyWereSeen() {
        changes.put(1, new Influences());

        recentChanges.countSeen();
        changes.put(2, new Influences());
        recentChanges.countSeen();
        assertEquals(Set.of(1, 2), changes.keySet());

        recentChanges.countSeen();
        assertEquals(Set.of(2), changes.keySet());

        recentChanges.countSeen();
        assertTrue(changes.isEmpty());
    }

    @Test
    void aWorldThatChangesAgainStartsAnew() {
        changes.put(1, new Influences());
        recentChanges.countSeen();
        recentChanges.countSeen();

        changes.put(1, new Influences());
        recentChanges.countSeen();
        recentChanges.countSeen();
        assertEquals(Set.of(1), changes.keySet());

        recentChanges.countSeen();
        assertTrue(changes.isEmpty());
    }
}
