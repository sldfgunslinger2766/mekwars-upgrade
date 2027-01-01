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

/**
 * How large the forces of a campaign and of its battles are, when units are bought by BV. All prices are those of
 * {@link ForcePrice}. The operator can change all values.
 *
 * @param budget             the BV for the force of each side
 * @param pilotSteps         by how many steps pilots count as worse with {@link ForceAdvantage#SKILLED_PILOTS}
 * @param freeSupport        the support points of a side with {@link ForceAdvantage#FREE_SUPPORT}
 * @param budgetPerPoint     the BV that the budget grows by for each of these points
 * @param battlePerPoint     the BV that the side can bring to each battle in addition, for each of these points
 * @param isOnlyForSupport   {@code true} if only vehicles and infantry can use these additions
 */
public record ForceRules(int budget, int pilotSteps, int freeSupport, int budgetPerPoint, int battlePerPoint,
                         boolean isOnlyForSupport) {
    /** Refuses numbers with which the rules make no sense. */
    public ForceRules {
        boolean isNegative = (pilotSteps < 0) || (freeSupport < 0) || (budgetPerPoint < 0) || (battlePerPoint < 0);
        if (isNegative || (budget < 1)) {
            throw new IllegalArgumentException("Impossible rules for forces");
        }
    }

    /**
     * The price of a force, in two parts because a rule can treat them differently.
     *
     * @param main    the price of all Meks, fighters and other units
     * @param support the price of vehicles and infantry
     */
    public record Price(int main, int support) {
        /** @return the price of all units */
        public int total() {
            return Math.addExact(main, support);
        }
    }

    /**
     * The highest price of a force.
     *
     * @param base     what every unit can use
     * @param addition what comes from an advantage
     */
    public record Limit(int base, int addition) {
        /** @return the highest price together */
        public int total() {
            return Math.addExact(base, addition);
        }
    }

    /**
     * @param advantage the advantage of the side
     *
     * @return by how many steps its pilots count as worse, for {@link ForcePrice}
     */
    public int getPilotSteps(ForceAdvantage advantage) {
        return (advantage == ForceAdvantage.SKILLED_PILOTS) ? pilotSteps : 0;
    }

    /**
     * @param advantage the advantage of the side
     *
     * @return the highest price of its force for the whole campaign
     */
    public Limit getBudget(ForceAdvantage advantage) {
        return new Limit(budget, getAddition(advantage, budgetPerPoint));
    }

    /**
     * Calculates the limit for a battle from the force of the side itself. It needs the price at the beginning of the
     * campaign, so that losses do not make the battles smaller.
     *
     * @param advantage  the advantage of the side
     * @param forcePrice what the side has paid for its force
     * @param percent    the part of the force that the battle allows
     *
     * @return the highest price of its units in the battle
     */
    public Limit getBattleLimit(ForceAdvantage advantage, int forcePrice, int percent) {
        // what the side has bought with its advantage already is in the addition
        int counted = Math.min(forcePrice, budget);
        return new Limit(getPart(counted, percent), getAddition(advantage, battlePerPoint));
    }

    /**
     * Calculates the limit for a battle from the force of the opponent.
     *
     * @param advantage     the advantage of this side
     * @param opponentPrice the price of the units that the opponent brings
     * @param opponentLimit the limit of the opponent; the additions of the opponent do not count for this side
     * @param percent       the size of this side in percent of the opponent, as the battle demands
     *
     * @return the highest price of the units of this side
     */
    public Limit getOpposingLimit(ForceAdvantage advantage, int opponentPrice, Limit opponentLimit, int percent) {
        int counted = Math.min(opponentPrice, opponentLimit.base());
        return new Limit(getPart(counted, percent), getAddition(advantage, battlePerPoint));
    }

    /**
     * @param price the price of a force
     * @param limit its highest price, for the campaign or for a battle
     *
     * @return {@code true} if the force is not too large
     */
    public boolean isAllowed(Price price, Limit limit) {
        boolean isMainAllowed = !isOnlyForSupport || (price.main() <= limit.base());
        return isMainAllowed && (price.total() <= limit.total());
    }

    private int getAddition(ForceAdvantage advantage, int valuePerPoint) {
        return (advantage == ForceAdvantage.FREE_SUPPORT) ? Math.multiplyExact(freeSupport, valuePerPoint) : 0;
    }

    private static int getPart(int price, int percent) {
        return Math.toIntExact(((long) price * percent) / 100);
    }
}
