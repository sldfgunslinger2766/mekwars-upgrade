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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;

/**
 * How long a contract is, how many tracks (battles) it has, and in which of its months they are. The player knows the
 * length before signing; the others are rolled after it. The defaults are the tables of Hot Spots: Draconis Reach, pp. 144 and 147; the operator can change all values.
 *
 * @param lengths     the length in months for each type of contract
 * @param counts      the number of tracks for each type of contract, for the results 2 to 12 of 2D6
 * @param leastTracks the least number of tracks, whatever the dice say; 0 as in the book, which has no such rule
 * @param shortMonths contracts of at most so many months use the short table
 * @param shortTable  the tracks in each month of a short contract: a list for each number of tracks, from 1 on, with an
 *                    entry for each result of 1D6
 * @param longTable   the same for all other contracts
 */
public record TrackRules(Map<ContractType, Integer> lengths, Map<ContractType, List<Integer>> counts, int leastTracks, int shortMonths,
                         List<List<List<Integer>>> shortTable, List<List<List<Integer>>> longTable) {
    private static final int LEAST_DICE = 2;
    private static final int MOST_DICE = 12;

    /** Refuses tables that do not have a value for each type of contract. */
    public TrackRules {
        lengths = Map.copyOf(lengths);
        counts = Map.copyOf(counts);
        int types = ContractType.values().length;
        boolean isComplete = (lengths.size() == types) && (counts.size() == types) && !shortTable.isEmpty()
                                   && !longTable.isEmpty();
        if (!isComplete || (leastTracks < 0)) {
            throw new IllegalArgumentException("Impossible rules for tracks");
        }
    }

    /**
     * @param type the type of the contract
     *
     * @return its length in months
     */
    public int getLength(ContractType type) {
        return lengths.get(type);
    }

    /**
     * @param type the type of the contract
     * @param dice the sum of 2D6
     *
     * @return the number of tracks, which can be 0
     */
    public int getTrackCount(ContractType type, int dice) {
        if ((dice < LEAST_DICE) || (dice > MOST_DICE)) {
            throw new IllegalArgumentException("Not a result of 2D6: " + dice);
        }
        return Math.max(leastTracks, counts.get(type).get(dice - LEAST_DICE));
    }

    /**
     * Spreads the tracks over the months of a contract. The tables are for contracts of three and six months. A shorter
     * contract has the tracks of the months that it lacks in its last month; a longer one has none in its later months.
     * More tracks than the table has are rolled in several parts.
     *
     * @param tracks the number of tracks, see {@link #getTrackCount}
     * @param months the length of the contract in months
     * @param die    gives a result of 1D6 each time
     *
     * @return the number of tracks in each month of the contract, together exactly {@code tracks}
     */
    public List<Integer> rollMonths(int tracks, int months, IntSupplier die) {
        if ((tracks < 0) || (months < 1)) {
            throw new IllegalArgumentException("No contract has " + tracks + " tracks in " + months + " months");
        }
        List<List<List<Integer>>> table = (months <= shortMonths) ? shortTable : longTable;
        List<Integer> schedule = new ArrayList<>(Collections.nCopies(months, 0));
        int remaining = tracks;
        while (remaining > 0) {
            int part = Math.min(remaining, table.size());
            List<Integer> entry = table.get(part - 1).get(die.getAsInt() - 1);
            for (int month = 0; month < entry.size(); month++) {
                int contractMonth = Math.min(month, months - 1);
                schedule.set(contractMonth, schedule.get(contractMonth) + entry.get(month));
            }
            remaining -= part;
        }
        return List.copyOf(schedule);
    }
}
