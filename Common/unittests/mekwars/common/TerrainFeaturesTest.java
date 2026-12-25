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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.Random;

import megamek.common.planetaryConditions.AtmosphericTaint;
import megamek.common.planetaryConditions.BlowingSand;
import megamek.common.planetaryConditions.Wind;
import mekwars.common.persistence.BinReader;
import mekwars.common.persistence.BinWriter;
import org.junit.jupiter.api.Test;

/**
 * Tests that the newer terrain types and planetary conditions reach the client, also if one side is older.
 */
class TerrainFeaturesTest {

    private static PlanetEnvironment createEnvironment() {
        PlanetEnvironment environment = new PlanetEnvironment();
        environment.setName("Test");
        environment.setTheme("");
        environment.setStaticMapName("");
        environment.setSandMinSpots(1);
        environment.setSandMaxSpots(2);
        environment.setPlantedFieldMaxHexes(9);
        for (TerrainFeature feature : TerrainFeature.values()) {
            environment.setFeature(feature, 10 + feature.ordinal());
        }
        return environment;
    }

    private static void assertSameValues(PlanetEnvironment received) {
        assertEquals(1, received.getSandMinSpots());
        assertEquals(2, received.getSandMaxSpots());
        assertEquals(9, received.getPlantedFieldMaxHexes());
        for (TerrainFeature feature : TerrainFeature.values()) {
            assertEquals(10 + feature.ordinal(), received.getFeature(feature), feature.name());
        }
    }

    @Test
    void environmentKeepsAllValuesWithoutMapName() {
        assertSameValues(new PlanetEnvironment(createEnvironment().toString()));
    }

    @Test
    void cityOfAnOperationReplacesThatOfTheEnvironment() {
        PlanetEnvironment received = new PlanetEnvironment(createEnvironment().toString("0$0$15$90$1$5$70$GRID$8$"));

        assertSameValues(received);
        assertEquals(15, received.getMinCF());
        assertEquals("GRID", received.getCityType());
        assertEquals(8, received.getRoads());
    }

    @Test
    void environmentOfAnOlderServerHasNoFeatures() {
        PlanetEnvironment environment = createEnvironment();
        String text = environment.toString();
        String oldText = text.substring(0, text.length() - environment.featuresToString().length());

        PlanetEnvironment received = new PlanetEnvironment(oldText);

        assertEquals(9, received.getPlantedFieldMaxHexes());
        assertEquals(0, received.getFeature(TerrainFeature.SNOW_MAX_SPOTS));
    }

    @Test
    void conditionsOfAGameReachTheClient() {
        AdvancedTerrain terrain = new AdvancedTerrain();
        terrain.setBlowingSand(BlowingSand.BLOWING_SAND);
        terrain.setAtmosphericTaint(AtmosphericTaint.TOXIC_FLAME);

        String text = terrain.clone().toStringPlanetaryConditions();
        AdvancedTerrain received = new AdvancedTerrain(text);
        assertEquals(BlowingSand.BLOWING_SAND, received.getBlowingSand());
        assertEquals(AtmosphericTaint.TOXIC_FLAME, received.getAtmosphericTaint());

        String oldText = text.substring(0, text.lastIndexOf("$true$" + AtmosphericTaint.TOXIC_FLAME.ordinal()));
        AdvancedTerrain fromOldServer = new AdvancedTerrain(oldText);
        assertEquals(Wind.TORNADO_F4, fromOldServer.getMaxWindStrength());
        assertEquals(BlowingSand.BLOWING_SAND_NONE, fromOldServer.getBlowingSand());
        assertEquals(AtmosphericTaint.BREATHABLE, fromOldServer.getAtmosphericTaint());
    }

    @Test
    void campaignReadsTheFeaturesOfTheServer() {
        CampaignData server = createCampaign("Jungle");
        server.getAllTerrains().iterator().next().getEnvironments().add(createEnvironment());
        AdvancedTerrain conditions = server.getAllAdvancedTerrains().iterator().next();
        conditions.setAtmosphericTaint(AtmosphericTaint.TAINTED_POISON);
        conditions.setFeature(ConditionFeature.BLOWING_SAND_CHANCE, 55);

        CampaignData client = createCampaign("Jungle");
        PlanetEnvironment environment = new PlanetEnvironment();
        client.getAllTerrains().iterator().next().getEnvironments().add(environment);

        assertTrue(client.readTerrainFeatures(createReader(server)));
        assertEquals(12, environment.getFeature(TerrainFeature.JUNGLE_MAX_SPOTS));
        AdvancedTerrain received = client.getAllAdvancedTerrains().iterator().next();
        assertEquals(AtmosphericTaint.TAINTED_POISON, received.getAtmosphericTaint());
        assertTrue(received.WeatherForecast().contains("5.5%"));

        assertFalse(createCampaign("Jungle").readTerrainFeatures(createReader(server)));
        assertFalse(createCampaign("Plains").readTerrainFeatures(createReader(server)));
        assertFalse(new CampaignData().readTerrainFeatures(createReader(server)));
    }

    private static CampaignData createCampaign(String terrainName) {
        CampaignData campaign = new CampaignData();
        Terrain terrain = new Terrain();
        terrain.setId(0);
        terrain.setName(terrainName);
        campaign.addTerrain(terrain);
        campaign.addAdvancedTerrain(new AdvancedTerrain());
        return campaign;
    }

    private static BinReader createReader(CampaignData server) {
        StringWriter text = new StringWriter();
        BinWriter writer = new BinWriter(new PrintWriter(text));
        server.writeTerrainFeatures(writer);
        writer.flush();
        return new BinReader(new StringReader(text.toString()));
    }

    /** An environment without a probability is never used, and the others by their weight. */
    @Test
    void picksEnvironmentsByProbability() {
        Terrain terrain = new Terrain();
        for (int probability : new int[] { 0, 1, 3 }) {
            PlanetEnvironment environment = new PlanetEnvironment();
            environment.setEnvironmentalProb(probability);
            terrain.getEnvironments().add(environment);
        }
        Random random = new Random(1);
        int[] counts = new int[4];
        for (int game = 0; game < 4_000; game++) {
            counts[terrain.getRandomEnvironment(random).getEnvironmentalProb()]++;
        }
        assertEquals(0, counts[0]);
        assertEquals(1_000, counts[1], 150);
        assertEquals(3_000, counts[3], 150);
    }
}
