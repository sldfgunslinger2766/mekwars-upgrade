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
package mekwars.common.campaign.fronts;

/**
 * A battle on a front between two players, from the dice to its result. Its track and its attacker are known before the
 * players choose their armies, because both decide how large the armies can be.
 *
 * @param number      the number of the battle in this campaign
 * @param invader     the permanent number of the player who fights for the invader
 * @param defender    the permanent number of the player who fights for the defender
 * @param region      the key of the region
 * @param regionsDone how many regions had been decided when the dice were rolled. If it is another number now, the battle
 *                    no longer counts for the region, even if the front has come back to it
 * @param track       the key of the track
 * @param attacker    the side that attacks
 * @param stage       what happens now
 * @param since       when this stage began, in milliseconds since 1970
 */
public record FrontBattle(int number, int invader, int defender, String region, int regionsDone, String track,
                          FrontSide attacker, Stage stage, long since) {
    /** What happens in a battle. */
    public enum Stage {
        /** Both players choose their armies. */
        FORCES,
        /** The battle is fought. */
        RUNNING
    }

    /** Refuses a battle without two players. */
    public FrontBattle {
        if ((number < 1) || (invader < 1) || (defender < 1) || (invader == defender) || (regionsDone < 0)
                  || region.isEmpty() || track.isEmpty()) {
            throw new IllegalArgumentException("Battle " + number + " is not possible");
        }
    }

    /**
     * @param player the permanent number of a player
     *
     * @return {@code true} if the player fights in this battle
     */
    public boolean hasPlayer(int player) {
        return (player == invader) || (player == defender);
    }

    /**
     * @param side a side
     *
     * @return the permanent number of the player who fights for it
     */
    public int getPlayer(FrontSide side) {
        return (side == FrontSide.INVADER) ? invader : defender;
    }

    /**
     * @param state how the campaign stands
     *
     * @return {@code true} if the result counts for the region in which the front is now
     */
    public boolean isCounting(FrontState state) {
        return state.isReadyForBattle() && (state.regionsDone() == regionsDone) && state.region().equals(region);
    }

    /**
     * @param next the next stage
     * @param now  the present time in milliseconds
     *
     * @return the battle in this stage
     */
    public FrontBattle withStage(Stage next, long now) {
        return new FrontBattle(number, invader, defender, region, regionsDone, track, attacker, next, now);
    }
}
