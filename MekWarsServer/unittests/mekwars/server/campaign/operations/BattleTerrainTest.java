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

package mekwars.server.campaign.operations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Properties;
import java.util.Random;
import java.util.Set;

import mekwars.common.AdvancedTerrain;
import mekwars.common.Continent;
import mekwars.common.PlanetEnvironment;
import mekwars.common.PlanetEnvironments;
import mekwars.common.StaticMap;
import mekwars.common.Terrain;
import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import org.junit.jupiter.api.Test;

/** Tests when battles take place on the finished boards of a planet or an operation. */
class BattleTerrainTest {
    private static final String BOARD = "solaris/26x12 BorealReach";

    private final Random random = new Random(1);

    private static Operation createOperation(String... settings) {
        Properties parameters = new Properties();
        for (int index = 0; index + 1 < settings.length; index += 2) {
            parameters.setProperty(settings[index], settings[index + 1]);
        }
        return new Operation("Raid", new DefaultOperation(), parameters);
    }

    private static Terrain createHills() {
        PlanetEnvironment environment = new PlanetEnvironment();
        environment.setName("Hills");
        environment.setHillyness(77);
        Terrain hills = new Terrain();
        hills.setName("Hills");
        hills.getEnvironments().add(environment);
        return hills;
    }

    private static PlanetEnvironments createPlanet(Terrain... terrains) {
        PlanetEnvironments planet = new PlanetEnvironments();
        for (Terrain terrain : terrains) {
            planet.add(new Continent(10, terrain, new AdvancedTerrain()));
        }
        return planet;
    }

    /** Whether many battles include boards, generated maps or both */
    private Set<Boolean> findKinds(Operation operation, boolean useStaticMaps) {
        PlanetEnvironments planet = createPlanet(createHills(), StaticMap.createTerrain(BOARD));
        Set<Boolean> kinds = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            BattleTerrain terrain = BattleTerrain.choose(planet, operation, useStaticMaps, random);
            assertTrue(terrain.continent().getEnvironment().getEnvironments().contains(terrain.environment()));
            kinds.add(StaticMap.isBoard(terrain.environment()));
        }
        return kinds;
    }

    @Test
    void serverSettingDecidesAboutTheBoardsOfPlanets() {
        assertEquals(Set.of(true, false), findKinds(createOperation(), true));
        assertEquals(Set.of(false), findKinds(createOperation(), false));
    }

    @Test
    void buildingsAndOtherMediumsNeedAGeneratedMap() {
        assertEquals(Set.of(false), findKinds(createOperation("TotalBuildings", "3"), true));
        assertEquals(Set.of(false), findKinds(createOperation("MapMedium", "2"), true));
    }

    @Test
    void planetWithOnlyBoardsGetsAGeneratedMapIfTheyAreOff() {
        Terrain board = StaticMap.createTerrain(BOARD);

        BattleTerrain terrain = BattleTerrain.choose(createPlanet(board), createOperation(), false, random);

        assertFalse(terrain.environment().isStaticMap());
        assertTrue(board.getEnvironments().getFirst().isStaticMap());
    }

    @Test
    void operationMapReplacesTheTerrain() {
        Terrain hills = createHills();
        Operation operation = createOperation("UseOperationMap", "true", "MapName", BOARD, "BoardSizeX", "2");

        BattleTerrain terrain = BattleTerrain.choose(createPlanet(hills), operation, false, random);

        PlanetEnvironment environment = terrain.environment();
        assertTrue(StaticMap.isBoard(environment));
        assertEquals(BOARD, environment.getStaticMapName());
        assertEquals(26, environment.getXBoardSize());
        assertEquals(12, environment.getYBoardSize());
        assertEquals(2, environment.getXSize());
        assertEquals(1, environment.getYSize());
        assertFalse(hills.getEnvironments().getFirst().isStaticMap());
    }

    @Test
    void operationMapOnlyCountsIfItIsOn() {
        Terrain hills = createHills();
        BattleTerrain terrain = BattleTerrain.choose(createPlanet(hills), createOperation("MapName", BOARD), true,
              random);
        assertSame(hills.getEnvironments().getFirst(), terrain.environment());
    }

    @Test
    void generatedOperationMapUsesTheTerrainOfThePlanet() {
        Terrain hills = createHills();
        PlanetEnvironments planet = createPlanet(hills);

        BattleTerrain single = BattleTerrain.choose(planet, createOperation("UseOperationMap", "true"), true, random);
        assertSame(hills.getEnvironments().getFirst(), single.environment());

        BattleTerrain several = BattleTerrain.choose(planet, createOperation("UseOperationMap", "true", "BoardSizeY",
              "3", "MapSizeX", "30", "MapSizeY", "20"), true, random);
        assertFalse(StaticMap.isBoard(several.environment()));
        assertEquals(77, several.environment().getHillyness());
        assertEquals(3, several.environment().getYSize());
        assertEquals(30, several.environment().getXBoardSize());
    }

    @Test
    void planetWithoutTerrainGivesAFlatMap() {
        BattleTerrain terrain = BattleTerrain.choose(createPlanet(), createOperation(), true, random);
        assertEquals("Plains", new PlanetEnvironment(terrain.environment().toString()).getName());
    }
}
