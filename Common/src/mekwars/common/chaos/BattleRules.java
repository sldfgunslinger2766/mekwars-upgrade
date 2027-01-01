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

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * What a battle costs in warchest points (WP), and what it pays. Each side has the same objectives, and each player of a
 * side pays and earns the full amount.
 *
 * @param attackerCost    the WP that an attacker pays to begin the battle
 * @param defenderCost    the WP that a defender pays to join it
 * @param winReward       the WP for the winners
 * @param lossReward      the WP for the losers; in a draw both sides are losers
 * @param destroy         the objective of destroying a share of the enemy's BV
 * @param keep            the objective of keeping a share of the own BV
 * @param buildingsReward the WP for attackers who destroyed enough buildings, or else for the defenders
 * @param botPercent      how much of all rewards a battle against a bot pays, in percent
 */
public record BattleRules(int attackerCost, int defenderCost, int winReward, int lossReward, Share destroy, Share keep,
                          int buildingsReward, int botPercent) {
    private static final int PERCENT = 100;

    /** What can be rewarded. */
    public enum Objective {
        WIN, LOSS, DESTROY, KEEP, BUILDINGS
    }

    /**
     * An objective that depends on a share of BV.
     *
     * @param reward  the WP for reaching it
     * @param percent the least share in percent
     */
    public record Share(int reward, int percent) {
        private boolean isReached(int part, int whole) {
            return (whole > 0) && (((long) part * PERCENT) >= ((long) whole * percent));
        }
    }

    /**
     * How a battle ended for one side.
     *
     * @param isWinner             {@code true} if it has won
     * @param ownValue             the BV of its units at the beginning
     * @param ownLosses            the BV of those that were destroyed or had to be salvaged
     * @param enemyValue           the BV of the other side at the beginning
     * @param enemyLosses          the BV of those that were destroyed or had to be salvaged
     * @param hasReachedBuildings  {@code true} if the buildings of the operation ended as this side wanted
     */
    public record Outcome(boolean isWinner, int ownValue, int ownLosses, int enemyValue, int enemyLosses,
                          boolean hasReachedBuildings) {}

    /**
     * @param isAttacker {@code true} for an attacker, {@code false} for a defender
     *
     * @return the WP that this player pays
     */
    public int getCost(boolean isAttacker) {
        return isAttacker ? attackerCost : defenderCost;
    }

    /**
     * @param outcome how the battle ended for the side of the player
     * @param percent how much of the rewards the player gets, in percent
     *
     * @return the WP for each objective that was reached and pays something, in the order of {@link Objective}
     */
    public Map<Objective, Integer> getRewards(Outcome outcome, int percent) {
        Map<Objective, Integer> rewards = new EnumMap<>(Objective.class);
        rewards.put(outcome.isWinner() ? Objective.WIN : Objective.LOSS, outcome.isWinner() ? winReward : lossReward);
        if (destroy.isReached(outcome.enemyLosses(), outcome.enemyValue())) {
            rewards.put(Objective.DESTROY, destroy.reward());
        }
        if (keep.isReached(outcome.ownValue() - outcome.ownLosses(), outcome.ownValue())) {
            rewards.put(Objective.KEEP, keep.reward());
        }
        if (outcome.hasReachedBuildings()) {
            rewards.put(Objective.BUILDINGS, buildingsReward);
        }
        rewards.replaceAll((objective, reward) -> (int) (((long) reward * percent) / PERCENT));
        rewards.values().removeIf(reward -> reward <= 0);
        return Collections.unmodifiableMap(rewards);
    }
}
