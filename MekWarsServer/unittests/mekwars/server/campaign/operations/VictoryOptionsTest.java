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

package mekwars.server.campaign.operations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Properties;

import megamek.common.options.GameOptions;
import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import org.junit.jupiter.api.Test;

/** Tests which conditions for a victory a battle gets. */
class VictoryOptionsTest {
    private final Properties settings = new Properties();

    private String getOptions(boolean isBotBattle) {
        return VictoryOptions.get(new Operation("Raid", new DefaultOperation(), settings), isBotBattle);
    }

    @Test
    void botsUseTheConditionsOfTheServer() {
        assertEquals("|check_victory|true", getOptions(true));
        assertEquals("|check_victory|true|use_bv_destroyed|false|use_bv_ratio|false|use_game_turn_limit|false"
                           + "|use_kill_count|false", getOptions(false));
    }

    @Test
    void operationComesFirst() {
        settings.setProperty("UseKillCount", "true");
        settings.setProperty("KillCount", "3");

        String options = getOptions(true);

        assertEquals(options, getOptions(false));
        assertTrue(options.contains("|use_kill_count|true|game_kill_count|3"), options);
        assertTrue(options.contains("|use_bv_ratio|false"), options);
    }

    @Test
    void megaMekKnowsTheOptions() {
        settings.setProperty("UseKillCount", "true");
        String[] options = getOptions(false).substring(1).split("\\|");
        GameOptions gameOptions = new GameOptions();
        for (int index = 0; index < options.length; index += 2) {
            assertNotNull(gameOptions.getOption(options[index]), options[index]);
        }
    }
}
