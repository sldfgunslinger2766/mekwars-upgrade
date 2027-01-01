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
 * How the Reputation of a player changes in Chaos Campaign: Mercenaries, and what rank it gives. This class only
 * calculates: it does not know players, contracts or where the values are saved. The operator can change all numbers.
 *
 * <p>Reputation can become negative. A debt lowers it only until the debt is paid, so the saved Reputation stays as it is,
 * and {@link #getEffectiveReputation} gives the one that counts.</p>
 *
 * @param start                the Reputation of a new player
 * @param contractWon          what a contract that was won adds
 * @param battleWon            what each battle that was won adds
 * @param battleLost           what each battle that was lost costs
 * @param brokenShare          the share of the Reputation that a broken contract costs, from 0 to 1
 * @param leastBrokenLoss      the least that a broken contract costs
 * @param escapeLoss           what a broken contract costs if the force is too small to go on
 * @param escapeShare          the force is too small below this share of the BV limit for a battle, from 0 to 1
 * @param debtMonths           each time a debt lasts this many months, it lowers the Reputation by one; 0: never
 * @param piracyIncomePerPoint a pirate who is found out loses one point for each started amount of this size, in SP
 * @param buildingsPerTrack    more destroyed buildings than this for each battle, without an order, cost Reputation
 * @param buildingsLoss        what these buildings cost
 * @param secondRank           the Reputation for the second rank of a House or Clan command
 * @param thirdRank            the Reputation for the third rank
 */
public record ReputationRules(int start, int contractWon, int battleWon, int battleLost, double brokenShare, int leastBrokenLoss, int escapeLoss, double escapeShare,
                              int debtMonths, int piracyIncomePerPoint, int buildingsPerTrack, int buildingsLoss,
                              int secondRank, int thirdRank) {
    /** The highest rank of a House or Clan command. */
    public static final int HIGHEST_RANK = 3;

    /** Refuses numbers with which the rules make no sense. */
    public ReputationRules {
        boolean hasNegativeChange = (contractWon < 0) || (battleWon < 0) || (battleLost < 0) || (leastBrokenLoss < 0) || (escapeLoss < 0) || (buildingsLoss < 0)
                                          || (buildingsPerTrack < 0);
        boolean isOutOfRange = !isShare(escapeShare) || !isShare(brokenShare) || (debtMonths < 0)
                                     || (piracyIncomePerPoint < 1) || (secondRank > thirdRank);
        if (hasNegativeChange || isOutOfRange) {
            throw new IllegalArgumentException("Impossible rules for Reputation");
        }
    }

    private static boolean isShare(double value) {
        return (value >= 0) && (value <= 1);
    }

    /**
     * @param reputation the Reputation before the contract ended
     *
     * @return the Reputation after a contract that was won. A contract that was lost, but not broken, changes nothing.
     */
    public int afterContractWon(int reputation) {
        return reputation + contractWon;
    }

    /**
     * @param reputation the Reputation before the battle
     * @param own        the result of the player
     * @param opponent   the result of the opponent
     *
     * @return the Reputation afterwards; a draw changes nothing
     */
    public int afterBattle(int reputation, TrackResult own, TrackResult opponent) {
        if (own.isSuccess() == opponent.isSuccess()) {
            return reputation;
        }
        return own.isSuccess() ? (reputation + battleWon) : (reputation - battleLost);
    }

    /**
     * Calculates what is left after a player broke a contract.
     *
     * @param reputation  the Reputation before
     * @param battleValue the BV of all units that the player has left for the contract
     * @param limit       the BV limit for a battle at the Scale of the contract
     *
     * @return the Reputation afterwards
     */
    public int afterContractBroken(int reputation, int battleValue, int limit) {
        boolean isTooSmall = battleValue < (limit * escapeShare);
        // rounded up, against the one who broke the contract
        int loss = (int) Math.ceil(Math.max(reputation, 0) * brokenShare);
        return reputation - (isTooSmall ? escapeLoss : Math.max(loss, leastBrokenLoss));
    }

    /**
     * @param reputation the Reputation before
     * @param income     what the piracy earned, in SP
     *
     * @return the Reputation of a pirate who was found out
     */
    public int afterPiracyFoundOut(int reputation, int income) {
        return reputation - Math.ceilDiv(Math.max(income, 0), piracyIncomePerPoint);
    }

    /**
     * @param reputation the Reputation before
     * @param buildings  the buildings that the player destroyed during the contract without an order
     * @param tracks     the battles of the contract that were played
     *
     * @return the Reputation after the contract
     */
    public int afterBuildingsDestroyed(int reputation, int buildings, int tracks) {
        return (buildings > ((long) tracks * buildingsPerTrack)) ? (reputation - buildingsLoss) : reputation;
    }

    /**
     * @param reputation   the saved Reputation
     * @param monthsInDebt for how many months the player has been in debt without a break; 0 without a debt
     *
     * @return the Reputation that counts for contracts
     */
    public int getEffectiveReputation(int reputation, int monthsInDebt) {
        return reputation - ((debtMonths == 0) ? 0 : (Math.max(monthsInDebt, 0) / debtMonths));
    }

    /**
     * Calculates the rank in a House or Clan command. It rises with the Reputation, but is lost only when the Reputation
     * falls to the level of a rank that is two lower, and then only by one.
     *
     * @param reputation  the Reputation
     * @param presentRank the rank until now, from 1 to {@link #HIGHEST_RANK}
     *
     * @return the new rank
     */
    public int getRank(int reputation, int presentRank) {
        int earnedRank = (reputation >= thirdRank) ? HIGHEST_RANK : ((reputation >= secondRank) ? 2 : 1);
        if (earnedRank >= presentRank) {
            return earnedRank;
        }
        return ((presentRank - earnedRank) >= 2) ? (presentRank - 1) : presentRank;
    }
}
