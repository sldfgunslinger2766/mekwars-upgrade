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

/**
 * What training costs where every pilot can improve: in the Chaos Campaign, and in Chaos Campaign: Mercenaries with
 * {@link MercenaryPilots#ALL_PILOTS}. The operator can change all numbers.
 *
 * <p>The prices are those for Mek pilots. The first one of a list is for improving a skill from 1 to 0, the next one from
 * 2 to 1, and so on; the last one also counts for all worse skills.</p>
 *
 * @param gunneryPrices          the SP for one step of gunnery
 * @param pilotingPrices         the SP for one step of piloting
 * @param abilityPrice           the SP for a special ability, or for its next level; 0 if they are not for sale
 * @param idleFactor             how many times as much a pilot costs who did not fight
 * @param onlyBetweenContracts   {@code true} if pilots train only between two contracts, {@code false} after each battle
 * @param freeAdvances           up to this difference in advances, the weaker side gets nothing
 * @param battleValuePerAdvance  the BV that the weaker side gets for each further advance of the stronger one
 * @param limit                  how much a pilot can learn between two battles
 */
public record PilotTrainingRules(List<Integer> gunneryPrices, List<Integer> pilotingPrices, int abilityPrice,
                                 int idleFactor, boolean onlyBetweenContracts, int freeAdvances,
                                 int battleValuePerAdvance, TrainingLimit limit) {
    /** Refuses numbers with which the rules make no sense, and copies the lists. */
    public PilotTrainingRules {
        gunneryPrices = List.copyOf(gunneryPrices);
        pilotingPrices = List.copyOf(pilotingPrices);
        boolean isPriceMissing = gunneryPrices.isEmpty() || pilotingPrices.isEmpty();
        boolean isNegative = (freeAdvances < 0) || (battleValuePerAdvance < 0) || (abilityPrice < 0)
                                   || isAnyNegative(gunneryPrices)
                                   || isAnyNegative(pilotingPrices);
        if (isPriceMissing || isNegative || (idleFactor < 1)) {
            throw new IllegalArgumentException("Impossible rules for training");
        }
    }

    private static boolean isAnyNegative(List<Integer> prices) {
        return prices.stream().anyMatch(price -> price < 0);
    }

    /**
     * @param skill     the present gunnery skill, where a lower number is better
     * @param hasFought {@code false} if the pilot did not fight in the last battle, or in the last contract if pilots train
     *                  only between contracts
     *
     * @return the SP for improving it by one
     */
    public int getGunneryPrice(int skill, boolean hasFought) {
        return getPrice(gunneryPrices, skill, hasFought);
    }

    /**
     * @param skill     the present piloting skill, where a lower number is better
     * @param hasFought see {@link #getGunneryPrice}
     *
     * @return the SP for improving it by one
     */
    public int getPilotingPrice(int skill, boolean hasFought) {
        return getPrice(pilotingPrices, skill, hasFought);
    }

    private int getPrice(List<Integer> prices, int skill, boolean hasFought) {
        if (skill < 1) {
            throw new IllegalArgumentException("This skill cannot be improved: " + skill);
        }
        int price = prices.get(Math.min(skill, prices.size()) - 1);
        return hasFought ? price : Math.multiplyExact(price, idleFactor);
    }

    /**
     * Compares the training of two forces. Each improved skill and each special ability is an advance.
     *
     * @param ownAdvances      the advances of all pilots of the player
     * @param opponentAdvances those of the opponent
     *
     * @return the BV that the player can bring in addition; 0 for the side with the better pilots
     */
    public int getAdvanceBonus(int ownAdvances, int opponentAdvances) {
        int counted = Math.max(0, opponentAdvances - ownAdvances - freeAdvances);
        return Math.multiplyExact(counted, battleValuePerAdvance);
    }
}
