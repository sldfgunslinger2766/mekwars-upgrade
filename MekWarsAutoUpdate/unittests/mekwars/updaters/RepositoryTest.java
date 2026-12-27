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
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests updating from a repository of files. */
class RepositoryTest {
    @TempDir
    private Path folder;

    private Path write(String name, String content) throws IOException {
        Path file = folder.resolve(name);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, content);
    }

    private String address() {
        return folder.resolve("repository").toUri().toString();
    }

    private String client() {
        return folder.resolve("client").toString();
    }

    /** Publishes version 1.0 with one file, whose name has a space. */
    private void publish(String content, long checksum) throws IOException {
        write("repository/LatestVersion.ver", "1.0\n");
        write("repository/1.0/lib/my file.jar", content);
        write("repository/1.0/Manifest.txt", "lib/my file.jar*lib/my file.jar*" + checksum);
    }

    private static long checksum(Path file) throws IOException {
        return mekwars.updaters.utils.IOUtil.getCRC32(Files.newInputStream(file));
    }

    @Test
    void theFolderIsBroughtToTheLatestVersion() throws IOException {
        publish("new", checksum(write("sample", "new")));
        write("client/lib/my file.jar", "old");

        AutoUpdater.update(client(), address(), null);

        assertEquals("new", Files.readString(folder.resolve("client/lib/my file.jar")));
        assertFalse(Files.exists(folder.resolve("client/update-tmp/old/lib/my file.jar")));
    }

    @Test
    void aDamagedDownloadLeavesTheFolderUnchanged() throws IOException {
        publish("new", 1);
        write("client/lib/my file.jar", "old");

        assertThrows(IOException.class, () -> AutoUpdater.update(client(), address(), null));

        assertEquals("old", Files.readString(folder.resolve("client/lib/my file.jar")));
        assertFalse(Files.exists(folder.resolve("client/update-tmp/files/lib/my file.jar")));
    }

    @Test
    void anEmptyVersionFileIsAnError() throws IOException {
        write("repository/LatestVersion.ver", "");

        assertThrows(IOException.class, () -> new Repository(address()).getLatestVersion());
    }

    @Test
    void separatorsAroundAddressesAreIgnored() throws Exception {
        write("repository/LatestVersion.ver", "/2.0/ \n");

        assertEquals("2.0", new Repository(address() + "//").getLatestVersion().getName());
        assertEquals("http://host:1", Repository.fixURL("/http://host:1/\\"));
    }
}
