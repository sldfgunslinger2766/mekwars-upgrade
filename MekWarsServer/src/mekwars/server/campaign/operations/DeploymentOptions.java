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
 * Sets MegaMek's options for the deployment in a battle. An operation can switch each of them on or off; otherwise the
 * MegaMek game options of the server decide.
 * <ul>
 * <li>Walk-on deployment: units enter the board from their edge in the movement phase, instead of being placed in a
 * deployment phase. MegaMek only reads the option with the Total Warfare rules, because its Core rules always use
 * walk-on deployment.</li>
 * <li>Hidden units: players may deploy units that the enemy does not see until they are found or reveal themselves.</li>
 * </ul>
 */
final class DeploymentOptions {
    /** A setting of the operation, and the option of MegaMek that it is for */
    private record Setting(String key, String option) {}

    private static final List<Setting> SETTINGS = List.of(
          new Setting("WalkOnDeployment", OptionsConstants.BASE_WALK_ON_DEPLOYMENT),
          new Setting("HiddenUnits", OptionsConstants.ADVANCED_HIDDEN_UNITS));

    /** Value that switches an option on. The operation editor saves the index of the choice, so these are numbers. */
    private static final int ON = 1;
    /** Value that switches an option off */
    private static final int OFF = 2;

    private DeploymentOptions() {}

    /**
     * @param operation the kind of the battle
     *
     * @return what to append to the game options that the players get: names and values, each after a {@code |}. Empty
     *       if the game options of MegaMek on the server count.
     */
    static String get(Operation operation) {
        StringBuilder options = new StringBuilder();
        for (Setting setting : SETTINGS) {
            int value = operation.getIntValue(setting.key());
            if ((value == ON) || (value == OFF)) {
                options.append('|').append(setting.option()).append('|').append(value == ON);
            }
        }
        return options.toString();
    }
}
