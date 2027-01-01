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
package mekwars.server.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.Set;

import mekwars.common.CampaignData;
import mekwars.common.Unit;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests that a faction is the same after it was saved and loaded.
 */
class SHouseSaveTest {
    private static final String LOGO = "http://www.example.com/logo.jpg";
    private static final String ANNOUNCEMENT = "Meeting tonight<p> -- Set by Admin";

    private CampaignMain previousCampaign;

    @BeforeEach
    void useDefaultOptions() {
        DefaultServerOptions serverOptions = new DefaultServerOptions();
        serverOptions.createDefaults();
        Properties options = serverOptions.getServerDefaults();
        CampaignMain campaign = mock(CampaignMain.class, CALLS_REAL_METHODS);
        doAnswer(call -> options.getProperty(call.getArgument(0), "-1").trim()).when(campaign).getConfig(anyString());
        previousCampaign = CampaignMain.campaignMain;
        CampaignMain.campaignMain = campaign;
    }

    @AfterEach
    void restoreCampaign() {
        CampaignMain.campaignMain = previousCampaign;
    }

    @Test
    void keepsWaitingPilots() {
        SHouse faction = createFaction();
        for (int type = Unit.MEK; type < Unit.MAX_BUILD; type++) {
            SPilot pilot = new SPilot("Pilot " + type, 2, 3);
            pilot.setExperience(100 + type);
            pilot.setPilotId(50 + type);
            faction.getPilotQueues().loadPilot(type, pilot);
        }

        SHouse loaded = saveAndLoad(saveAndLoad(faction));

        for (int type = Unit.MEK; type < Unit.MAX_BUILD; type++) {
            assertEquals(1, loaded.getPilotQueues().getQueueSize(type));
            SPilot pilot = loaded.getPilotQueues().getPilotQueue(type).getFirst();
            assertEquals("Pilot " + type, pilot.getName());
            assertEquals(2, pilot.getGunnery());
            assertEquals(3, pilot.getPiloting());
            assertEquals(100 + type, pilot.getExperience());
            assertEquals(50 + type, pilot.getPilotId());
            assertEquals("Davion", pilot.getCurrentFaction());
        }
    }

    @Test
    void newPilotsUseTheLoadedBaseSkills() {
        SHouse faction = createFaction();
        faction.setBaseGunner(3, Unit.VEHICLE);
        faction.setBasePilot(6, Unit.VEHICLE);

        SHouse loaded = saveAndLoad(faction);

        assertEquals(3, loaded.getPilotQueues().getBaseGunnery(Unit.VEHICLE));
        assertEquals(6, loaded.getPilotQueues().getBasePiloting(Unit.VEHICLE));
        assertEquals("Davion", loaded.getPilotQueues().getFactionString());
    }

    @Test
    void factionsKeepTheirNumbers() throws IOException {
        CampaignMain main = CampaignMain.campaignMain;
        CampaignData data = new CampaignData();
        doReturn(data).when(main).getData();
        doReturn(false).when(main).isUsingIncreasedTechs();
        Path folder = Files.createDirectories(Path.of("campaign", "factions"));
        // the files are read by their names, and the numbers do not follow them
        Map<String, Integer> numbers = Map.of("Savetesta", 7, "Savetestb", 2, "Savetestc", 7, "Savetestd", -1);
        try {
            for (Map.Entry<String, Integer> entry : numbers.entrySet()) {
                SHouse faction = new SHouse(entry.getValue(), entry.getKey(), "#FFFF00", 4, 5, "ST");
                Files.writeString(folder.resolve(entry.getKey() + ".dat"), faction + System.lineSeparator());
            }
            data.reserveHouseIDs(9);

            main.loadFactionData();

            assertEquals(2, data.getHouseByName("Savetestb").getId());
            Set<Integer> sameNumber = Set.of(data.getHouseByName("Savetesta").getId(),
                  data.getHouseByName("Savetestc").getId());
            assertTrue(sameNumber.contains(7));
            // 9 belonged to a faction that is gone
            Set<Integer> newNumbers = new HashSet<>(sameNumber);
            newNumbers.remove(7);
            newNumbers.add(data.getHouseByName("Savetestd").getId());
            assertEquals(Set.of(10, 11), newNumbers);
        } finally {
            for (String name : numbers.keySet()) {
                Files.deleteIfExists(folder.resolve(name + ".dat"));
            }
        }
    }

    @Test
    void keepsLogoAndAnnouncement() {
        for (String logo : new String[] { LOGO, "" }) {
            for (String announcement : new String[] { ANNOUNCEMENT, "" }) {
                SHouse faction = createFaction();
                faction.setLogo(logo);
                faction.setAnnouncement(announcement);

                SHouse loaded = saveAndLoad(saveAndLoad(faction));

                assertEquals(logo, loaded.getLogo());
                assertEquals(announcement, loaded.getAnnouncement());
            }
        }
    }

    @Test
    void readsFilesOfOlderVersions() {
        SHouse faction = createFaction();
        faction.setLogo(LOGO);
        String both = LOGO + "| |Components";

        // older versions did not write an empty logo, and saved the logo as the announcement
        SHouse logoAsAnnouncement = load(faction.toString().replace(both, "|" + LOGO + "|Components"));
        assertEquals(LOGO, logoAsAnnouncement.getLogo());
        assertEquals("", logoAsAnnouncement.getAnnouncement());

        SHouse onlyAnnouncement = load(faction.toString().replace(both, "|" + ANNOUNCEMENT + "|Components"));
        assertEquals("", onlyAnnouncement.getLogo());
        assertEquals(ANNOUNCEMENT, onlyAnnouncement.getAnnouncement());
    }

    private static SHouse createFaction() {
        return new SHouse(1, "Davion", "#808000", 4, 5, "D");
    }

    private static SHouse saveAndLoad(SHouse faction) {
        return load(faction.toString());
    }

    private static SHouse load(String savedFaction) {
        SHouse faction = new SHouse(1);
        faction.fromString(savedFaction, new Random());
        return faction;
    }
}
