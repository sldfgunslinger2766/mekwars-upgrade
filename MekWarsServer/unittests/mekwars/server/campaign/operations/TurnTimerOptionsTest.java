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

import java.util.Properties;

import megamek.common.options.GameOptions;
import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.DefaultTestOptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TurnTimerOptionsTest {
    private Properties configuration;
    private Properties parameters;

    @BeforeEach
    void useDefaults() {
        configuration = DefaultTestOptions.create();
        parameters = new Properties();
    }

    private String getOptions(boolean isBotBattle) {
        Operation operation = new Operation("Raid", new DefaultOperation(), parameters);
        return TurnTimerOptions.get(operation, configuration::getProperty, isBotBattle);
    }

    private static String format(int targeting, int movement, int firing, int physical, boolean isExtensible) {
        return "|turn_timer_targeting|" + targeting + "|turn_timer_movement|" + movement + "|turn_timer_firing|" + firing
                     + "|turn_timer_physical|" + physical + "|turn_timer_allow_extension|" + isExtensible;
    }

    @Test
    void megaMekOptionsCountByDefault() {
        assertEquals("", getOptions(true));
        assertEquals("", getOptions(false));
    }

    @Test
    void serverTimesCountForAllBattles() {
        configuration.setProperty("UseTurnTimer", "true");
        configuration.setProperty("TurnTimerMovement", "90");
        assertEquals(format(60, 90, 120, 60, true), getOptions(false));
        assertEquals(format(60, 90, 120, 60, true), getOptions(true));
    }

    @Test
    void serverTimesCanBeOnlyForBots() {
        configuration.setProperty("UseTurnTimer", "true");
        configuration.setProperty("TurnTimerOnlyWithBots", "true");
        assertEquals("", getOptions(false));
        assertEquals(format(60, 120, 120, 60, true), getOptions(true));
    }

    @Test
    void operationTimesComeFirst() {
        configuration.setProperty("UseTurnTimer", "true");
        parameters.setProperty("TurnTimerFiring", "30");
        assertEquals(format(60, 120, 120, 60, true), getOptions(true));
        parameters.setProperty("UseOperationTurnTimer", "true");
        parameters.setProperty("TurnTimerAllowExtension", "false");
        assertEquals(format(60, 120, 30, 60, false), getOptions(true));
    }

    @Test
    void operationCanSwitchTheTimerOff() {
        configuration.setProperty("UseTurnTimer", "true");
        parameters.setProperty("UseOperationTurnTimer", "true");
        for (String phase : new String[] { "Targeting", "Movement", "Firing", "Physical" }) {
            parameters.setProperty("TurnTimer" + phase, "0");
        }
        assertEquals(format(0, 0, 0, 0, true), getOptions(false));
    }

    @Test
    void invalidTimesAreNoLimit() {
        configuration.setProperty("UseTurnTimer", "true");
        configuration.setProperty("TurnTimerTargeting", "-5");
        configuration.setProperty("TurnTimerPhysical", "fast");
        assertEquals(format(0, 120, 120, 0, true), getOptions(false));
    }

    @Test
    void megaMekKnowsTheOptions() {
        configuration.setProperty("UseTurnTimer", "true");
        String[] options = getOptions(false).substring(1).split("\\|");
        GameOptions gameOptions = new GameOptions();
        for (int index = 0; index < options.length; index += 2) {
            assertNotNull(gameOptions.getOption(options[index]), options[index]);
        }
    }
}
