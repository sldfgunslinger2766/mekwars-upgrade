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

package mekwars.dedicatedhost;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import mekwars.connection.KnownServers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the settings file of a host. */
class DedConfigTest {
    private static final Path CONFIG = Path.of(DedConfig.CONFIG_FILE);
    private static final Path BACKUP = Path.of(DedConfig.CONFIG_BACKUP_FILE);
    private static final Path SERVER_DATA = Path.of("serverdata.dat");

    @BeforeEach
    @AfterEach
    void removeFiles() throws IOException {
        Files.createDirectories(CONFIG.getParent());
        Files.deleteIfExists(CONFIG);
        Files.deleteIfExists(BACKUP);
        Files.deleteIfExists(SERVER_DATA);
        Files.deleteIfExists(KnownServers.DEFAULT_FILE);
    }

    @Test
    void aNewHostGetsAFileAndTheDefaults() {
        DedConfig config = new DedConfig(true);

        assertTrue(Files.exists(CONFIG));
        assertEquals(2346, config.getIntParam("PORT"));
        assertEquals("7", config.getParam("MAXSAVEDGAMEDAYS:"));
        assertTrue(config.isParam("DEDICATED"));
        assertEquals("", config.getParam("UNKNOWN"));
        assertEquals(0, config.getIntParam("UNKNOWN"));
        assertFalse(config.isParam("UNKNOWN"));
    }

    @Test
    void savedSettingsAreReadAgain() {
        DedConfig config = new DedConfig(true);
        config.setParam("PORT", "3000");
        config.saveConfig();

        assertEquals("3000", new DedConfig(true).getParam("PORT"));
        assertTrue(Files.exists(BACKUP));
    }

    @Test
    void thePasswordIsEncryptedInBothFiles() throws IOException {
        Files.write(CONFIG, List.of("NAMEPASSWORD=secret"));

        assertEquals("secret", new DedConfig(true).getParam("NAMEPASSWORD"));

        assertFalse(Files.readString(CONFIG).contains("secret"));
        assertFalse(Files.readString(BACKUP).contains("secret"));
        assertEquals("secret", new DedConfig(true).getParam("NAMEPASSWORD"));
    }

    @Test
    void theCertificateOfTheOperatorIsTakenOver() throws IOException {
        Files.write(CONFIG, List.of("NAMEPASSWORD=secret"));
        new DedConfig(true);
        Files.write(SERVER_DATA, List.of("SERVERIP=192.0.2.1", "SERVERCERTIFICATE=" + "AB".repeat(32)));

        DedConfig config = new DedConfig(true);

        assertEquals("", config.getParam("SERVERCERTIFICATE"));
        assertTrue(Files.readString(KnownServers.DEFAULT_FILE).contains("192.0.2.1=AB:AB:"));
        assertEquals("secret", new DedConfig(true).getParam("NAMEPASSWORD"));
    }

    @Test
    void theBackupIsUsedIfTheFileIsGone() throws IOException {
        Files.write(BACKUP, List.of("PORT=3001"));

        assertEquals("3001", new DedConfig(true).getParam("PORT"));
    }

    @Test
    void theAddressOfTheServerIsTakenOverOnce() throws IOException {
        Files.write(SERVER_DATA, List.of("SERVERIP=192.0.2.1"));

        assertEquals("192.0.2.1", new DedConfig(true).getParam("SERVERIP"));

        assertFalse(Files.exists(SERVER_DATA));
        assertEquals("192.0.2.1", new DedConfig(true).getParam("SERVERIP"));
    }

    @Test
    void switchesAcceptSeveralWords() {
        DedConfig config = new DedConfig(true);
        for (String word : List.of("yes", "True", "ON")) {
            config.setParam("SWITCH", word);
            assertTrue(config.isParam("SWITCH"), word);
        }
        config.setParam("SWITCH", "no");
        assertFalse(config.isParam("SWITCH"));
    }
}
