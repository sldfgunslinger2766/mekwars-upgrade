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

import mekwars.common.campaign.bot.BotBattleSettings;

/**
 * A way to start the dedicated host of a battle with a bot.
 */
interface BotHostLauncher {
    /** The file of the dedicated host in the folder of the server */
    String HOST_JAR = "MekWarsDed.jar";

    /**
     * @param listeningAddress the address on which the campaign server listens, or an empty text for all of them
     *
     * @return the address under which the host finds the server
     */
    String getServerAddress(String listeningAddress);

    /**
     * Starts a host. The folder already has the files of the battle, but not the shared data.
     *
     * @param battle the battle
     * @param folder the folder of the battle
     * @param memory the memory for the host in MB
     *
     * @return the process, which ends with the host and has its exit code
     *
     * @throws IOException if the host cannot be started
     */
    Process start(BotBattleSettings battle, Path folder, int memory) throws IOException;

    /**
     * Stops a host at once.
     *
     * @param battle  its battle
     * @param process what {@link #start} returned
     */
    void stop(BotBattleSettings battle, Process process);
}
