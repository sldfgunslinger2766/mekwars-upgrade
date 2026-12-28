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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;

import mekwars.common.persistence.BinReader;
import mekwars.common.persistence.BinWriter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests saving terrains as text. */
class TerrainTextTest {
    private CampaignFixture campaign;

    @BeforeEach
    void createCampaign() {
        campaign = new CampaignFixture();
    }

    @AfterEach
    void restore() {
        campaign.close();
    }

    @Test
    void conditionsAreTheSameAfterSaving() {
        AdvancedTerrain terrain = conditions();

        AdvancedTerrain copy = new AdvancedTerrain(terrain.toStringPlanetaryConditions());

        assertEquals(terrain.toStringPlanetaryConditions(), copy.toStringPlanetaryConditions());
        assertEquals("Ice", copy.getDisplayName());
        assertEquals(0.8, copy.getGravity());
        assertNotEquals(new AdvancedTerrain().toString(), copy.toString());
    }

    @Test
    void conditionsAreTheSameAfterSendingThem() throws IOException {
        AdvancedTerrain terrain = conditions();
        StringWriter first = new StringWriter();
        terrain.binOut(new BinWriter(new PrintWriter(first, true)));

        AdvancedTerrain copy = new AdvancedTerrain();
        copy.binIn(new BinReader(new StringReader(first.toString())));
        StringWriter second = new StringWriter();
        copy.binOut(new BinWriter(new PrintWriter(second, true)));

        assertEquals(first.toString(), second.toString());
    }

    @Test
    void terrainIsTheSameAfterSaving() {
        Terrain terrain = new Terrain();
        terrain.setName("Hills");
        PlanetEnvironment environment = new PlanetEnvironment();
        environment.setName("Ridge");
        environment.setCraterProb(12);
        environment.setTheme("desert");
        environment.setFeature(TerrainFeature.JUNGLE_MIN_SPOTS, 7);
        terrain.getEnvironments().add(environment);

        Terrain copy = new Terrain(terrain.toString());

        assertEquals("Hills", copy.getName());
        assertEquals(terrain.toString(), copy.toString());
        assertEquals(7, copy.getEnvironments().getFirst().getFeature(TerrainFeature.JUNGLE_MIN_SPOTS));
    }

    @Test
    void theForecastNamesTheMostLikelyWind() {
        AdvancedTerrain terrain = new AdvancedTerrain();
        terrain.setLightWindChance(600);
        terrain.setModerateWindsChance(100);

        String forecast = terrain.WeatherForecast();

        assertTrue(forecast.contains("Wind:60.0%"), forecast);
    }

    private AdvancedTerrain conditions() {
        AdvancedTerrain terrain = new AdvancedTerrain();
        terrain.setDisplayName("Ice");
        terrain.setLowTemp(-40);
        terrain.setHighTemp(-5);
        terrain.setGravity(0.8);
        terrain.setNightChance(11);
        terrain.setNightTempMod(12);
        terrain.setMinVisibility(13);
        terrain.setMaxVisibility(14);
        terrain.setModerateRainFallChance(15);
        terrain.setModerateSnowFallChance(16);
        terrain.setHeavySnowfallChance(17);
        terrain.setLightRainfallChance(18);
        terrain.setHeavyRainfallChance(19);
        terrain.setModerateWindsChance(20);
        terrain.setStrongWindsChance(21);
        terrain.setStormWindsChance(22);
        terrain.setTornadoF13WindChance(23);
        terrain.setTornadoF4WindsChance(24);
        terrain.setDownPourChance(25);
        terrain.setLightSnowfallChance(26);
        terrain.setSleetChance(27);
        terrain.setIceStormChance(28);
        terrain.setLightHailChance(29);
        terrain.setHeavyHailChance(30);
        terrain.setLightFogChance(31);
        terrain.setHeavyFogChance(32);
        terrain.setDuskChance(33);
        terrain.setMoonLessNightChance(34);
        terrain.setPitchBlackNightChance(35);
        terrain.setEMIChance(36);
        terrain.setLightWindChance(37);
        return terrain;
    }

    @Test
    void theForecastNamesAStrongerWindOnlyIfItIsMoreLikely() {
        AdvancedTerrain terrain = new AdvancedTerrain();
        terrain.setLightWindChance(100);
        terrain.setModerateWindsChance(600);
        terrain.setStrongWindsChance(200);

        String forecast = terrain.WeatherForecast();

        assertTrue(forecast.contains("Wind:60.0%"), forecast);
    }

    @Test
    void picturesHaveCorrectPaths() {
        PlanetEnvironment environment = new PlanetEnvironment();
        environment.setHillyness(40);

        assertTrue(environment.toImageAbsolutePathDescription().contains("/data/images/hill1.gif'"));
        assertTrue(environment.toImageDescription().contains("<img src='data/images/hill1.gif'"));
    }

    @ParameterizedTest
    @CsvSource({"0, 3, 0, plain", "19, 3, 0, plain", "20, 3, 1, uneven", "50, 3, 2, hilly", "80, 3, 2, hilly",
          "81, 3, 3, mountainous", "75, 0, 0, plain"})
    void textAndPicturesShowTheSameHills(int hilliness, int range, int picture, String text) {
        PlanetEnvironment environment = new PlanetEnvironment();
        environment.setHillyness(hilliness);
        environment.setHillElevationRange(range);

        assertTrue(environment.toDescription().contains("The landscape is " + text));
        assertTrue(environment.toImageDescription().contains("hill" + picture + ".gif"));
        assertTrue(environment.toImageAbsolutePathDescription().contains("hill" + picture + ".gif"));
    }
}
