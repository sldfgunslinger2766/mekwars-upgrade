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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the number of tracks and their months with the tables of Hot Spots: Draconis Reach, p. 147. */
class TrackRulesTest {
    private static final TrackRules RULES = ChaosRulesTest.rules(Map.of()).getTrackRules();

    /** @return a die with these results, which fails if it is rolled more often */
    private static IntSupplier dice(Integer... results) {
        Iterator<Integer> iterator = List.of(results).iterator();
        return iterator::next;
    }

    private static List<Integer> months(String text) {
        return Arrays.stream(text.split("-")).map(Integer::valueOf).toList();
    }

    @ParameterizedTest
    @CsvSource({ "2, 1, 0, 2", "3, 1, 0, 2", "4, 1, 0, 2", "5, 1, 1, 2", "6, 1, 1, 3", "7, 1, 2, 3", "8, 1, 2, 4",
                 "9, 2, 3, 4", "10, 2, 4, 5", "11, 2, 4, 5", "12, 3, 5, 6" })
    void theNumbersAreThoseOfTheBook(int dice, int raid, int garrison, int invasion) {
        assertEquals(raid, RULES.getTrackCount(ContractType.RAID, dice));
        assertEquals(raid, RULES.getTrackCount(ContractType.EXPEDITION, dice));
        assertEquals(garrison, RULES.getTrackCount(ContractType.GARRISON, dice));
        assertEquals(garrison, RULES.getTrackCount(ContractType.RETAINER, dice));
        assertEquals(invasion, RULES.getTrackCount(ContractType.INVASION, dice));
    }

    @ParameterizedTest
    @CsvSource({ "RAID, 3", "EXPEDITION, 3", "GARRISON, 6", "RETAINER, 6", "INVASION, 6" })
    void theLengthsAreThoseOfTheBook(ContractType type, int months) {
        assertEquals(months, RULES.getLength(type));
        assertEquals(12, ChaosRulesTest.rules(Map.of("ContractLengthRaid", "12")).getTrackRules()
                               .getLength(ContractType.RAID));
    }

    @Test
    void onlyResultsOfTwoDiceCount() {
        assertThrows(IllegalArgumentException.class, () -> RULES.getTrackCount(ContractType.RAID, 1));
        assertThrows(IllegalArgumentException.class, () -> RULES.getTrackCount(ContractType.RAID, 13));
    }

    @ParameterizedTest
    @CsvSource({ "3, 3, 1, 0-1-2", "3, 1, 6, 1-0-0", "3, 2, 5, 0-0-2", "6, 1, 2, 0-0-0-0-1-0", "6, 4, 4, 0-2-0-1-0-1",
                 "6, 5, 6, 0-0-0-2-2-1", "6, 6, 3, 0-0-2-1-1-2",
                 // shorter: the last month takes the rest
                 "2, 3, 1, 0-3", "1, 2, 1, 2", "5, 6, 3, 0-0-2-1-3",
                 // longer: nothing happens at the end
                 "4, 2, 4, 1-0-1-0", "8, 3, 5, 0-2-0-1-0-0-0-0" })
    void theMonthsComeFromTheTable(int length, int tracks, int die, String expected) {
        assertEquals(months(expected), RULES.rollMonths(tracks, length, dice(die)));
    }

    @Test
    void everyResultHasAllTracksAndAtMostTwoInAMonth() {
        for (int length : List.of(3, 6)) {
            for (int tracks = 1; tracks <= length; tracks++) {
                for (int die = 1; die <= 6; die++) {
                    List<Integer> schedule = RULES.rollMonths(tracks, length, dice(die));
                    assertEquals(length, schedule.size());
                    assertEquals(tracks, schedule.stream().mapToInt(Integer::intValue).sum());
                    assertTrue(schedule.stream().allMatch(month -> month <= 2));
                }
            }
        }
    }

    @Test
    void aContractWithoutTracksNeedsNoDie() {
        assertEquals(List.of(0, 0, 0, 0, 0, 0), RULES.rollMonths(0, 6, dice()));
    }

    @Test
    void moreTracksThanInTheTableAreRolledInParts() {
        assertEquals(List.of(1, 1, 2), RULES.rollMonths(4, 3, dice(2, 4)));
    }

    @Test
    void impossibleContractsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> RULES.rollMonths(1, 0, dice(1)));
        assertThrows(IllegalArgumentException.class, () -> RULES.rollMonths(-1, 3, dice(1)));
    }

    @Test
    void theOperatorCanChangeTheTables() {
        TrackRules rules = ChaosRulesTest.rules(Map.of("MinBattlesPerContract", "1", "ContractShortMonths", "6",
              "ContractTracksRaid", "0, 7, 7, 7, 7, 7, 7, 7, 7, 7, 7",
              "ContractMonthsShort1", "1-0-0, 1-0-0, 1-0-0, 1-0-0, 1-0-0, 1-0-0")).getTrackRules();

        assertEquals(1, rules.getTrackCount(ContractType.GARRISON, 2));
        assertEquals(5, rules.getTrackCount(ContractType.GARRISON, 12));
        assertEquals(1, rules.getTrackCount(ContractType.RAID, 2));
        assertEquals(7, rules.getTrackCount(ContractType.RAID, 3));
        assertEquals(List.of(1, 0, 0, 0, 0, 0), rules.rollMonths(1, 6, dice(1)));
    }
}
