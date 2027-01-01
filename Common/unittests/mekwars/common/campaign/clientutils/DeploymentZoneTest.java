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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import megamek.common.OffBoardDirection;
import megamek.common.Player;
import megamek.common.board.Board;
import megamek.common.board.Coords;
import megamek.common.loaders.MapSettings;
import mekwars.common.campaign.Buildings;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests where MegaMek lets players deploy in the zones of the campaign server. */
class DeploymentZoneTest {
    /** Two boards of 15 by 40 hexes next to each other */
    private static final int WIDTH = 30;
    private static final int HEIGHT = 40;

    private final MapSettings map = MapSettings.getInstance();
    private final Board board = new Board(WIDTH, HEIGHT);
    private final Player player = new Player(0, "Player");

    @BeforeEach
    void createMap() {
        map.setBoardSize(WIDTH / 2, HEIGHT);
        map.setMapSize(2, 1);
    }

    private boolean canDeploy(int x, int y) {
        return board.isLegalDeployment(new Coords(x, y), player);
    }

    @ParameterizedTest
    @CsvSource({ "11, 1, 6", "12, 2, 8", "13, 3, 6", "14, 4, 6", "15, 5, 6", "16, 6, 8", "17, 7, 6", "18, 8, 6" })
    void deepZonesAreAtTheSameEdgeButAFifthOfTheMapAway(int zone, int position, int offset) {
        DeploymentZone.assign(player, zone, map);
        assertTrue(DeploymentZone.isDeep(zone));
        assertEquals(position, player.getStartingPos());
        assertEquals(offset, player.getStartOffset());
    }

    @ParameterizedTest
    @ValueSource(ints = { Buildings.EDGE_UNKNOWN, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 19 })
    void otherZonesStayAsTheyAre(int zone) {
        player.setStartOffset(7);
        DeploymentZone.assign(player, zone, map);
        assertFalse(DeploymentZone.isDeep(zone));
        assertEquals(zone, player.getStartingPos());
        assertEquals(0, player.getStartOffset());
    }

    @Test
    void unitsDeployInThreeRowsAwayFromTheEdge() {
        DeploymentZone.assign(player, Buildings.NORTH_DEEP, map);
        assertFalse(canDeploy(15, 7));
        assertTrue(canDeploy(15, 8));
        assertTrue(canDeploy(15, 10));
        assertFalse(canDeploy(15, 11));

        DeploymentZone.assign(player, Buildings.SOUTH_DEEP, map);
        assertFalse(canDeploy(15, 28));
        assertTrue(canDeploy(15, 29));
        assertTrue(canDeploy(15, 31));
        assertFalse(canDeploy(15, 32));

        DeploymentZone.assign(player, Buildings.EAST_DEEP, map);
        assertTrue(canDeploy(21, 20));
        assertTrue(canDeploy(23, 20));
        assertFalse(canDeploy(24, 20));
    }

    /** MegaMek took the numbers of the server for zones on the map, so that nobody could deploy */
    @ParameterizedTest
    @ValueSource(ints = { 11, 12, 13, 14, 15, 16, 17, 18 })
    void everyDeepZoneHasPlaceForUnits(int zone) {
        DeploymentZone.assign(player, zone, map);
        int count = 0;
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                if (canDeploy(x, y)) {
                    count++;
                }
            }
        }
        assertTrue(count > WIDTH, "only " + count + " hexes");
    }

    @Test
    void unitsOffTheMapAreBehindTheZone() {
        assertEquals(OffBoardDirection.NORTH, DeploymentZone.getOffBoardDirection(Buildings.EDGE_UNKNOWN));
        assertEquals(OffBoardDirection.NORTH, DeploymentZone.getOffBoardDirection(Buildings.NORTHEAST_DEEP));
        assertEquals(OffBoardDirection.EAST, DeploymentZone.getOffBoardDirection(Buildings.EAST));
        assertEquals(OffBoardDirection.EAST, DeploymentZone.getOffBoardDirection(Buildings.EAST_DEEP));
        assertEquals(OffBoardDirection.SOUTH, DeploymentZone.getOffBoardDirection(Buildings.SOUTHWEST_DEEP));
        assertEquals(OffBoardDirection.WEST, DeploymentZone.getOffBoardDirection(Buildings.WEST_DEEP));
    }
}
