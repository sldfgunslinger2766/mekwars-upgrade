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

import megamek.common.battleValue.BVCalculator;
import megamek.common.units.Crew;
import megamek.common.units.Entity;

/**
 * The price of units in a campaign whose forces are bought by BV. It only differs from the BV for a side with
 * {@link ForceAdvantage#SKILLED_PILOTS}; the real BV still counts for pay, salvage and everything else.
 */
public final class ForcePrice {
    /** The worst skill for which the rules have a BV. */
    private static final int WORST_SKILL = 8;

    private ForcePrice() {}

    /**
     * Calculates a price only from numbers, for example for a unit that nobody owns yet.
     *
     * @param battleValue the BV with a pilot of 4/5, for whom it does not change
     * @param gunnery     the gunnery of the pilot
     * @param piloting    the piloting of the pilot
     * @param steps       by how many steps the pilot counts as worse
     *
     * @return the price in BV
     */
    public static int getPrice(int battleValue, int gunnery, int piloting, int steps) {
        return (int) Math.round(battleValue
                                      * BVCalculator.bvSkillMultiplier(getWorse(gunnery, steps), getWorse(piloting, steps)));
    }

    private static int getWorse(int skill, int steps) {
        return Math.max(skill, Math.min(WORST_SKILL, skill + steps));
    }

    /**
     * Calculates the price of a unit with its pilot. MegaMek decides which skills and implants count for this kind of unit.
     *
     * @param entity      the unit; its pilot is the same afterwards
     * @param battleValue the BV of the unit as the campaign shows it, which can have parts that MegaMek does not know;
     *                    these are paid in full
     * @param steps       by how many steps the pilot counts as worse
     *
     * @return the price in BV
     */
    public static int getPrice(Entity entity, int battleValue, int steps) {
        Crew crew = entity.getCrew();
        if ((crew == null) || (steps <= 0)) {
            return battleValue;
        }
        int realValue = entity.calculateBattleValue();
        int slots = crew.getSlotCount();
        int[] gunnery = new int[slots];
        int[] piloting = new int[slots];
        for (int slot = 0; slot < slots; slot++) {
            gunnery[slot] = crew.getGunnery(slot);
            piloting[slot] = crew.getPiloting(slot);
        }
        try {
            for (int slot = 0; slot < slots; slot++) {
                crew.setGunnery(getWorse(gunnery[slot], steps), slot);
                crew.setPiloting(getWorse(piloting[slot], steps), slot);
            }
            return Math.max(0, battleValue - (realValue - entity.calculateBattleValue()));
        } finally {
            for (int slot = 0; slot < slots; slot++) {
                crew.setGunnery(gunnery[slot], slot);
                crew.setPiloting(piloting[slot], slot);
            }
        }
    }
}
