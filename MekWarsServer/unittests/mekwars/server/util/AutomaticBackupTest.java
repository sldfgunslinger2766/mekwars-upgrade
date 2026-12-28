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

package mekwars.server.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.DefaultServerOptions;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the regular backup of the campaign. It takes a small folder of its own for the data of the server. */
class AutomaticBackupTest {
    private static final long HOUR = 3_600_000;
    private static final long NOW = 1_000_000 * HOUR;
    private static final Path CAMPAIGN = Path.of("campaign");
    private static final Path DATA = CAMPAIGN.resolve("test-server-data");
    private static final List<Path> FILES = List.of(
          CAMPAIGN.resolve("factions").resolve("davion.dat"),
          CAMPAIGN.resolve("planets").resolve("terra.dat"),
          CAMPAIGN.resolve("players").resolve("hanse.dat"),
          DATA.resolve("config.txt"),
          DATA.resolve("operations").resolve("raid.txt"));

    private final DefaultServerOptions previousOptions = CampaignMain.defaultServerOptions;
    private final Properties settings = new Properties();
    private TestCampaign campaign;

    @BeforeEach
    void createFiles() throws IOException {
        campaign = new TestCampaign().set("AutomaticBackupHours", 24).set("LastAutomatedBackup", 0);
        doReturn(settings).when(campaign.main()).getConfig();
        doNothing().when(campaign.main()).setArchiving(anyBoolean());
        CampaignMain.defaultServerOptions = mock(DefaultServerOptions.class);
        for (Path file : FILES) {
            Files.createDirectories(file.getParent());
            Files.writeString(file, "content of " + file.getFileName());
        }
    }

    @AfterEach
    void deleteFiles() throws IOException {
        CampaignMain.defaultServerOptions = previousOptions;
        campaign.close();
        for (Path file : FILES) {
            Files.deleteIfExists(file);
        }
        for (String part : List.of("factions", "planets", "players", "data")) {
            Files.deleteIfExists(archive(part));
        }
    }

    @Test
    void backupHasAllFiles() throws Exception {
        backUp();

        assertEquals(List.of("davion.dat"), names("factions"));
        assertEquals(List.of("terra.dat"), names("planets"));
        assertEquals(List.of("hanse.dat"), names("players"));
        assertEquals(List.of("config.txt", "operations/", "operations/raid.txt"),
              names("data").stream().map(name -> name.replace('\\', '/').replaceFirst(".*test-server-data/", ""))
                    .sorted().toList());
        try (ZipFile zip = new ZipFile(archive("players").toFile())) {
            byte[] content = zip.getInputStream(zip.getEntry("hanse.dat")).readAllBytes();
            assertEquals("content of hanse.dat", new String(content));
        }
        assertEquals(String.valueOf(NOW), settings.getProperty("LastAutomatedBackup"));
    }

    @Test
    void backupWaitsUntilItIsTime() throws Exception {
        campaign.set("LastAutomatedBackup", NOW - (23 * HOUR));

        backUp();

        assertFalse(Files.exists(archive("players")));
        assertFalse(settings.containsKey("LastAutomatedBackup"));
    }

    @Test
    void namesInTheArchiveHaveSlashes() throws Exception {
        backUp();

        assertEquals(List.of(), names("data").stream().filter(name -> name.contains("\\")).toList());
    }

    @Test
    void campaignGoesOnWhileTheDataFolderIsArchived() throws Exception {
        CountDownLatch campaignGoesOn = new CountDownLatch(1);
        Path incomplete = CAMPAIGN.resolve("backup").resolve(archive("data").getFileName() + ".part");
        try {
            new AutomaticBackup(NOW) {
                @Override
                public void zipBackupData() {
                    try {
                        campaignGoesOn.await();
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                    zipBackupData("./campaign/test-server-data");
                }
            }.run();

            verify(campaign.main()).setArchiving(false);
            assertTrue(Files.exists(archive("players")));
            assertFalse(Files.exists(archive("data")));
        } finally {
            campaignGoesOn.countDown();
            AutomaticBackup.waitForDataBackup();
        }

        assertTrue(Files.exists(archive("data")));
        assertFalse(Files.exists(incomplete));
    }

    @Test
    void incompleteArchiveOfAStoppedServerIsDeleted() throws Exception {
        Files.createDirectories(CAMPAIGN.resolve("backup"));
        Path incomplete = Files.writeString(CAMPAIGN.resolve("backup").resolve("data2020.01.01.00.00.zip.part"), "x");

        backUp();

        assertFalse(Files.exists(incomplete));
    }

    private static void backUp() throws InterruptedException {
        new AutomaticBackup(NOW) {
            @Override
            public void zipBackupData() {
                zipBackupData("./campaign/test-server-data");
            }
        }.run();
        AutomaticBackup.waitForDataBackup();
    }

    private static Path archive(String part) {
        String time = new SimpleDateFormat("yyyy.MM.dd.HH.mm").format(new Date(NOW));
        return CAMPAIGN.resolve("backup").resolve(part + time + ".zip");
    }

    private static List<String> names(String part) throws IOException {
        try (ZipFile zip = new ZipFile(archive(part).toFile())) {
            return Collections.list(zip.entries()).stream().map(ZipEntry::getName).toList();
        }
    }
}
