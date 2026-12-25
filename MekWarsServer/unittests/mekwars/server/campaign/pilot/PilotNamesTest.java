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
package mekwars.server.campaign.pilot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the names of new pilots, from MegaMek and from the files of the server.
 */
class PilotNamesTest {
    private static final int SAMPLES = 2_000;
    /** The tests run in the build folder, which has no name files of its own. */
    private static final Path NAME_FILES = Path.of("data", "pilotnames");

    @TempDir
    private Path folder;
    private CampaignMain previousCampaign;

    @BeforeEach
    void setUp() {
        previousCampaign = CampaignMain.campaignMain;
        CampaignMain.campaignMain = mock(CampaignMain.class);
        when(CampaignMain.campaignMain.getRandom()).thenReturn(new Random(1));
        when(CampaignMain.campaignMain.getBooleanConfig(PilotNames.SETTING)).thenReturn(true);
    }

    @AfterEach
    void tearDown() {
        CampaignMain.campaignMain = previousCampaign;
    }

    private static List<String> generate(String factionCode) {
        return IntStream.range(0, SAMPLES).mapToObj(i -> PilotNames.generate(factionCode).orElseThrow()).toList();
    }

    @Test
    void innerSpherePilotsHaveFirstNameNicknameAndSurname() {
        // the last two have no names of their own, or are unknown
        for (String factionCode : new String[] { "FS", "DC", "TC", "PER", null }) {
            List<String> names = generate(factionCode);
            for (String name : names) {
                assertTrue(name.matches("[^\"]+ \"[^\"]+\" [^\"]+"), name);
                assertFalse(name.matches(".*[|#$*~&<>;%+=^!\\\\].*"), name);
                assertFalse(name.contains("Unnamed"), name);
            }
            Set<String> differentNames = new HashSet<>(names);
            assertTrue(differentNames.size() > (SAMPLES * 0.99), "too many pilots share a name");
        }
    }

    @Test
    void clanPilotsHaveNoSurname() {
        for (String name : generate("CSJ")) {
            assertTrue(name.matches("[^\"]+ \"[^\"]+\""), name);
        }
    }

    @Test
    void forbiddenCharactersAreRemoved() {
        assertEquals("Anne-Marie \"What\" O'Färber", PilotNames.format("Anne-Marie|", "What?", "O'Fär#ber$"));
        assertEquals("Aidan", PilotNames.format("Aidan", null, ""));
    }

    @Test
    void mistakesInTheDataAreSkipped() {
        assertTrue(PilotNames.isUsable("Marie", "Färber", false));
        assertTrue(PilotNames.isUsable("Aidan", "", true));
        assertFalse(PilotNames.isUsable("Marie", "", false));
        assertFalse(PilotNames.isUsable("38596", "Färber", false));
        assertFalse(PilotNames.isUsable("Unnamed", "Person", false), "still loading");
    }

    @Test
    void nameFilesAreReadInOldAndNewEncodings() throws IOException {
        for (Charset charset : List.of(StandardCharsets.UTF_8, Charset.forName("windows-1252"))) {
            Path file = Files.writeString(folder.resolve("names.txt"), "2\r\nMarie Färber\r\nJohn\r\nnot counted\r\n",
                  charset);
            assertEquals(List.of("Marie Färber", "John"), PilotNames.readNames(file));
        }
        Path empty = Files.writeString(folder.resolve("empty.txt"), "0\n");
        assertThrows(IOException.class, () -> PilotNames.readNames(empty));
    }

    @Test
    void newFactionsUseTheNamesThatTheServerWants() throws IOException {
        Files.createDirectories(NAME_FILES);
        Path common = Files.writeString(NAME_FILES.resolve("Pilotnames.txt"), "1\nCommon Pilot\n");
        Path own = Files.writeString(NAME_FILES.resolve("Test HousePilotnames.txt"), "1\nHouse Pilot\n");
        try {
            SHouse house = new SHouse(1, "Test House", "#000000", 4, 5, "CSJ");
            SHouse other = new SHouse(2, "Other House", "#000000", 4, 5, "FS");
            assertTrue(house.getPilotQueues().getRandomPilotName().endsWith("\""), "a Clan pilot");

            when(CampaignMain.campaignMain.getBooleanConfig(PilotNames.SETTING)).thenReturn(false);
            assertEquals("House Pilot", house.getPilotQueues().getRandomPilotName());
            assertEquals("Common Pilot", other.getPilotQueues().getRandomPilotName());
            when(CampaignMain.campaignMain.getBooleanConfig("UseCommonPilotNameFileOnly")).thenReturn(true);
            assertEquals("Common Pilot", house.getPilotQueues().getRandomPilotName());
        } finally {
            Files.delete(common);
            Files.delete(own);
        }
    }
}
