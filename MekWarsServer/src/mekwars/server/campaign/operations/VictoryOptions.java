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

import megamek.common.options.OptionsConstants;
import mekwars.common.campaign.operations.Operation;

/**
 * Sets MegaMek's conditions for a victory in a battle. The conditions of the operation come first. If it has none, those
 * of the server's MegaMek game options count in battles with a bot; battles between players have none then.
 */
final class VictoryOptions {
    /** A setting of an operation, and the option of MegaMek that it is for */
    private record Setting(String key, String option) {}

    private static final List<Setting> SETTINGS = List.of(
          new Setting("NumberOfVictoryConditions", OptionsConstants.VICTORY_ACHIEVE_CONDITIONS),
          new Setting("UseDestroyEnemyBV", OptionsConstants.VICTORY_USE_BV_DESTROYED),
          new Setting("DestroyEnemyBV", OptionsConstants.VICTORY_BV_DESTROYED_PERCENT),
          new Setting("UseBVRatioPercent", OptionsConstants.VICTORY_USE_BV_RATIO),
          new Setting("BVRatioPercent", OptionsConstants.VICTORY_BV_RATIO_PERCENT),
          new Setting("UseUnitCommander", OptionsConstants.VICTORY_COMMANDER_KILLED),
          new Setting("UseGameTurnLimit", OptionsConstants.VICTORY_USE_GAME_TURN_LIMIT),
          new Setting("GameTurnLimit", OptionsConstants.VICTORY_GAME_TURN_LIMIT),
          new Setting("UseKillCount", OptionsConstants.VICTORY_USE_KILL_COUNT),
          new Setting("KillCount", OptionsConstants.VICTORY_GAME_KILL_COUNT));
    private static final String CHECK = "|" + OptionsConstants.VICTORY_CHECK_VICTORY + "|true";
    private static final String NO_CONDITIONS = "|" + OptionsConstants.VICTORY_USE_BV_DESTROYED + "|false|"
                                                      + OptionsConstants.VICTORY_USE_BV_RATIO + "|false|"
                                                      + OptionsConstants.VICTORY_USE_GAME_TURN_LIMIT + "|false|"
                                                      + OptionsConstants.VICTORY_USE_KILL_COUNT + "|false";

    private VictoryOptions() {}

    /**
     * @param operation   the kind of the battle
     * @param isBotBattle {@code true} if a bot player defends
     *
     * @return what to append to the game options that the players get: names and values, each after a {@code |}
     */
    static String get(Operation operation, boolean isBotBattle) {
        boolean isUsingDestroyedValue = (operation.getIntValue("NumberOfVictoryConditions") > 0)
                                              && operation.getBooleanValue("UseDestroyEnemyBV");
        boolean hasConditions = isUsingDestroyedValue || operation.getBooleanValue("UseBVRatioPercent")
                                      || operation.getBooleanValue("UseUnitCommander")
                                      || operation.getBooleanValue("UseGameTurnLimit")
                                      || operation.getBooleanValue("UseKillCount");
        if (!hasConditions) {
            return isBotBattle ? CHECK : (CHECK + NO_CONDITIONS);
        }
        StringBuilder options = new StringBuilder(CHECK);
        for (Setting setting : SETTINGS) {
            options.append('|').append(setting.option()).append('|').append(operation.getValue(setting.key()));
        }
        return options.toString();
    }
}
