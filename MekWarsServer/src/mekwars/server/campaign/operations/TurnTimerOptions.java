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

import java.util.List;
import java.util.function.UnaryOperator;

import megamek.codeUtilities.MathUtility;
import megamek.common.options.OptionsConstants;
import mekwars.common.campaign.operations.Operation;

/**
 * Sets MegaMek's turn timer for a battle. The timer runs in the clients of the players: when the time for a turn is up,
 * the turn ends. An operation can have times of its own; otherwise the times of the campaign configuration count. If
 * neither has any, the game options of MegaMek on the server decide.
 */
final class TurnTimerOptions {
    /** Switches on the times of an operation */
    static final String OPERATION_SWITCH = "UseOperationTurnTimer";
    /** Switches on the times of the campaign configuration */
    static final String SERVER_SWITCH = "UseTurnTimer";
    /** Limits the times of the campaign configuration to battles with bots */
    static final String ONLY_BOTS = "TurnTimerOnlyWithBots";

    /** A setting with a time in seconds, and the option of MegaMek that it is for */
    private record Time(String key, String option) {}

    /** The settings have the same names in operations and in the campaign configuration */
    private static final List<Time> TIMES = List.of(
          new Time("TurnTimerTargeting", OptionsConstants.BASE_TURN_TIMER_TARGETING),
          new Time("TurnTimerMovement", OptionsConstants.BASE_TURN_TIMER_MOVEMENT),
          new Time("TurnTimerFiring", OptionsConstants.BASE_TURN_TIMER_FIRING),
          new Time("TurnTimerPhysical", OptionsConstants.BASE_TURN_TIMER_PHYSICAL));
    private static final String EXTENSION = "TurnTimerAllowExtension";

    private TurnTimerOptions() {}

    /**
     * @param operation     the kind of the battle
     * @param configuration returns the value of a key of the campaign configuration
     * @param isBotBattle   {@code true} if a bot player defends
     *
     * @return what to append to the game options that the players get: names and values, each after a {@code |}. Empty
     *       if the game options of MegaMek on the server count.
     */
    static String get(Operation operation, UnaryOperator<String> configuration, boolean isBotBattle) {
        if (operation.getBooleanValue(OPERATION_SWITCH)) {
            return format(operation::getValue);
        }
        boolean isForBattle = isBotBattle || !Boolean.parseBoolean(configuration.apply(ONLY_BOTS));
        if (Boolean.parseBoolean(configuration.apply(SERVER_SWITCH)) && isForBattle) {
            return format(configuration);
        }
        return "";
    }

    private static String format(UnaryOperator<String> settings) {
        StringBuilder options = new StringBuilder();
        for (Time time : TIMES) {
            // operators can type anything; 0 is no time limit
            int seconds = Math.max(0, MathUtility.parseInt(settings.apply(time.key()).trim(), 0));
            options.append('|').append(time.option()).append('|').append(seconds);
        }
        boolean isExtensionAllowed = Boolean.parseBoolean(settings.apply(EXTENSION).trim());
        options.append('|').append(OptionsConstants.BASE_TURN_TIMER_ALLOW_EXTENSION).append('|')
              .append(isExtensionAllowed);
        return options.toString();
    }
}
