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

package mekwars.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Random;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the continents of a planet and the choice of one for a battle. */
class ContinentTest {
    private CampaignFixture campaign;
    private PlanetEnvironments environments;

    @BeforeEach
    void createPlanet() {
        campaign = new CampaignFixture();
        environments = new PlanetEnvironments();
    }

    @AfterEach
    void restore() {
        campaign.close();
    }

    @Test
    void theBiggestContinentAndTheSumOfSizes() {
        environments.add(continent("Plains", 30));
        Continent hills = continent("Hills", 70);
        environments.add(hills);

        assertSame(hills, environments.getBiggestEnvironment());
        assertEquals(100, environments.getTotalEnvironmentProbabilities());

        environments.remove("Hills");
        environments.remove("Ocean");
        assertEquals(1, environments.size());
    }

    @Test
    void onlyAllowedContinentsAreChosen() {
        Continent plains = continent("Plains", 1000);
        Continent hills = continent("Hills", 1);
        environments.add(plains);
        environments.add(hills);
        Random random = new Random(1);

        for (int i = 0; i < 20; i++) {
            assertSame(hills, environments.getRandomContinent(random, area -> area.getName().equals("Hills")));
        }
        assertNull(environments.getRandomContinent(random, area -> false));
    }

    @Test
    void aContinentWithoutSizeCanStillBeTheOnlyChoice() {
        Continent plains = continent("Plains", 0);
        environments.add(plains);

        assertSame(plains, environments.getRandomContinent(new Random(1), area -> true));
    }

    @Test
    void aContinentIsEqualToItself() {
        Continent plains = continent("Plains", 30);

        assertEquals(plains, plains);
    }

    private Continent continent(String name, int size) {
        Terrain terrain = new Terrain();
        terrain.setName(name);
        PlanetEnvironment environment = new PlanetEnvironment();
        environment.setName(name);
        environment.setEnvironmentalProb(1);
        terrain.getEnvironments().add(environment);
        return new Continent(size, terrain, new AdvancedTerrain());
    }

    @Test
    void continentsWithTheSameValuesAreEqual() {
        Continent plains = continent("Plains", 30);
        Continent copy = new Continent(30, plains.getEnvironment(), plains.getAdvancedTerrain());
        copy.setID(7);

        assertEquals(plains, copy);
        assertEquals(plains.hashCode(), copy.hashCode());
        assertNotEquals(plains, new Continent(31, plains.getEnvironment(), plains.getAdvancedTerrain()));
        assertNotEquals(plains, continent("Hills", 30));
        assertEquals(new Continent(0, null, null), new Continent(0, null, null));
    }
}
