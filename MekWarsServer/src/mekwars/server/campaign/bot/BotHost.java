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

import java.nio.file.Path;

import mekwars.common.campaign.bot.BotBattleSettings;

/**
 * A running dedicated host of a battle with a bot.
 *
 * @param battle   the battle
 * @param folder   the folder in which the host runs
 * @param process  the host, or the program that runs its container
 * @param launcher what started it
 */
record BotHost(BotBattleSettings battle, Path folder, Process process, BotHostLauncher launcher) {
    /**
     * @return {@code true} if the host has not ended
     */
    boolean isRunning() {
        return process.isAlive();
    }

    /**
     * @return why the host ended; see the constants of {@link BotBattleSettings}
     */
    int getExitCode() {
        return process.exitValue();
    }

    /** Stops the host at once. */
    void stop() {
        if (isRunning()) {
            launcher.stop(battle, process);
        }
    }
}
