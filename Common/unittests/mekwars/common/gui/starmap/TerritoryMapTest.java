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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import mekwars.common.gui.starmap.TerritoryMap.Hex;
import mekwars.common.gui.starmap.TerritoryMap.World;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TerritoryMapTest {
    private static final Hex CENTER = new Hex(0, 0);

    private static World createWorld(Hex hex, Map<Integer, Double> shares) {
        return new World(hex.getCenter().getX(), hex.getCenter().getY(), shares);
    }

    @ParameterizedTest
    @CsvSource({ "0, 0, 0, 0", "14, 0, 0, 0", "0, 14, 0, 0", "0, 16, 0, 1", "26, 15, 1, 0", "26, -15, 1, -1",
                 "-26, 15, -1, 0", "-52, -30, -2, -1" })
    void positionsAreInTheNearestHex(double x, double y, int column, int row) {
        assertEquals(new Hex(column, row), TerritoryMap.findHex(x, y));
    }

    @ParameterizedTest
    @CsvSource({ "-3, 2", "0, 0", "5, -4" })
    void neighborsAreAsFarAwayAsAHexIsHigh(int column, int row) {
        Hex hex = new Hex(column, row);
        for (int side = 0; side < 6; side++) {
            Hex neighbor = hex.getNeighbor(side);
            assertEquals(TerritoryMap.HEX_SIZE, hex.getCenter().distance(neighbor.getCenter()), 0.001);
            assertEquals(hex, neighbor.getNeighbor((side + 3) % 6));
        }
    }

    @ParameterizedTest
    @CsvSource({ "0.6, 0.4, 60, '[1]'", "0.59, 0.41, 60, '[1, 2]'", "0.4, 0.6, 60, '[2]'", "0.5, 0.5, 50, '[1]'",
                 "0.3, 0.1, 75, '[1]'" })
    void aFactionNeedsTheMajorityOfTheInfluence(double first, double second, int majority, String owners) {
        TerritoryMap map = TerritoryMap.create(List.of(createWorld(CENTER, Map.of(1, first)),
              createWorld(CENTER, Map.of(2, second))), majority);

        assertEquals(owners, map.getOwners(CENTER).toString());
    }

    @Test
    void worldsWithoutInfluenceBelongToNobody() {
        TerritoryMap map = TerritoryMap.create(List.of(createWorld(CENTER, Map.of()),
              createWorld(new Hex(3, 3), Map.of(1, 0.0))), TerritoryMap.DEFAULT_MAJORITY);

        assertTrue(map.getTerritories().isEmpty());
        assertTrue(map.getLabels().isEmpty());
    }

    @Test
    void emptyHexesInsideATerritoryBelongToIt() {
        List<World> worlds = new ArrayList<>();
        for (int side = 0; side < 6; side++) {
            worlds.add(createWorld(CENTER.getNeighbor(side), Map.of(1, 1.0)));
        }

        TerritoryMap map = TerritoryMap.create(worlds, TerritoryMap.DEFAULT_MAJORITY);

        assertEquals(List.of(1), map.getOwners(CENTER));
        assertEquals(7, map.getLabels().getFirst().hexes());
        assertEquals(0, map.getLabels().getFirst().center().distance(CENTER.getCenter()), 0.001);
    }

    @Test
    void emptyHexesBetweenTwoFactionsStayEmpty() {
        List<World> worlds = new ArrayList<>();
        for (int side = 0; side < 6; side++) {
            worlds.add(createWorld(CENTER.getNeighbor(side), Map.of((side < 3) ? 1 : 2, 1.0)));
        }

        assertTrue(TerritoryMap.create(worlds, TerritoryMap.DEFAULT_MAJORITY).getOwners(CENTER).isEmpty());
    }

    @Test
    void disputedHexesAreATerritoryOfTheirOwn() {
        TerritoryMap map = TerritoryMap.create(List.of(createWorld(CENTER, Map.of(1, 0.5, 2, 0.5)),
              createWorld(CENTER.getNeighbor(1), Map.of(1, 1.0))), TerritoryMap.DEFAULT_MAJORITY);

        assertEquals(List.of(List.of(1), List.of(1, 2)),
              map.getTerritories().stream().map(TerritoryMap.Territory::owners).toList());
        assertFalse(map.getTerritories().getFirst().isDisputed());
        assertTrue(map.getTerritories().getLast().isDisputed());
    }
}
