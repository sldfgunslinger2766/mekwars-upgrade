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

package mekwars.common.chaos;

import java.util.function.UnaryOperator;

import mekwars.common.chaos.RepairRules.Condition;
import mekwars.common.chaos.RepairRules.DamagedUnit;

/**
 * How much time there is for repairs between two battles of the same month (Hot Spots: Draconis Reach, p. 147). Armor and
 * ammunition are always possible and never cost a unit its next battle.
 */
public enum RepairTime {
    /** Nothing but armor and ammunition. */
    HASTY(RepairWait.DAMAGED),
    /** Units with other damage can be repaired, but miss the next battle. */
    STANDARD(RepairWait.DAMAGED),
    /** Only crippled and destroyed units miss it. */
    EXTENDED(RepairWait.CRIPPLED),
    /** Only destroyed units miss it. */
    FULL(RepairWait.DESTROYED);

    private final RepairWait wait;

    RepairTime(RepairWait wait) {
        this.wait = wait;
    }

    /**
     * @param dice     the sum of 2D6
     * @param settings gives the value of a server setting by its name
     *
     * @return the time for repairs
     */
    public static RepairTime find(int dice, UnaryOperator<String> settings) {
        if (dice <= getLimit(RepairTimeSetting.HASTY_UP_TO, settings)) {
            return HASTY;
        } else if (dice <= getLimit(RepairTimeSetting.STANDARD_UP_TO, settings)) {
            return STANDARD;
        }
        return (dice <= getLimit(RepairTimeSetting.EXTENDED_UP_TO, settings)) ? EXTENDED : FULL;
    }

    private static int getLimit(RepairTimeSetting setting, UnaryOperator<String> settings) {
        return Integer.parseInt(setting.read(settings));
    }

    /**
     * @param unit a damaged unit
     *
     * @return {@code true} if there is time to repair everything
     */
    public boolean isCompleteRepairPossible(DamagedUnit unit) {
        return (this != HASTY) || (unit.condition() == Condition.INTACT);
    }

    /**
     * @param unit     a unit before its repair
     * @param isOmni   {@code true} for an Omni unit
     * @param settings gives the value of a server setting by its name
     *
     * @return {@code true} if it misses the next battle after the repair
     */
    public boolean isWaitNeededFor(DamagedUnit unit, boolean isOmni, UnaryOperator<String> settings) {
        boolean isLightlyDamagedOmni = isOmni && (unit.condition() == Condition.DAMAGED);
        if (isLightlyDamagedOmni && Boolean.parseBoolean(RepairTimeSetting.OMNI_READY.read(settings))) {
            return false;
        }
        return wait.isNeededFor(unit);
    }
}
