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

package mekwars.common.campaign.fronts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import mekwars.common.chaos.ForceAdvantage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the files with fronts that come with the server. */
class SuppliedFrontsTest {
    private static final Path DATA = Path.of(System.getProperty("mekwars.templates"), "server-dist", "data");
    private static final Path FOLDER = DATA.resolve("fronts");

    static Front read(String name) throws IOException {
        return FrontXml.readFront(Files.readAllBytes(FOLDER.resolve(name + ".xml")), readTracks());
    }

    private static Map<String, FrontTrack> readTracks() throws IOException {
        return FrontXml.readTracks(Files.readAllBytes(FOLDER.resolve("tracks.xml")));
    }

    @Test
    void everyFrontHasTwoObjectivesAndTerrainsOfTheServer() throws IOException {
        List<String> names;
        try (Stream<Path> files = Files.list(FOLDER)) {
            names = files.map(file -> file.getFileName().toString().replace(".xml", ""))
                          .filter(name -> !name.equals("tracks")).toList();
        }
        assertEquals(7, names.size());
        String terrains = Files.readString(DATA.resolve("terrain.xml"));
        for (String name : names) {
            Front front = read(name);
            assertEquals(name, front.key());
            assertEquals(2, front.countObjectives(), name);
            assertEquals(ForceAdvantage.SKILLED_PILOTS, front.getAdvantage(FrontSide.INVADER));
            assertEquals(ForceAdvantage.FREE_SUPPORT, front.getAdvantage(FrontSide.DEFENDER));
            for (FrontRegion region : front.regions().values()) {
                assertTrue(!region.terrains().isEmpty(), region.key());
                for (String terrain : region.terrains()) {
                    assertTrue(terrains.contains("<NAME>" + terrain + "</NAME>"), terrain);
                }
            }
        }
    }

    @Test
    void theTracksHaveTheirCosts() throws IOException {
        Map<String, FrontTrack> tracks = readTracks();

        assertEquals(new FrontTrack("Assault", "Assault", 500, null, false, false, 50, 100, ""), tracks.get("Assault"));
        assertEquals(FrontSide.INVADER, tracks.get("BloodyBasinPass").fixedAttacker());
        assertTrue(tracks.get("DezgraDemolition").isOnlyOnce());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
          // a text in the file, and what it is replaced by
          "version=\"1\" | version=\"2\"", "<start region=\"NewPannonianPlains\"/> | <start region=\"Terra\"/>",
          "<roll track=\"Pursuit\"/> | <roll track=\"Parade\"/>", "<roll track=\"Pursuit\"/> | <!-- -->",
          "<roll track=\"Pursuit\"/> | <roll/>", "SKILLED_PILOTS | LUCK", "WITH_OBJECTIVE | SOMETIMES",
          "objective=\"true\" | objective=\"no\"", "</front> | </region>",
          "<afterLoss region=\"NewPannonianPlains\"/> | <afterLoss region=\"Terra\"/>" })
    void aFileWithAnErrorIsRefused(String text, String replacement) throws IOException {
        String file = Files.readString(FOLDER.resolve("ClanWolf.xml"));
        assertTrue(file.contains(text));
        byte[] broken = file.replace(text, replacement).getBytes(StandardCharsets.UTF_8);
        Map<String, FrontTrack> tracks = readTracks();

        assertThrows(IOException.class, () -> FrontXml.readFront(broken, tracks));
    }

    /** What a file says counts more than the settings of the server. */
    @Test
    void aFileCanNameItsOwnOperationPlanetAndSizes() throws IOException {
        FrontBattleRules rules = new FrontBattleRules("Front", "Tukayyid", false, 33, 100, 30, true, false, false);
        Front supplied = read("ClanWolf");
        FrontTrack recon = supplied.tracks().get("Recon");
        assertEquals("Front", rules.getOperation(supplied, recon));
        assertEquals("Tukayyid", rules.getPlanet(supplied));
        // a track without own sizes
        FrontTrack pass = supplied.tracks().get("BloodyBasinPass");
        assertEquals(33, rules.getPercent(pass));
        assertEquals(100, rules.getOpposingPercent(pass));
        assertEquals(FrontSide.INVADER, recon.getFirst(FrontSide.INVADER));

        String tracks = Files.readString(FOLDER.resolve("tracks.xml")).replaceFirst("<track key=\"Recon\"[^>]*/>",
              "<track key=\"Recon\" name=\"Recon\" cost=\"200\" first=\"DEFENDER\" percent=\"25\" opposingPercent=\"125\" "
                    + "operation=\"Scouting\"/>");
        String file = Files.readString(FOLDER.resolve("ClanWolf.xml")).replace("key=\"ClanWolf\"",
              "key=\"ClanWolf\" operation=\"Raid\" planet=\"Terra\"");
        Front own = FrontXml.readFront(file.getBytes(StandardCharsets.UTF_8),
              FrontXml.readTracks(tracks.getBytes(StandardCharsets.UTF_8)));

        FrontTrack scouting = own.tracks().get("Recon");
        assertEquals("Scouting", rules.getOperation(own, scouting));
        assertEquals("Raid", rules.getOperation(own, own.tracks().get("Assault")));
        assertEquals("Terra", rules.getPlanet(own));
        assertEquals(25, rules.getPercent(scouting));
        assertEquals(125, rules.getOpposingPercent(scouting));
        assertEquals(FrontSide.DEFENDER, scouting.getFirst(FrontSide.INVADER));
        assertThrows(IOException.class, () -> FrontXml.readTracks(tracks.replace("\"25\"", "\"0\"")
                                                                        .getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void theSuppliedTracksHaveTheSizesOfTheBook() throws IOException {
        FrontBattleRules rules = new FrontBattleRules("Front", "Tukayyid", false, 1, 1, 30, true, false, false);
        assertSizes(rules, "Assault", 50, 100, false);
        assertSizes(rules, "Recon", 25, 100, false);
        assertSizes(rules, "AssaultOnDvigradFortress", 33, 75, false);
        assertSizes(rules, "TheSharksAreCircled", 33, 100, true);
        assertSizes(rules, "RetreatOfTheFalcons", 25, 125, true);
    }

    private static void assertSizes(FrontBattleRules rules, String key, int percent, int opposing, boolean isDefenderFirst)
          throws IOException {
        FrontTrack track = readTracks().get(key);
        assertEquals(percent, rules.getPercent(track), key);
        assertEquals(opposing, rules.getOpposingPercent(track), key);
        assertEquals(isDefenderFirst, track.isDefenderFirst(), key);
    }
}
