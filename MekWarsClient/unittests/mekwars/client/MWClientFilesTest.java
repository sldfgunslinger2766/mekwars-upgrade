/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.StringTokenizer;

import megamek.common.equipment.AmmoType;
import mekwars.common.CampaignData;
import mekwars.common.House;
import mekwars.common.gui.GUIClientConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the files that the client writes and deletes. */
class MWClientFilesTest {
    /** Fixed names below the folder the tests run in; each test removes what it made. */
    private static final Path SAVES = Path.of("savegames");
    private static final Path OP_FILE = Path.of("data", "operations", "short", "ClientTestOp.txt");
    private static final Path MUL_FILE = Path.of("data", "armies", "ClientTest.mul");

    @TempDir
    private Path folder;

    private final MWClient client = ClientFixture.client();

    @AfterEach
    void removeFiles() throws IOException {
        Files.deleteIfExists(OP_FILE);
        Files.deleteIfExists(MUL_FILE);
        if (Files.isDirectory(SAVES)) {
            try (var files = Files.list(SAVES)) {
                for (Path file : files.toList()) {
                    Files.delete(file);
                }
            }
        }
    }

    @Test
    void onlyExistingServerAddressesAreAccepted() {
        assertTrue(MWClient.isKnownAddress("127.0.0.1"));
        assertTrue(MWClient.isKnownAddress(" localhost "));
        assertFalse(MWClient.isKnownAddress(" "));
        assertFalse(MWClient.isKnownAddress("server.invalid"));
    }

    private static Path save(String name, Duration age) throws IOException {
        Files.createDirectories(SAVES);
        Path file = Files.writeString(SAVES.resolve(name), "x");
        Files.setLastModifiedTime(file, FileTime.from(Instant.now().minus(age)));
        return file;
    }

    @Test
    void operationFilesGetOneLineForEachPartWithPoundSigns() throws IOException {
        client.retrieveOpData("short", "ClientTestOp#Name=Raid#Info=(pound)1");

        assertEquals(List.of("Name=Raid", "Info=#1"), Files.readAllLines(OP_FILE));
    }

    @Test
    void armyFilesAreWritten() throws IOException {
        client.retrieveMul("ClientTest.mul#<unit>#</unit>");

        assertEquals(List.of("<unit>", "</unit>"), Files.readAllLines(MUL_FILE));
    }

    @Test
    void armyFilesStayInTheirFolder() throws IOException {
        Path escaped = Path.of("data", "ClientTestEscaped.mul");
        try {
            client.retrieveMul("../ClientTestEscaped.mul#text");

            assertFalse(Files.exists(escaped));
        } finally {
            Files.deleteIfExists(escaped);
        }
    }

    @Test
    void operationFilesStayInTheirFolder() throws IOException {
        Path escaped = Path.of("data", "ClientTestEscaped.txt");
        try {
            client.retrieveOpData("short", "../../ClientTestEscaped#text");

            assertFalse(Files.exists(escaped));
        } finally {
            Files.deleteIfExists(escaped);
        }
    }

    @Test
    void oldSavedGamesAreDeleted() throws IOException {
        Path old = save("old.sav", Duration.ofDays(10));
        Path recent = save("recent.sav", Duration.ofDays(1));
        ClientFixture.set(client, "savedGamesMaxDays", 5);

        client.clearSavedGames();

        assertFalse(Files.exists(old));
        assertTrue(Files.exists(recent));
    }

    @Test
    void theNewestAutoSaveIsChosen() throws IOException {
        save("autosave1.sav", Duration.ofHours(3));
        save("autosave2.sav", Duration.ofHours(1));
        save("manual.sav", Duration.ZERO);

        assertEquals("autosave2.sav", client.getParanoidAutoSave());
    }

    @Test
    void theAutoSaveOfTheLastRoundIsChosen() throws IOException {
        save("autosave.sav.gz", Duration.ofHours(3));
        save("Round-4-autosave.sav.gz", Duration.ofMinutes(1));

        assertEquals("Round-4-autosave.sav.gz", client.getParanoidAutoSave());
    }

    @Test
    void onlyOldAutoSavesArePurged() throws Exception {
        Path old = save("autosave1.sav", Duration.ofHours(3));
        Path recent = save("autosave2.sav", Duration.ofMinutes(10));
        Path manual = save("manual.sav", Duration.ofHours(3));
        Thread purge = new Thread(new PurgeAutoSaves());
        purge.start();
        long end = System.currentTimeMillis() + 5_000;
        while (Files.exists(old) && (System.currentTimeMillis() < end)) {
            Thread.sleep(10);
        }
        purge.interrupt();
        purge.join(5_000);

        assertFalse(purge.isAlive());
        assertFalse(Files.exists(old));
        assertTrue(Files.exists(recent));
        assertTrue(Files.exists(manual));
    }

    @Test
    void eachServerHasItsOwnCacheFolder() {
        GUIClientConfig config = mock(GUIClientConfig.class);
        when(config.getParam("SERVERIP")).thenReturn("::1");
        when(config.getParam("SERVERPORT")).thenReturn("2347");
        ClientFixture.set(client, "Config", config);

        String cache = client.getCacheDir();

        assertEquals("data/servers/__1.2347", cache);
        assertTrue(Files.isDirectory(Path.of(cache)));
    }

    private CampaignData dataWithHouse(House house) {
        CampaignData data = new CampaignData();
        data.addHouse(house);
        ClientFixture.set(client, "data", data);
        ClientFixture.set(client, "cacheDir", folder.toString());
        return data;
    }

    private static House house() {
        House house = new House();
        house.setId(1);
        house.setName("Davion");
        return house;
    }

    @Test
    void bannedAmmunitionSurvivesSavingAndLoading() throws IOException {
        House house = house();
        CampaignData data = dataWithHouse(house);
        AmmoType.Munitions first = AmmoType.Munitions.values()[0];
        AmmoType.Munitions second = AmmoType.Munitions.values()[1];
        data.getServerBannedAmmo().add(first);
        house.getBannedAmmo().add(second);

        client.saveBannedAmmo("stamp");
        client.clearBanAmmo();
        assertTrue(data.getServerBannedAmmo().isEmpty());
        assertTrue(house.getBannedAmmo().isEmpty());

        List<String> lines = Files.readAllLines(folder.resolve("banammo.dat"));
        lines.subList(1, lines.size()).forEach(client::loadBanAmmo);

        assertEquals("stamp", lines.get(0));
        assertTrue(data.getServerBannedAmmo().contains(first));
        assertTrue(house.getBannedAmmo().contains(second));
    }

    @Test
    void bannedTargetingSystemsSurviveSavingAndLoading() throws IOException {
        CampaignData data = dataWithHouse(house());
        client.loadBanTargeting("2#5#");

        client.saveBannedTargetingSystems("stamp");
        client.clearBanTargeting();
        assertTrue(data.getBannedTargetingSystems().isEmpty());

        List<String> lines = Files.readAllLines(folder.resolve("bantargeting.dat"));
        client.loadBanTargeting(lines.get(1));

        assertEquals("stamp", lines.get(0));
        assertTrue(data.getBannedTargetingSystems().containsAll(List.of(2, 5)));
    }

    @Test
    void newHousesComeFromTheProtocolFields() {
        CampaignData data = dataWithHouse(house());

        client.createNewHouse(new StringTokenizer("7|Liao|liao.png|4|5|#00ff00|green|CC|true|2|true|false|1.5", "|"));

        House liao = data.getHouse(7);
        assertEquals("Liao", liao.getName());
        assertEquals(4, liao.getBaseGunner());
        assertEquals(5, liao.getBasePilot());
        assertEquals("CC", liao.getAbbreviation());
        assertEquals(2, liao.getTechLevel());
        assertTrue(liao.isConquerable());
    }

    @Test
    void savesOfRoundsAreAutoSaves() {
        AutoSaveFilter filter = new AutoSaveFilter();

        assertTrue(filter.accept(null, "autosave.sav.gz"));
        assertTrue(filter.accept(null, "Round-12-autosave_2026.sav.gz"));
        assertFalse(filter.accept(null, "Round-12-mine.sav.gz"));
        assertFalse(filter.accept(null, "my autosave.sav.gz"));
    }
}
