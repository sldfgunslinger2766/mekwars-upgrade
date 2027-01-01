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
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Checks which worlds get factories for infantry. */
class InfantryWorldsTest {
    private static InfantryWorlds.World createWorld(String name, long population, Map<String, Integer> influence) {
        return new InfantryWorlds.World(name, population, influence);
    }

    /** The server needs the same to give the factories of a world to a faction. */
    @Test
    void ownerHasMostInfluenceAndAtLeastHalfOfIt() {
        assertEquals("A", createWorld("World", 1, Map.of("A", 100)).findOwner());
        assertEquals("A", createWorld("World", 1, Map.of("A", 50, "B", 30, "C", 20)).findOwner());
        assertNull(createWorld("World", 1, Map.of("A", 50, "B", 50)).findOwner());
        assertNull(createWorld("World", 1, Map.of("A", 40, "B", 30, "C", 30)).findOwner());
        assertNull(createWorld("World", 1, Map.of("A", 0)).findOwner());
        assertNull(createWorld("World", 1, Map.of()).findOwner());
    }

    @Test
    void factionsWithoutTheirCapitalGetTheirWorldWithMostPeople() {
        InfantryWorlds worlds = new InfantryWorlds(List.of(
              createWorld("Capital", 10, Map.of("Owner", 100)),
              createWorld("Larger", 99, Map.of("Owner", 100)),
              createWorld("Village", 1, Map.of("Exile", 100)),
              createWorld("Town", 5, Map.of("Exile", 100)),
              createWorld("Other Town", 5, Map.of("Exile", 100))),
              Map.of("Owner", "Capital", "Exile", "Larger", "Nomad", "Capital"));
        assertEquals(List.of(new InfantryWorlds.Site("Other Town", "Exile", InfantryWorlds.Reason.OWN_WORLD),
                    new InfantryWorlds.Site("Capital", "Owner", InfantryWorlds.Reason.CAPITAL)),
              worlds.findCapitals(List.of("Exile", "Nomad", "Owner")));
    }

    @Test
    void sharedWorldsAreTheLastChoiceAndGetOneFactory() {
        Map<String, Integer> shares = Map.of("First", 34, "Second", 33, "Rich", 33);
        InfantryWorlds worlds = new InfantryWorlds(List.of(
              createWorld("Shared", 100, shares),
              createWorld("Owned", 1, Map.of("Rich", 100))),
              Map.of("First", "Shared", "Rich", "Shared"));
        assertEquals(List.of(new InfantryWorlds.Site("Owned", "Rich", InfantryWorlds.Reason.OWN_WORLD),
                    new InfantryWorlds.Site("Shared", "First", InfantryWorlds.Reason.SHARED_WORLD)),
              worlds.findCapitals(List.of("First", "Rich", "Second")));
        // nobody owns the shared world, and the other one is not a faction of the campaign
        assertEquals(List.of(), worlds.findAll(List.of("First", "Second")));
        assertEquals(1, worlds.findAll(List.of("First", "Rich")).size());
    }
}
