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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import mekwars.common.persistence.BinReader;
import mekwars.common.persistence.BinWriter;
import mekwars.common.util.Position;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the lists of houses, planets and terrains, and sending them from the server to the client. */
class CampaignDataTest {
    private CampaignFixture campaign;
    private CampaignData data;
    private Planet terra;

    @BeforeEach
    void createCampaign() {
        campaign = new CampaignFixture();
        data = campaign.data();
        campaign.house(0, "Davion");
        Terrain terrain = new Terrain();
        terrain.setId(data.getUnusedTerrainID());
        terrain.setName("Plains");
        PlanetEnvironment environment = new PlanetEnvironment();
        environment.setName("Flat");
        environment.setEnvironmentalProb(3);
        environment.setFeature(TerrainFeature.JUNGLE_MIN_SPOTS, 7);
        terrain.getEnvironments().add(environment);
        data.addTerrain(terrain);
        AdvancedTerrain advanced = new AdvancedTerrain();
        advanced.setDisplayName("Temperate");
        advanced.setLowTemp(-10);
        advanced.setFeature(ConditionFeature.BLOWING_SAND_CHANCE, 4);
        data.addAdvancedTerrain(advanced);
        terra = new Planet(-1, "Terra", new Position(1, 2), new Influences(new HashMap<>(Map.of(0, 100))));
        terra.getEnvironments().add(new Continent(60, terrain, advanced));
        data.addPlanet(terra);
    }

    @AfterEach
    void restore() {
        campaign.close();
    }

    @Test
    void newEntriesGetTheNextFreeNumber() {
        assertEquals(0, terra.getId());
        assertEquals(1, data.getUnusedPlanetID());
        assertEquals(1, data.getUnusedHouseID());
        assertEquals(1, data.getUnusedTerrainID());
        assertEquals(1, data.getUnusedAdvTerrainID());

        House house = new House();
        house.setId(-1);
        house.setName("Kurita");
        data.addHouse(house);
        assertEquals(1, house.getId());
    }

    @Test
    void newFactionsDoNotGetTheNumberOfDeletedOnes() {
        House house = new House();
        house.setId(4);
        house.setName("Kurita");
        data.addHouse(house);

        data.removeHouse(4);
        assertEquals(5, data.getUnusedHouseID());

        data.reserveHouseIDs(8);
        data.reserveHouseIDs(6);
        assertEquals(9, data.getUnusedHouseID());
    }

    @Test
    void namesAreFoundWithoutRegardToCase() {
        assertSame(terra, data.getPlanetByName("TERRA"));
        assertEquals("Davion", data.getHouseByName("davion").getName());
        assertEquals("Plains", data.getTerrainByName("plains").getName());
        assertSame(terra, data.getPlanetByPartialName("err"));
        assertNull(data.getPlanetByName("Luthien"));
        assertNull(data.getHouseByName("Liao"));
        assertNull(data.getTerrainByName("Ocean"));
        assertNull(data.getPlanetByPartialName("Luthien"));
        assertEquals("Temperate", data.getAdvancedTerrainByName("TEMPERATE").getDisplayName());

        data.removePlanet(terra.getId());
        assertNull(data.getPlanetByName("Terra"));
        assertEquals(0, data.getAllPlanets().size());
    }

    @Test
    void theClientGetsTheSameCampaign() throws IOException {
        StringWriter text = new StringWriter();
        data.binOut(new BinWriter(new PrintWriter(text, true)));

        CampaignData copy = new CampaignData(new BinReader(new StringReader(text.toString())));

        Planet planet = copy.getPlanetByName("Terra");
        assertEquals(100, planet.getInfluence().getInfluence(0));
        assertEquals("Davion", copy.getHouse(0).getName());
        Continent continent = planet.getEnvironments().toArray()[0];
        assertEquals(60, continent.getSize());
        assertEquals("Plains", continent.getEnvironment().getName());
        assertEquals("Temperate", continent.getAdvancedTerrain().getDisplayName());
        assertEquals(-10, continent.getAdvancedTerrain().getLowTemp());
        assertEquals("Flat", continent.getEnvironment().getEnvironments().getFirst().getName());
        assertFalse(copy.hasUnknownTerrains());
    }

    @Test
    void terrainFeaturesAreSentOnTheirOwn() {
        StringWriter text = new StringWriter();
        data.writeTerrainFeatures(new BinWriter(new PrintWriter(text, true)));
        PlanetEnvironment environment = data.getTerrain(0).getEnvironments().getFirst();
        environment.setFeature(TerrainFeature.JUNGLE_MIN_SPOTS, 0);
        data.getAdvancedTerrain(0).setFeature(ConditionFeature.BLOWING_SAND_CHANCE, 0);

        assertTrue(data.readTerrainFeatures(new BinReader(new StringReader(text.toString()))));

        assertEquals(7, environment.getFeature(TerrainFeature.JUNGLE_MIN_SPOTS));
        assertEquals(4, data.getAdvancedTerrain(0).getFeature(ConditionFeature.BLOWING_SAND_CHANCE));

        data.getTerrain(0).setName("Hills");
        assertFalse(data.readTerrainFeatures(new BinReader(new StringReader(text.toString()))));
    }

    @Test
    void changedPlanetsAreSentWithTheDifference() throws IOException {
        terra.getInfluence().updateHouse(0, 70);
        StringWriter text = new StringWriter();
        data.encodeMutablePlanets(new BinWriter(new PrintWriter(text, true)), List.of(terra.getId()));
        terra.getInfluence().updateHouse(0, 100);
        Map<Integer, Influences> changes = new HashMap<>();

        data.decodeMutablePlanets(new BinReader(new StringReader(text.toString())), changes);

        assertEquals(70, terra.getInfluence().getInfluence(0));
        assertEquals(-30, changes.get(terra.getId()).getInfluence(0));
    }
}
