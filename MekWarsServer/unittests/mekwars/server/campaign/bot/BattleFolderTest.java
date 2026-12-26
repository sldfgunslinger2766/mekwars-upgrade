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

package mekwars.server.campaign.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests that the folder of a battle shares the data of the server, and that deleting it leaves them alone. */
class BattleFolderTest {
    @TempDir
    private Path parent;
    private Path server;
    private Path battle;

    @BeforeEach
    void makeServer() throws IOException {
        server = parent.resolve("server with space");
        battle = server.resolve(BotHostManager.FOLDER).resolve("battle-1");
        Files.createDirectories(server.resolve("data/mekfiles/meks"));
        Files.writeString(server.resolve("data/mekfiles/meks/unit.mtf"), "unit");
        Files.writeString(server.resolve("data/serverconfig.txt"), "password");
        Files.createDirectories(server.resolve("mmconf/princess"));
        Files.writeString(server.resolve("mmconf/princess/behavior.xml"), "behavior");
    }

    @Test
    void sharesOnlyWhatTheHostNeeds() throws IOException {
        BattleFolder.create(battle, server);
        BattleFolder.linkData(battle, server);

        assertEquals("unit", Files.readString(battle.resolve("data/mekfiles/meks/unit.mtf")));
        assertEquals("behavior", Files.readString(battle.resolve("mmconf/princess/behavior.xml")));
        assertFalse(Files.exists(battle.resolve("data/serverconfig.txt")));
        assertFalse(Files.exists(battle.resolve("data/boards")));
    }

    @Test
    void deletesLinksButNotTheirTargets() throws IOException {
        BattleFolder.create(battle, server);
        BattleFolder.linkData(battle, server);

        BattleFolder.delete(battle);

        assertFalse(Files.exists(battle));
        assertEquals("unit", Files.readString(server.resolve("data/mekfiles/meks/unit.mtf")));
        assertTrue(Files.exists(server.resolve("mmconf/princess/behavior.xml")));
        BattleFolder.delete(battle);
    }
}
