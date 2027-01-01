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

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * How the campaign on a front stands. {@link FrontCampaign} makes each state from the one before it.
 *
 * @param region       the key of the region for which both sides fight, or an empty text if the invader must choose one
 * @param choices      the keys of the regions between which the invader must choose; empty if there is a region
 * @param isAfterLoss  {@code true} if the front came here because the invader lost another region
 * @param isReturn     {@code true} if the front was in this region before
 * @param invaderWins  the battles for this region that the invader has won
 * @param defenderWins the battles for this region that the defender has won
 * @param battles      all battles for this region, also those without a winner
 * @param regionsDone  how many regions have been decided
 * @param momentum     1 if the invader has the momentum, -1 for the defender, 0 if no side has it
 * @param objectives   the keys of the objectives that the invader has won; they are never lost again
 * @param visited      the keys of all regions in which the front was
 * @param played       the keys of all tracks that have been played
 * @param playedHere   the keys of the tracks that have been played for this region, in this or an earlier visit, and that
 *                     are played only once
 * @param won          the keys of all tracks that the invader has won
 * @param outcome      how the campaign has ended, or {@link Outcome#RUNNING}
 */
public record FrontState(String region, List<String> choices, boolean isAfterLoss, boolean isReturn, int invaderWins,
                         int defenderWins, int battles, int regionsDone, int momentum, Set<String> objectives,
                         Set<String> visited, Set<String> played, Set<String> playedHere, Set<String> won,
                         Outcome outcome) {
    /** How a campaign ends. */
    public enum Outcome {
        /** It has not ended. */
        RUNNING,
        /** The invader has all objectives. */
        INVADER_WINS,
        /** The defender has stopped the invader. */
        DEFENDER_WINS,
        /** No side has won. */
        DRAW
    }

    /** Copies the collections; the sets are sorted so that saved files do not change without a reason. */
    public FrontState {
        choices = List.copyOf(choices);
        objectives = Collections.unmodifiableSet(new TreeSet<>(objectives));
        visited = Collections.unmodifiableSet(new TreeSet<>(visited));
        played = Collections.unmodifiableSet(new TreeSet<>(played));
        playedHere = Collections.unmodifiableSet(new TreeSet<>(playedHere));
        won = Collections.unmodifiableSet(new TreeSet<>(won));
    }

    /** @return {@code true} if the next battle can be prepared */
    public boolean isReadyForBattle() {
        return (outcome == Outcome.RUNNING) && !region.isEmpty();
    }
}
