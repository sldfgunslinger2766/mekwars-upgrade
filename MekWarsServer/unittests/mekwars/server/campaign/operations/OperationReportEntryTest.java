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

package mekwars.server.campaign.operations;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the totals of the report of a battle. */
class OperationReportEntryTest {
    private final OperationReportEntry report = new OperationReportEntry();

    @Test
    void battleValuesAreAddedForEachSideAndTime() {
        report.addStartingBV(true, 1000);
        report.addStartingBV(true, 500);
        report.addStartingBV(false, 700);
        report.addEndingBV(true, 300);
        report.addEndingBV(false, 200);
        report.addEndingBV(false, 50);

        assertEquals(1500, report.getAttackerStartBV());
        assertEquals(700, report.getDefenderStartBV());
        assertEquals(300, report.getAttackerEndBV());
        assertEquals(250, report.getDefenderEndBV());
    }

    @ParameterizedTest
    @CsvSource({"0, 0m0s", "59999, 0m59s", "61000, 1m1s", "3600000, 1h0m0s", "90061000, 25h1m1s"})
    void lengthOfTheGameIsReadable(long milliseconds, String expected) {
        report.setStartTime(5000);
        report.setEndTime(5000 + milliseconds);

        assertEquals(expected, report.getHumanReadableGameLength());
    }
}
