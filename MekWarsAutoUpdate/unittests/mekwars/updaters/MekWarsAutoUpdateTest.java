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

package mekwars.updaters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests the check before the client starts. Only the mode {@code CHECK} is used, which never starts a program, and no
 * window can open in the tests.
 */
class MekWarsAutoUpdateTest {
    /** The updater reads the settings of the folder it runs in. */
    private static final Path CONFIG = Path.of("data", "mwconfig.txt");
    private static final Path NEW_FILE = Path.of("updater-test.txt");

    @TempDir
    private Path folder;

    @BeforeEach
    @AfterEach
    void removeFiles() throws IOException {
        Files.createDirectories(CONFIG.getParent());
        Files.deleteIfExists(CONFIG);
        Files.deleteIfExists(NEW_FILE);
    }

    private void configure(String manifest, String updateKey) throws IOException {
        Files.createDirectories(folder.resolve("1.0"));
        Files.writeString(folder.resolve("LatestVersion.ver"), "1.0");
        Files.writeString(folder.resolve("1.0/Manifest.txt"), manifest);
        Files.writeString(folder.resolve("UpdateKey.txt"), updateKey);
        Files.write(CONFIG, List.of("UPDATE_URL=" + folder.toUri(), "UPDATE_KEY=old", "NAME=me"));
    }

    @Test
    void theKeyOfTheServerIsStoredIfTheFilesAreCurrent() throws IOException {
        Files.writeString(NEW_FILE, "");
        configure("updater-test.txt*updater-test.txt*0", "a\\b");

        new MekWarsAutoUpdate(new String[] { "CHECK" });

        List<String> lines = Files.readAllLines(CONFIG);
        assertEquals(List.of("UPDATE_URL=" + folder.toUri(), "NAME=me", "UPDATEKEY=a\\\\b"), lines);
    }

    @Test
    void nothingIsChangedIfThePlayerCannotAgree() throws IOException {
        configure("updater-test.txt*updater-test.txt*5", "new");
        List<String> before = Files.readAllLines(CONFIG);

        new MekWarsAutoUpdate(new String[] { "CHECK" });

        assertFalse(Files.exists(NEW_FILE));
        assertEquals(before, Files.readAllLines(CONFIG));
    }

    @Test
    void aServerWithoutFilesLeavesTheSettingsAlone() throws IOException {
        configure("", "new");
        List<String> before = Files.readAllLines(CONFIG);

        new MekWarsAutoUpdate(new String[] { "CHECK" });

        assertEquals(before, Files.readAllLines(CONFIG));
    }

    /** Without an address for updates, the updater asks the campaign server, whose data port has no encryption. */
    @Test
    void theCampaignServerIsAskedOverPlainHttp() throws IOException {
        Files.writeString(NEW_FILE, "");
        configure("updater-test.txt*updater-test.txt*0", "new");
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            Path file = folder.resolve(exchange.getRequestURI().getPath().replaceFirst("^/+", ""));
            boolean isKnown = Files.isRegularFile(file);
            byte[] content = isKnown ? Files.readAllBytes(file) : new byte[0];
            exchange.sendResponseHeaders(isKnown ? 200 : 404, isKnown ? content.length : -1);
            exchange.getResponseBody().write(content);
            exchange.close();
        });
        server.start();
        try {
            Files.write(CONFIG, List.of("SERVERIP=127.0.0.1", "DATAPORT=" + server.getAddress().getPort()));

            new MekWarsAutoUpdate(new String[] { "CHECK" });

            assertTrue(Files.readAllLines(CONFIG).contains("UPDATEKEY=new"));
        } finally {
            server.stop(0);
        }
    }
}
