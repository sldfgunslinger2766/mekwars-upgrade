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

package mekwars.server.campaign.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import megamek.common.planetaryConditions.Atmosphere;
import megamek.common.planetaryConditions.AtmosphericTaint;
import mekwars.common.AdvancedTerrain;
import mekwars.common.CampaignData;
import mekwars.common.ConditionFeature;
import mekwars.common.PlanetEnvironment;
import mekwars.common.Terrain;
import mekwars.common.TerrainFeature;
import mekwars.server.campaign.CampaignMain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests that the server reads the terrains and planetary conditions of the server template.
 */
class TemplateTerrainTest {
    private static final File DATA = new File(System.getProperty("mekwars.buildTables")).getParentFile();

    private CampaignMain previousCampaign;
    private CampaignData data;

    @BeforeEach
    void readTemplate() {
        previousCampaign = CampaignMain.campaignMain;
        data = new CampaignData();
        CampaignMain campaign = mock(CampaignMain.class);
        when(campaign.getData()).thenReturn(data);
        CampaignMain.campaignMain = campaign;

        new XMLTerrainDataParser(new File(DATA, "terrain.xml").getPath());
        new XMLAdvancedTerrainDataParser(new File(DATA, "advterr.xml").getPath());
    }

    @AfterEach
    void restoreCampaign() {
        CampaignMain.campaignMain = previousCampaign;
    }

    private PlanetEnvironment getEnvironment(String name) {
        Terrain terrain = data.getTerrainByName(name);
        assertNotNull(terrain, name);
        return terrain.getEnvironments().getFirst();
    }

    @Test
    void everyTerrainHasItsOwnNameAndNumber() {
        assertFalse(data.getAllTerrains().isEmpty());
        Set<String> names = new HashSet<>();
        for (Terrain terrain : data.getAllTerrains()) {
            assertTrue(names.add(terrain.getName().toLowerCase()), terrain.getName());
            assertEquals(terrain, data.getTerrain(terrain.getId()));
        }
    }

    @Test
    void readsTheNewerTerrains() {
        assertEquals(14, getEnvironment("Jungle").getFeature(TerrainFeature.JUNGLE_MAX_SPOTS));
        assertEquals(0, getEnvironment("Jungle").getForestMaxSpots());
        assertEquals(20, getEnvironment("Snowfield").getFeature(TerrainFeature.SNOW_MAX_SPOTS));
        assertEquals(10, getEnvironment("Wooded Tundra").getFeature(TerrainFeature.TUNDRA_MAX_SPOTS));
        assertEquals(0, getEnvironment("Plains").getFeature(TerrainFeature.JUNGLE_MAX_SPOTS));
    }

    @Test
    void staticMapDoesNotApplyToTheNextTerrain() {
        assertTrue(getEnvironment("The Scrapyard").isStaticMap());
        assertFalse(getEnvironment("Tropical Jungle").isStaticMap());
    }

    @Test
    void readsTheNewerConditions() {
        assertEquals(55, data.getAdvancedTerrainByName("Arid").getFeature(ConditionFeature.BLOWING_SAND_CHANCE));
        assertEquals(0,
              data.getAdvancedTerrainByName("Tropical").getFeature(ConditionFeature.BLOWING_SAND_CHANCE));
        assertEquals(250,
              data.getAdvancedTerrainByName("Thunderstorms").getFeature(ConditionFeature.LIGHTNING_STORM_CHANCE));
        AdvancedTerrain toxicAir = data.getAdvancedTerrainByName("Toxic Air");
        assertEquals(AtmosphericTaint.TOXIC_POISON, toxicAir.getAtmosphericTaint());
    }

    @Test
    void conditionsDoNotApplyToTheNextEntry() throws IOException {
        Path file = Files.createTempFile("advterr", ".xml");
        Files.writeString(file, "<DOCUMENT><ADVANCEDTERRAIN><NAME>Storm</NAME><gravity>2.0</gravity>"
              + "<atmosphere>1</atmosphere><downPourChance>500</downPourChance><hitemp>90</hitemp></ADVANCEDTERRAIN>"
              + "<ADVANCEDTERRAIN><NAME>Calm</NAME></ADVANCEDTERRAIN></DOCUMENT>");
        new XMLAdvancedTerrainDataParser(file.toString());
        Files.delete(file);
        assertEquals(500, data.getAdvancedTerrainByName("Storm").getDownPourChance());
        AdvancedTerrain calm = data.getAdvancedTerrainByName("Calm");
        assertEquals(0, calm.getDownPourChance());
        assertEquals(1.0, calm.getGravity());
        assertEquals(25, calm.getHighTemp());
        assertEquals(Atmosphere.STANDARD, calm.getAtmosphere());
    }

    @Test
    void namesInPlanetsExist() throws IOException {
        String planets = Files.readString(DATA.toPath().resolve("planets.xml"));
        for (String terrain : findAll(planets, "TERRAIN")) {
            assertNotNull(data.getTerrainByName(terrain), terrain);
        }
        for (String climate : findAll(planets, "ADVTERRAIN")) {
            // an unknown name gives an empty climate instead of null
            assertTrue(climate.equalsIgnoreCase(data.getAdvancedTerrainByName(climate).getName()), climate);
        }

        Set<String> factions = findAll(Files.readString(DATA.toPath().resolve("factions.xml")), "NAME");
        // the server adds these factions itself
        factions.add("Solaris Training Company");
        factions.add("None");
        for (String element : List.of("FACTION", "FOUNDER", "ORIGINALOWNER")) {
            Set<String> missing = findAll(planets, element);
            missing.removeAll(factions);
            assertEquals(Set.of(), missing, element);
        }
    }

    private static Set<String> findAll(String text, String element) {
        Set<String> values = new HashSet<>();
        Matcher matcher = Pattern.compile("<" + element + ">([^<]+)</" + element + ">").matcher(text);
        while (matcher.find()) {
            values.add(matcher.group(1).trim());
        }
        assertFalse(values.isEmpty(), element);
        return values;
    }

    @Test
    void strayTextInAnOldFileDoesNotStopTheReader(@TempDir Path folder) throws IOException {
        Path file = Files.writeString(folder.resolve("advterr.xml"), """
              <DOCUMENT>
              <ADVANCEDTERRAIN><NAME>Old One</NAME><heavyFogChance>7</heavyFogChance>
              e>
              </ADVANCEDTERRAIN>
              <ADVANCEDTERRAIN><NAME>Old Two</NAME></ADVANCEDTERRAIN>
              </DOCUMENT>
              """);
        new XMLAdvancedTerrainDataParser(file.toString());
        List<String> names = data.getAllAdvancedTerrains().stream().map(AdvancedTerrain::getName).toList();
        assertTrue(names.containsAll(List.of("Old One", "Old Two")));
    }
}
