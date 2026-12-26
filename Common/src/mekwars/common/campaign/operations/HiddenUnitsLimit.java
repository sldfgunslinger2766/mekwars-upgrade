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

package mekwars.common.campaign.operations;

import java.util.ArrayList;
import java.util.List;

import megamek.codeUtilities.MathUtility;
import megamek.common.units.Entity;

/**
 * How much of its army each side may hide in a battle. The operation sets it, and the host of the battle applies it.
 *
 * @param type  what is limited
 * @param value the highest allowed value: percent, units or battle value, depending on the type
 */
public record HiddenUnitsLimit(Type type, int value) {
    /** What is limited. The operation editor saves the index, so the order is the format of the operation files. */
    public enum Type {
        /** Every unit may be hidden */
        NONE,
        /** The hidden units, in percent of all units of the army */
        PERCENT_OF_UNITS,
        /** The battle value of the hidden units, in percent of that of the army */
        PERCENT_OF_BATTLE_VALUE,
        /** The number of hidden units */
        UNITS,
        /** The battle value of all hidden units together */
        BATTLE_VALUE
    }

    /** No limit, as long as the campaign server has not sent one */
    public static final HiddenUnitsLimit UNLIMITED = new HiddenUnitsLimit(Type.NONE, 0);
    /** The setting of an operation for the type */
    public static final String TYPE_KEY = "HiddenUnitsLimitType";
    /** The setting of an operation for the value */
    public static final String VALUE_KEY = "HiddenUnitsLimit";
    /** The start of the message that tells a host the limit */
    public static final String TOKEN = "HUL";

    private static final String SEPARATOR = "|";
    private static final int PERCENT = 100;

    /**
     * @param operation the kind of the battle
     *
     * @return its limit; none if the type is invalid
     */
    public static HiddenUnitsLimit of(Operation operation) {
        return create(operation.getIntValue(TYPE_KEY), operation.getIntValue(VALUE_KEY));
    }

    /**
     * @param message what {@link #toMessage()} returned, without the token
     *
     * @return the limit; none if the message is invalid
     */
    public static HiddenUnitsLimit parse(String message) {
        String[] parts = message.split("\\" + SEPARATOR);
        if (parts.length != 2) {
            return UNLIMITED;
        }
        return create(MathUtility.parseInt(parts[0].trim(), 0), MathUtility.parseInt(parts[1].trim(), 0));
    }

    private static HiddenUnitsLimit create(int type, int value) {
        boolean isKnown = (type > 0) && (type < Type.values().length);
        return isKnown ? new HiddenUnitsLimit(Type.values()[type], Math.max(0, value)) : UNLIMITED;
    }

    /**
     * @return the message for the host of a battle
     */
    public String toMessage() {
        return TOKEN + SEPARATOR + type.ordinal() + SEPARATOR + value;
    }

    /**
     * Finds the units that may not be hidden because the limit is reached. Units count in the order of the army; one
     * that is too much does not keep later ones from being hidden, if they still fit.
     *
     * @param army all units of one player
     *
     * @return the hidden units that are too much
     */
    public List<Entity> findExcess(List<Entity> army) {
        List<Entity> excess = new ArrayList<>();
        if (type == Type.NONE) {
            return excess;
        }
        long total = 0;
        for (Entity unit : army) {
            total += getSize(unit);
        }
        boolean isPercentage = (type == Type.PERCENT_OF_UNITS) || (type == Type.PERCENT_OF_BATTLE_VALUE);
        long allowed = isPercentage ? ((total * value) / PERCENT) : value;
        long hidden = 0;
        for (Entity unit : army) {
            if (!unit.isHidden()) {
                continue;
            }
            long size = getSize(unit);
            if ((hidden + size) <= allowed) {
                hidden += size;
            } else {
                excess.add(unit);
            }
        }
        return excess;
    }

    private int getSize(Entity unit) {
        boolean isBattleValue = (type == Type.BATTLE_VALUE) || (type == Type.PERCENT_OF_BATTLE_VALUE);
        return isBattleValue ? unit.calculateBattleValue() : 1;
    }
}
