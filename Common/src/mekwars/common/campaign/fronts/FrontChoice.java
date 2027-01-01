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
import java.util.Map;
import java.util.TreeMap;

/**
 * How the invader comes to a decision about the next region.
 *
 * @param winner the permanent number of the invader's player who won the last region, or 0 if there is none, as at the
 *               beginning of a campaign
 * @param since  when the choice began, in milliseconds since 1970
 * @param votes  the keys of the regions by the permanent numbers of the players who voted for them
 */
public record FrontChoice(int winner, long since, Map<Integer, String> votes) {
    /** Nothing has to be chosen. */
    public static final FrontChoice NONE = new FrontChoice(0, 0, Map.of());

    /** Copies the votes, which are sorted so that saved files do not change without a reason. */
    public FrontChoice {
        votes = Collections.unmodifiableMap(new TreeMap<>(votes));
    }

    /**
     * @param player the permanent number of a player
     * @param region the key of a region
     *
     * @return the choice with this vote, which replaces an earlier one of the player
     */
    public FrontChoice withVote(int player, String region) {
        Map<Integer, String> next = new TreeMap<>(votes);
        next.put(player, region);
        return new FrontChoice(winner, since, next);
    }

    /**
     * @param region the key of a region
     *
     * @return how many players have voted for it
     */
    public int countVotes(String region) {
        return Collections.frequency(votes.values(), region);
    }
}
