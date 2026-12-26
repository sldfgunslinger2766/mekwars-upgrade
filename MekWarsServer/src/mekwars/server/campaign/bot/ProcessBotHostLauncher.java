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

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import mekwars.common.campaign.bot.BotBattleSettings;

/**
 * Starts the hosts as processes on the computer of the server, with the Java of the server.
 */
class ProcessBotHostLauncher implements BotHostLauncher {
    private final Path serverFolder;

    /**
     * @param serverFolder the folder of the campaign server
     */
    ProcessBotHostLauncher(Path serverFolder) {
        this.serverFolder = serverFolder.toAbsolutePath().normalize();
    }

    @Override
    public String getServerAddress(String listeningAddress) {
        return listeningAddress.isEmpty() ? "127.0.0.1" : listeningAddress;
    }

    @Override
    public Process start(BotBattleSettings battle, Path folder, int memory) throws IOException {
        BattleFolder.linkData(folder, serverFolder);
        return new ProcessBuilder(getCommand(memory))
                     .directory(folder.toFile())
                     .redirectErrorStream(true)
                     .redirectOutput(folder.resolve("logs").resolve("start.log").toFile())
                     .start();
    }

    /**
     * @param memory the memory in MB
     *
     * @return the command that starts a host in the folder of its battle
     */
    List<String> getCommand(int memory) {
        return List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
              "-Xmx" + memory + "m",
              "-XX:-UseBASE64Intrinsics",
              "-Djava.awt.headless=true",
              "-jar",
              serverFolder.resolve(HOST_JAR).toString(),
              BotBattleSettings.OPTION,
              BotBattleSettings.FILE_NAME);
    }

    @Override
    public void stop(BotBattleSettings battle, Process process) {
        process.destroyForcibly();
    }
}
