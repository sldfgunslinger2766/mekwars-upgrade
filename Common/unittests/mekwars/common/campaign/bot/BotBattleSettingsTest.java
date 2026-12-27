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

package mekwars.common.campaign.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the file that tells a dedicated host about the battle of a bot. */
class BotBattleSettingsTest {
    @TempDir
    private Path folder;

    @Test
    void isTheSameAfterSaving() throws IOException {
        BotBattleSettings settings = new BotBattleSettings("[Dedicated] Bot-1", "secret", "127.0.0.1", 2347, 4867,
              2360, "[Bot] Free Rasalhague Republic 2", "Some Player=#", 5, "DEFAULT", 3, 4, 50, 600);
        Path file = folder.resolve(BotBattleSettings.FILE_NAME);

        settings.save(file);
        settings.save(file);

        assertEquals(settings, BotBattleSettings.load(file));
        assertFalse(Files.readString(file).contains("secret"));
        assertEquals("secret", Files.readString(folder.resolve(BotBattleSettings.PASSWORD_FILE_NAME)));
        if (file.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            assertEquals(Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE),
                  Files.getPosixFilePermissions(folder.resolve(BotBattleSettings.PASSWORD_FILE_NAME)));
        }
    }

    @Test
    void rejectsAnIncompleteFile() throws IOException {
        Path file = Files.writeString(folder.resolve(BotBattleSettings.FILE_NAME), "hostName=Bot\n");

        assertThrows(IOException.class, () -> BotBattleSettings.load(file));
    }
}
