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

package mekwars.server.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import megamek.common.universe.Faction2;
import megamek.common.universe.Factions2;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests the selection of factions from the Master Unit List. The tests use the supplied list and never the web.
 */
class MulFactionTest {
    /** The factions of the list that MegaMek does not have. */
    private static final Set<String> UNKNOWN_KEYS = Set.of("NAW", "JFFZ", "S7");

    private static MulFactionList list;
    private static List<Faction2> megaMekFactions;

    @TempDir
    private Path directory;

    @BeforeAll
    static void readFactions() throws IOException {
        list = MulFactionList.readSupplied();
        megaMekFactions = new ArrayList<>(new Factions2(FactionGeneratorMain.DEFAULT_DATA.toString()).getFactions());
        megaMekFactions.addAll(new Factions2(
              FactionGeneratorMain.DEFAULT_DATA.resolveSibling("commands").toString()).getFactions());
    }

    private static MulFactionSelector.Selection select(int year) {
        return new MulFactionSelector(list, megaMekFactions, year).select();
    }

    private static Map<String, GeneratedFaction> selectByKey(int year) {
        return select(year).factions().stream()
              .collect(Collectors.toMap(GeneratedFaction::key, Function.identity()));
    }

    private static String createCard(String page, String abbreviation, String name, String years) {
        return """
              <a class="fcard" data-card data-name="x" data-units="2354" data-intro="1"
                 href="https://masterunitlist.battletech.com/factions/%s">
                <span class="femblem"><img src="x.png" data-emblem data-fallback="%s"></span>
                <div><div class="fname" data-label>%s</div>
                <div class="fmeta"><span class="ucount">2,354</span> units \u00b7 %s</div></div></a>
              """.formatted(page, abbreviation, name, years);
    }

    @Test
    void suppliedListHasAllFactionsWithKeysOfMegaMek() {
        assertEquals(71, list.factions().size());
        assertTrue(list.isSupplied());
        Set<String> megaMekKeys = megaMekFactions.stream().map(Faction2::getKey).collect(Collectors.toSet());
        Set<String> unknownKeys = new HashSet<>(list.keys().values());
        unknownKeys.removeAll(megaMekKeys);
        assertEquals(UNKNOWN_KEYS, unknownKeys);
    }

    @Test
    void readsThePageOfTheMasterUnitList() throws IOException {
        StringBuilder page = new StringBuilder(createCard("clan-hell-s-horses", "CHH", "Clan Hell&#039;s Horses",
              "2807\u2013present"));
        page.append(createCard("comstar", "CS", "ComStar", "2788\u20133141"));
        for (int number = 0; number < 60; number++) {
            page.append(createCard("other-" + number, "O" + number, "Other " + number, "3000\u20133001"));
        }
        List<MulFaction> factions = MulFactionList.parse(Jsoup.parse(page.toString()));
        assertEquals(62, factions.size());
        assertEquals(new MulFaction("clan-hell-s-horses", "Clan Hell's Horses", "CHH", 2807, MulFaction.NO_END),
              factions.get(0));
        assertEquals(new MulFaction("comstar", "ComStar", "CS", 2788, 3141), factions.get(1));
    }

    @Test
    void refusesAPageWithAnotherFormat() {
        assertThrows(IOException.class, () -> MulFactionList.parse(Jsoup.parse("<p>Down for maintenance</p>")));
        assertThrows(IOException.class, () -> MulFactionList.parse(
              Jsoup.parse(createCard("comstar", "CS", "ComStar", "a long time ago"))));
    }

    @Test
    void theYearsOfTheListDecide() {
        Map<String, GeneratedFaction> factions = selectByKey(3025);
        assertTrue(factions.keySet().containsAll(
              Set.of("CC", "CS", "DC", "FS", "FWL", "LA", "TC", "MERC", "MERC.WD", "MERC.KH", "PIR")));
        // these are factions of MegaMek in 3025, but not of the list
        for (String key : List.of("ARC", "HL", "OC", "NDC")) {
            assertFalse(factions.containsKey(key), key);
        }
        assertFalse(selectByKey(3054).containsKey("FC"));
        assertTrue(selectByKey(3055).containsKey("FC"));
        assertTrue(selectByKey(3067).containsKey("FC"));
        assertFalse(selectByKey(3068).containsKey("FC"));
        assertTrue(select(3050).absentKeys().contains("FC"));
    }

    @Test
    void usesTheLaterOfTwoFactionsThatAreOneForMegaMek() {
        assertEquals("Lyran Commonwealth", selectByKey(3025).get("LA").name());
        assertEquals("Lyran Alliance", selectByKey(3060).get("LA").name());
        assertEquals("Lyran Commonwealth", selectByKey(3085).get("LA").name());
        assertEquals("Clan Diamond Shark", selectByKey(3050).get("CDS").name());
        assertEquals("Clan Sea Fox", selectByKey(3150).get("CDS").name());
        assertTrue(select(3060).notes().stream().anyMatch(note -> note.contains("Lyran Commonwealth")));
    }

    @Test
    void takesColorsFromMegaMek() {
        Map<String, GeneratedFaction> factions = selectByKey(3025);
        assertEquals(new GeneratedFaction("FS", "Federated Suns", "#ffdd00", false), factions.get("FS"));
        assertTrue(factions.get("MERC").mercenary());
        assertTrue(factions.get("MERC.WD").mercenary());
        assertEquals("Wolfs Dragoons", factions.get("MERC.WD").name());
        assertEquals("Solaris 7", factions.get("S7").name());
    }

    @Test
    void namesAndKeysAreUniqueInEveryYear() {
        for (int year = 2005; year <= 3160; year++) {
            Set<String> names = new HashSet<>();
            Set<String> keys = new HashSet<>();
            for (GeneratedFaction faction : select(year).factions()) {
                assertTrue(names.add(faction.name().toLowerCase()), year + " " + faction.name());
                assertTrue(keys.add(faction.key()), year + " " + faction.key());
            }
        }
    }

    @Test
    void findsKeysForNewFactionsOfTheList() {
        MulFactionList newList = new MulFactionList(List.of(
              new MulFaction("arc-royal-liberty-coalition", "Arc-Royal Liberty Coalition", "AR", 3151, MulFaction.NO_END),
              new MulFaction("new", "Something New", "F(S)", 3151, MulFaction.NO_END)), Map.of(), false);
        MulFactionSelector.Selection selection = new MulFactionSelector(newList, megaMekFactions, 3151).select();
        assertEquals(List.of("ARL", "FS2"), selection.factions().stream().map(GeneratedFaction::key).toList());
        assertTrue(selection.notes().stream().anyMatch(note -> note.contains("Something New")));
    }

    @Test
    void writesTheFactionsAndTheNotes() throws IOException {
        Path output = directory.resolve("factions.xml");
        String report = FactionGeneratorMain.generate(
              FactionGeneratorMain.parse("--year", "3060", "--output", output.toString()),
              FactionGenerator.selectFromMul(FactionGeneratorMain.DEFAULT_DATA, 3060, list));
        assertTrue(report.contains(MulFactionList.ADDRESS), report);
        assertTrue(report.contains("Solaris 7"), report);
        String file = Files.readString(output);
        assertTrue(file.contains("<NAME>Lyran Alliance</NAME>"), file);
        assertTrue(file.contains("<ABBREVIATION>MERC.KH</ABBREVIATION>"), file);
    }
}
