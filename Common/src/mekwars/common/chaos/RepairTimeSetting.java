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

/** The settings of the time for repairs between two battles of a month. Their defaults are the table of the book. */
public enum RepairTimeSetting {
    /** Whether dice decide; otherwise it is always {@link RepairTime#STANDARD}. */
    ROLL("RepairTimeRoll", ChaosValue.SWITCH, "false"),
    /** The highest sum for {@link RepairTime#HASTY}. */
    HASTY_UP_TO("RepairTimeHastyUpTo", ChaosValue.number(1, 12), "2"),
    /** The highest sum for {@link RepairTime#STANDARD}. */
    STANDARD_UP_TO("RepairTimeStandardUpTo", ChaosValue.number(1, 12), "9"),
    /** The highest sum for {@link RepairTime#EXTENDED}. */
    EXTENDED_UP_TO("RepairTimeExtendedUpTo", ChaosValue.number(1, 12), "11"),
    /** Whether Omni units that are not crippled are ready at once in the standard time. */
    OMNI_READY("RepairTimeOmniReady", ChaosValue.SWITCH, "true");

    private final String key;
    private final ChaosValue value;
    private final String defaultValue;

    RepairTimeSetting(String key, ChaosValue value, String defaultValue) {
        this.key = key;
        this.value = value;
        this.defaultValue = defaultValue;
    }

    /** @return the name of the server setting */
    public String getKey() {
        return key;
    }

    /** @return the possible values */
    public ChaosValue getValue() {
        return value;
    }

    /** @return the value of a new server */
    public String getDefaultValue() {
        return defaultValue;
    }

    /**
     * @param settings gives the value of a server setting by its name
     *
     * @return the value of this setting, or its default if that is missing or impossible
     */
    public String read(UnaryOperator<String> settings) {
        String text = settings.apply(key);
        return ((text != null) && value.isValid(text)) ? text : defaultValue;
    }
}
