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
import java.util.List;
import java.util.Set;

import mekwars.common.campaign.bot.BotBattleSettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the ports, names and commands of the hosts of the bots. */
class BotHostManagerTest {
    private static final BotBattleSettings BATTLE = new BotBattleSettings("[Dedicated] Bot-1", "secret", "server",
          2347, 4867, 2361, "[Bot] Davion", "Player", 1, "Princess", "DEFAULT", 0, 0, 0, 600, "AB:CD");

    @TempDir
    private Path server;

    @Test
    void findsAFreePort() {
        List<Integer> ports = List.of(2350, 2351, 2352);
        assertEquals(2352, BotHostManager.findFreePort(ports, Set.of(2350), port -> port != 2351));
        assertEquals(0, BotHostManager.findFreePort(ports, Set.of(2350), port -> false));
    }

    @Test
    void protectsTheNamesOfHosts() {
        assertTrue(BotHostManager.isHostName("[dedicated] bot-7"));
        assertFalse(BotHostManager.isHostName("[Dedicated] Botany Bay"));
        BotHostManager hosts = new BotHostManager(new BotSettings(key -> ""), server, Set.of());
        assertFalse(hosts.isAuthentic("[Dedicated] Bot-1", "secret"));
    }

    @Test
    void containerCannotChangeTheServer() throws IOException {
        Files.createDirectories(server.resolve("data/mekfiles"));
        Path folder = server.resolve(BotHostManager.FOLDER).resolve("battle-1");

        List<String> command = new ContainerBotHostLauncher(server, "docker").getCommand(BATTLE, folder, 1024, "1:1");

        assertEquals(List.of("docker", "run", "--rm"), command.subList(0, 3));
        assertTrue(command.contains("2361:2361"));
        List<String> writable = command.stream()
                                      .filter(argument -> argument.startsWith("type=bind"))
                                      .filter(argument -> !argument.endsWith(",readonly"))
                                      .toList();
        assertEquals(1, writable.size());
        assertTrue(writable.getFirst().contains("battle-1"));
        assertTrue(command.stream().noneMatch(argument -> argument.contains("secret")));
        assertTrue(command.indexOf(ContainerBotHostLauncher.IMAGE) < command.indexOf("-jar"));
    }

    @Test
    void processUsesTheJavaOfTheServer() {
        List<String> command = new ProcessBotHostLauncher(server).getCommand(1024);

        assertTrue(command.getFirst().startsWith(System.getProperty("java.home")));
        assertTrue(command.contains("-Xmx1024m"));
        assertEquals(BotBattleSettings.FILE_NAME, command.getLast());
    }
}
