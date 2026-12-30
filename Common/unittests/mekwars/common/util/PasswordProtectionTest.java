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
package mekwars.common.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the encryption of saved passwords. */
class PasswordProtectionTest {
    @TempDir
    private Path folder;

    private static Properties settings(String password) {
        Properties settings = new Properties();
        settings.setProperty("NAME", "Hanse");
        settings.setProperty("NAME_PASSWORD", password);
        return settings;
    }

    private static Properties store(PasswordProtection protection, Properties settings) throws IOException {
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        protection.store(settings, file, "test");
        Properties stored = new Properties();
        stored.load(new ByteArrayInputStream(file.toByteArray()));
        return stored;
    }

    @Test
    void passwordsAreEncryptedInTheFileOnly() throws IOException {
        PasswordProtection protection = new PasswordProtection(folder.resolve("keys/password.key"));
        Properties settings = settings("sécret");

        Properties stored = store(protection, settings);

        assertEquals("sécret", settings.getProperty("NAME_PASSWORD"));
        assertEquals("Hanse", stored.getProperty("NAME"));
        assertTrue(stored.getProperty("NAME_PASSWORD").startsWith("encrypted:"));
        assertNotEquals(stored.getProperty("NAME_PASSWORD"),
              store(protection, settings).getProperty("NAME_PASSWORD"));
        assertFalse(protection.decrypt(stored));
        assertEquals("sécret", stored.getProperty("NAME_PASSWORD"));
    }

    @Test
    void passwordsOfOlderVersionsAreFound() {
        PasswordProtection protection = new PasswordProtection(folder.resolve("password.key"));
        Properties settings = settings("secret");

        assertTrue(protection.decrypt(settings));
        assertEquals("secret", settings.getProperty("NAME_PASSWORD"));
        assertFalse(protection.decrypt(settings("")));
    }

    @Test
    void anotherComputerCannotReadThePassword() throws IOException {
        Properties stored = store(new PasswordProtection(folder.resolve("one.key")), settings("secret"));
        PasswordProtection other = new PasswordProtection(folder.resolve("two.key"));
        store(other, settings("x"));

        other.decrypt(stored);

        assertEquals("", stored.getProperty("NAME_PASSWORD"));
    }

    @Test
    void withoutAKeyThePasswordIsNotSaved() throws IOException {
        Files.writeString(folder.resolve("file"), "in the way of the folder");
        PasswordProtection protection = new PasswordProtection(folder.resolve("file/password.key"));

        assertEquals("", store(protection, settings("secret")).getProperty("NAME_PASSWORD"));
    }
}
