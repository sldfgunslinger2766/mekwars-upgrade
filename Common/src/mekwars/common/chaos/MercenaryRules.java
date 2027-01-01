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

import java.util.Collection;

/**
 * Limits, pay and values of Chaos Campaign: Mercenaries. This class only calculates: it does not know players or
 * contracts. The operator can change all numbers.
 *
 * <p>MekWars has no battlefield support points. What the books give in such points is given as BV instead, for the handicap
 * of pilots and in the limit of a battle. Count the BV of units without the skills of their pilots here, because the
 * handicap is the compensation for skills.</p>
 *
 * @param battleValuePerScale    the BV that a player can bring to a battle, for each point of Scale
 * @param contractPercent        the BV for a whole contract, in percent of that for a battle
 * @param unitsPerScale          the units for a battle or contract, for each point of Scale; infantry counts half; 0: no limit
 * @param battleValuePerHandicap the BV for one point of handicap
 * @param combatPay              the SP for a success in a battle, for each point of Scale
 * @param unsuccessfulPercent    the combat pay without success, in percent
 * @param allObjectivesPercent   the combat pay for all objectives, in percent
 * @param maintenance            the SP that a player pays each month, for each point of Scale
 * @param basePay                the SP of a month with 100 percent base pay, for each point of Scale
 * @param travelPrice            the SP for the travel to a contract, for each point of Scale
 * @param sellingPercent         the SP for a unit, in percent of its BV; also the value of salvage
 * @param damagedSellingPercent  the same for a unit with damage
 */
public record MercenaryRules(int battleValuePerScale, int contractPercent, int unitsPerScale, int battleValuePerHandicap,
                             int combatPay, int unsuccessfulPercent, int allObjectivesPercent, int maintenance,
                             int basePay, int travelPrice, int sellingPercent, int damagedSellingPercent) {
    /** Refuses numbers with which the rules make no sense. */
    public MercenaryRules {
        boolean isLimitImpossible = (battleValuePerScale < 1) || (contractPercent < 100) || (unitsPerScale < 0);
        boolean isPriceImpossible = (battleValuePerHandicap < 0) || (combatPay < 0) || (unsuccessfulPercent < 0)
                                          || (allObjectivesPercent < 0) || (maintenance < 0) || (basePay < 0)
                                          || (travelPrice < 0) || (sellingPercent < 0) || (damagedSellingPercent < 0);
        if (isLimitImpossible || isPriceImpossible) {
            throw new IllegalArgumentException("Impossible rules for mercenaries");
        }
    }

    /**
     * @param scale the Scale of the battle
     *
     * @return the highest BV of a force in it, without the handicap
     */
    public int getBattleLimit(int scale) {
        return Math.multiplyExact(battleValuePerScale, scale);
    }

    /**
     * @param scale the Scale of the contract
     *
     * @return the highest BV of all units that a player takes along
     */
    public int getContractLimit(int scale) {
        return Math.toIntExact(((long) getBattleLimit(scale) * contractPercent) / 100);
    }

    /**
     * @param scale    the Scale of the battle or contract
     * @param units    the units without infantry
     * @param infantry the units of infantry, two of which count as one unit
     *
     * @return {@code true} if these are not too many
     */
    public boolean isUnitCountAllowed(int scale, int units, int infantry) {
        return (unitsPerScale == 0) || ((2L * units) + infantry) <= (2L * unitsPerScale * scale);
    }

    /**
     * @param handicaps the handicaps of the named pilots in a battle
     *
     * @return their average, rounded up; 0 without named pilots
     */
    public static int getAverageHandicap(Collection<Integer> handicaps) {
        long sum = 0;
        for (int handicap : handicaps) {
            sum += handicap;
        }
        return handicaps.isEmpty() ? 0 : Math.toIntExact(Math.ceilDiv(sum, (long) handicaps.size()));
    }

    /**
     * @param ownHandicap      the average handicap of the player
     * @param opponentHandicap the average handicap of the opponent
     *
     * @return the BV that the player can bring in addition; 0 for the side with the better pilots
     */
    public int getHandicapBonus(int ownHandicap, int opponentHandicap) {
        return Math.multiplyExact(Math.max(0, opponentHandicap - ownHandicap), battleValuePerHandicap);
    }

    /**
     * @param battleValue the BV of the force that the player brings to the battle
     * @param percent     the size of the opposing force in percent of it, as the battle demands
     *
     * @return the highest BV of the opposing force
     */
    public static int getOpposingForce(int battleValue, int percent) {
        return Math.toIntExact(((long) battleValue * percent) / 100);
    }

    /**
     * @param result the result of the player
     * @param scale  the Scale of the battle, which can be lower than that of the contract
     *
     * @return the combat pay in SP
     */
    public int getCombatPay(TrackResult result, int scale) {
        int percent = switch (result) {
            case NOTHING_DONE -> 0;
            case UNSUCCESSFUL -> unsuccessfulPercent;
            case SUCCESSFUL -> 100;
            case ALL_OBJECTIVES -> allObjectivesPercent;
        };
        return Math.toIntExact(Math.ceilDiv((long) combatPay * scale * percent, 100L));
    }

    /**
     * @param scale the Scale of the contract
     *
     * @return the maintenance of a month in SP
     */
    public int getMaintenance(int scale) {
        return Math.multiplyExact(maintenance, scale);
    }

    /**
     * @param scale   the Scale of the contract
     * @param percent the base pay of the contract in percent
     *
     * @return the base pay of a month in SP
     */
    public int getBasePay(int scale, int percent) {
        return Math.toIntExact(((long) basePay * scale * percent) / 100);
    }

    /**
     * @param scale the Scale of the contract
     *
     * @return the price of the travel in SP
     */
    public int getTravelPrice(int scale) {
        return Math.multiplyExact(travelPrice, scale);
    }

    /**
     * A unit costs its BV in SP.
     *
     * @param battleValue the BV of a unit
     * @param isRepaired  {@code false} if it has damage
     *
     * @return the SP for selling it
     */
    public int getSellingPrice(int battleValue, boolean isRepaired) {
        return Math.toIntExact(((long) battleValue * (isRepaired ? sellingPercent : damagedSellingPercent)) / 100);
    }

    /**
     * @param battleValue the BV of all units that were salvaged; their damage does not matter
     * @param percent     the salvage rights of the contract
     *
     * @return the SP that the player gets for them
     */
    public int getSalvageShare(int battleValue, int percent) {
        return Math.toIntExact(((long) getSellingPrice(battleValue, true) * percent) / 100);
    }
}
