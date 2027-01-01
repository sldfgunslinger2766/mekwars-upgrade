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

import java.util.List;
import java.util.Map;

/**
 * How named pilots improve in Chaos Campaign: Mercenaries with {@link MercenaryPilots#NAMED_PILOTS}. Each pilot has own
 * support points (SP), which are divided among the {@link Field}s and never spent on anything else. The operator can change
 * all numbers.
 *
 * @param mostPilots     how many named pilots a player can have
 * @param hirePrice      the SP for a new one
 * @param payPerScale    how much of the combat pay can go to the named pilots of a battle, for each point of its Scale
 * @param mostPerPilot   how much one of them can get for a battle
 * @param bestPilotBonus what the best pilot of a battle gets in addition, not taken from the combat pay
 * @param levels         the levels of each field, from the first improvement on
 */
public record NamedPilotRules(int mostPilots, int hirePrice, int payPerScale, int mostPerPilot, int bestPilotBonus,
                              Map<Field, List<Level>> levels) {

    /** What a named pilot can improve. */
    public enum Field {
        /** The gunnery skill, which begins with 4. */
        GUNNERY(4, -1),
        /** The piloting skill, which begins with 5. */
        PILOTING(5, -1),
        /** The Edge for each battle, which begins with 1. */
        EDGE(1, 1);

        private final int start;
        private final int step;

        Field(int start, int step) {
            this.start = start;
            this.step = step;
        }
    }

    /**
     * One improvement of a field.
     *
     * @param supportPoints the SP of the pilot in this field that are needed for it, not only since the last level
     * @param handicap      the handicap for the field from this level on, instead of that of the last level
     */
    public record Level(int supportPoints, int handicap) {}

    /** Refuses numbers with which the rules make no sense, and copies the levels. */
    public NamedPilotRules {
        levels = Map.copyOf(levels);
        boolean isNegative = (mostPilots < 0) || (hirePrice < 0) || (payPerScale < 0) || (mostPerPilot < 0)
                                   || (bestPilotBonus < 0);
        if (isNegative || (levels.size() != Field.values().length)) {
            throw new IllegalArgumentException("Impossible rules for named pilots");
        }
        for (List<Level> fieldLevels : levels.values()) {
            int previous = 0;
            for (Level level : fieldLevels) {
                if ((level.supportPoints() <= previous) || (level.handicap() < 0)) {
                    throw new IllegalArgumentException("Each level needs more points than the one before");
                }
                previous = level.supportPoints();
            }
        }
    }

    private int countReached(Field field, int supportPoints) {
        int reached = 0;
        for (Level level : levels.get(field)) {
            if (supportPoints >= level.supportPoints()) {
                reached++;
            }
        }
        return reached;
    }

    /**
     * @param field         the field
     * @param supportPoints the SP that the pilot has in it
     *
     * @return the skill or the Edge of the pilot
     */
    public int getValue(Field field, int supportPoints) {
        return field.start + (field.step * countReached(field, supportPoints));
    }

    /**
     * @param supportPoints the SP of the pilot by field; a missing field counts as 0
     *
     * @return the handicap of the pilot, see {@link MercenaryRules#getHandicapBonus}
     */
    public int getHandicap(Map<Field, Integer> supportPoints) {
        int handicap = 0;
        for (Field field : Field.values()) {
            int reached = countReached(field, supportPoints.getOrDefault(field, 0));
            if (reached > 0) {
                handicap += levels.get(field).get(reached - 1).handicap();
            }
        }
        return handicap;
    }

    /**
     * Divides a part of the combat pay equally among the named pilots of a battle, also those who did not survive.
     *
     * @param offered   the SP that the player wants to give them together
     * @param combatPay the combat pay of the battle
     * @param scale     the Scale of the battle
     * @param pilots    the number of named pilots in it
     *
     * @return the SP for each of them, without the bonus for the best one
     */
    public int getShare(int offered, int combatPay, int scale, int pilots) {
        if ((pilots <= 0) || (offered <= 0)) {
            return 0;
        }
        int allowed = Math.min(Math.min(offered, combatPay), Math.multiplyExact(payPerScale, scale));
        return Math.min(allowed / pilots, mostPerPilot);
    }
}
