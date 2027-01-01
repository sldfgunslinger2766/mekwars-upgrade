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

import java.util.Optional;

import mekwars.common.chaos.RepairRules.Condition;
import mekwars.common.chaos.RepairRules.DamagedUnit;

/** After which repairs a unit misses the next battle of its player. The operator chooses one for the server. */
public enum RepairWait {
    /** All units can fight at once. */
    NONE("None"),
    /** Every repaired unit waits, also if only its armor was damaged. */
    ARMOR("Armor"),
    /** Units with damaged structure or components wait, and worse ones, too. */
    DAMAGED("Damaged"),
    /** Crippled and destroyed units wait. */
    CRIPPLED("Crippled"),
    /** Only destroyed units wait. */
    DESTROYED("Destroyed");

    private final String key;

    RepairWait(String key) {
        this.key = key;
    }

    /** @return the name in settings and saved files, which never changes */
    public String getKey() {
        return key;
    }

    /**
     * Finds a choice by its name in settings and saved files.
     *
     * @param key the name
     *
     * @return the choice, or empty if the name is unknown
     */
    public static Optional<RepairWait> find(String key) {
        for (RepairWait wait : values()) {
            if (wait.key.equals(key)) {
                return Optional.of(wait);
            }
        }
        return Optional.empty();
    }

    /**
     * @param unit a unit before its repair
     *
     * @return {@code true} if it misses the next battle after the repair
     */
    public boolean isNeededFor(DamagedUnit unit) {
        Condition condition = unit.condition();
        return switch (this) {
            case NONE -> false;
            case ARMOR -> unit.isArmorDamaged() || (condition != Condition.INTACT);
            case DAMAGED -> condition != Condition.INTACT;
            case CRIPPLED -> (condition == Condition.CRIPPLED) || (condition == Condition.DESTROYED);
            case DESTROYED -> condition == Condition.DESTROYED;
        };
    }
}
