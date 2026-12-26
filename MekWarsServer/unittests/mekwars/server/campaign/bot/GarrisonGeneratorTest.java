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

package mekwars.server.campaign.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Iterator;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

/** Tests how units are chosen for a battle value. */
class GarrisonGeneratorTest {
    @Test
    void reachesTheTarget() {
        Random random = new Random(1);
        for (int run = 0; run < 200; run++) {
            int target = 3000 + random.nextInt(9000);
            List<Integer> units = GarrisonGenerator.select(() -> 400 + random.nextInt(1800), Integer::intValue, target,
                  target / 20, 24);
            int sum = units.stream().mapToInt(Integer::intValue).sum();
            assertTrue(sum <= (target + (target / 20)), "too strong: " + sum + " for " + target);
        }
    }

    @Test
    void skipsWhatDoesNotFit() {
        Iterator<Integer> units = List.of(600, 900, 300, 100).iterator();
        assertEquals(List.of(600, 300, 100), GarrisonGenerator.select(units::next, Integer::intValue, 1000, 0, 24));
    }

    @Test
    void endsWithoutUnits() {
        assertTrue(GarrisonGenerator.<Integer>select(() -> null, Integer::intValue, 1000, 0, 24).isEmpty());
        assertEquals(3, GarrisonGenerator.select(() -> 1, Integer::intValue, 1000, 0, 3).size());
    }
}
