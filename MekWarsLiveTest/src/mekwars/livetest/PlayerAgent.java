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
package mekwars.livetest;

import java.nio.file.Path;

/**
 * Lets a player play by itself. Java loads this class into the programs that the start script of the client starts, if
 * the environment variable {@code JAVA_TOOL_OPTIONS} names the jar as an agent. The script and the programs stay as
 * they are.
 */
public final class PlayerAgent {
    private PlayerAgent() {
    }

    /**
     * Called by Java before the program starts.
     *
     * @param arguments the folder for the files of the player, and the name of the player, separated by a comma
     */
    public static void premain(String arguments) {
        int separator = arguments.lastIndexOf(',');
        Path folder = Path.of(arguments.substring(0, separator));
        String player = arguments.substring(separator + 1);
        Log log = new Log(folder.resolve(player + ".log"));
        String program = System.getProperty("sun.java.command", "");
        log.add("PROGRAM " + program + " with Java " + System.getProperty("java.version") + " in "
                      + System.getProperty("java.home"));

        start("Live test dialogs", new DialogAnswers(folder, player, log));
        if (program.contains("MekWarsClient")) {
            start("Live test player", new PlayerCommands(folder, player, log));
        }
    }

    private static void start(String name, Runnable work) {
        Thread thread = new Thread(work, name);
        thread.setDaemon(true);
        thread.start();
    }
}
