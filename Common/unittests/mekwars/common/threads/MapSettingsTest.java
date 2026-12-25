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

package mekwars.common.threads;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import megamek.common.board.Board;
import megamek.common.loaders.MapSettings;
import megamek.common.planetaryConditions.AtmosphericTaint;
import megamek.common.planetaryConditions.BlowingSand;
import megamek.common.planetaryConditions.PlanetaryConditions;
import megamek.common.units.Terrains;
import megamek.common.util.BoardUtilities;
import mekwars.common.AdvancedTerrain;
import mekwars.common.PlanetEnvironment;
import mekwars.common.TerrainFeature;
import org.junit.jupiter.api.Test;

/**
 * Tests that MegaMek gets the terrain and the conditions of a planet, and builds the map from them.
 */
class MapSettingsTest {

    @Test
    void generatedMapHasTheNewerTerrains() {
        PlanetEnvironment environment = new PlanetEnvironment();
        for (String terrain : new String[] { "JUNGLE", "SNOW", "TUNDRA" }) {
            environment.setFeature(TerrainFeature.valueOf(terrain + "_MIN_SPOTS"), 5);
            environment.setFeature(TerrainFeature.valueOf(terrain + "_MAX_SPOTS"), 6);
            environment.setFeature(TerrainFeature.valueOf(terrain + "_MIN_HEXES"), 4);
            environment.setFeature(TerrainFeature.valueOf(terrain + "_MAX_HEXES"), 5);
        }
        environment.setFeature(TerrainFeature.JUNGLE_ULTRA_PROB, 100);
        environment.setSandMinSpots(5);
        environment.setSandMaxSpots(6);
        environment.setSandMinHexes(4);
        environment.setSandMaxHexes(5);

        Board board = generate(environment);

        assertTrue(hasTerrain(board, Terrains.JUNGLE));
        assertTrue(hasTerrain(board, Terrains.SNOW));
        assertTrue(hasTerrain(board, Terrains.TUNDRA));
        assertTrue(hasTerrain(board, Terrains.SAND));
        assertFalse(hasTerrain(generate(new PlanetEnvironment()), Terrains.JUNGLE));
    }

    @Test
    void conditionsAreCopied() {
        AdvancedTerrain terrain = new AdvancedTerrain();
        terrain.setBlowingSand(BlowingSand.BLOWING_SAND);
        terrain.setAtmosphericTaint(AtmosphericTaint.TAINTED_FLAME);

        PlanetaryConditions conditions = ClientThread.createPlanetaryConditions(terrain);

        assertTrue(conditions.isBlowingSand());
        assertEquals(AtmosphericTaint.TAINTED_FLAME, conditions.getAtmosphericTaint());
    }

    private static Board generate(PlanetEnvironment environment) {
        MapSettings mapSettings = MapSettings.getInstance();
        mapSettings.setBoardSize(32, 34);
        ClientThread.applyEnvironment(mapSettings, environment);
        return BoardUtilities.generateRandom(mapSettings);
    }

    private static boolean hasTerrain(Board board, int terrain) {
        for (int x = 0; x < board.getWidth(); x++) {
            for (int y = 0; y < board.getHeight(); y++) {
                if (board.getHex(x, y).containsTerrain(terrain)) {
                    return true;
                }
            }
        }
        return false;
    }
}
