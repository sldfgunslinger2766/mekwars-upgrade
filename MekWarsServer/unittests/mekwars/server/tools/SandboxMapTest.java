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

package mekwars.server.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

/** Tests the free planets of a sandbox. */
class SandboxMapTest {
    /** The range of operations by default, in light-years */
    private static final double RANGE = 30;

    @Test
    void thereIsAWayBetweenAllFreePlanets() {
        for (int seed = 0; seed < 200; seed++) {
            List<SandboxMap.World> missing = new ArrayList<>(SandboxMap.create(10, 50, 20, new Random(seed)));
            assertEquals(10, missing.size());
            List<SandboxMap.World> reached = new ArrayList<>(List.of(missing.removeFirst()));
            for (int index = 0; index < reached.size(); index++) {
                SandboxMap.World world = reached.get(index);
                List<SandboxMap.World> near = missing.stream()
                      .filter(other -> Math.hypot(other.x() - world.x(), other.y() - world.y()) <= RANGE).toList();
                reached.addAll(near);
                missing.removeAll(near);
            }
            assertTrue(missing.isEmpty(), "seed " + seed + ": " + missing);
        }
    }
}
