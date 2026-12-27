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

package mekwars.server.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the helpers for text, and those for lists of yes and no. */
class StringUtilTest {
    private static final long SECOND = 1000;
    private static final long MINUTE = 60 * SECOND;

    @ParameterizedTest(name = "{0} minutes: {1}")
    @CsvSource({ "0, 0m", "59, 59m", "60, 1h 0m", "1440, 1d 0h 0m", "1501, 1d 1h 1m" })
    void timeIsReadable(long minutes, String text) {
        assertEquals(text, StringUtil.readableTime(minutes * MINUTE));
    }

    @Test
    void timeWithSecondsIsReadable() {
        assertEquals("", StringUtil.readableTimeWithSeconds(0));
        assertEquals("59 sec", StringUtil.readableTimeWithSeconds(59 * SECOND));
        assertEquals("2 min", StringUtil.readableTimeWithSeconds(2 * MINUTE));
        assertEquals("2 min, 5 sec", StringUtil.readableTimeWithSeconds((2 * MINUTE) + (5 * SECOND)));
    }

    @Test
    void blankTextIsEmpty() {
        assertTrue(StringUtil.isNullOrEmpty((String) null));
        assertTrue(StringUtil.isNullOrEmpty(" "));
        assertTrue(StringUtil.isNullOrEmpty((StringBuilder) null));
        assertFalse(StringUtil.isNullOrEmpty(new StringBuilder("a")));
    }

    @Test
    void scriptsAreRemovedFromMessages() {
        try (TestCampaign campaign = new TestCampaign()) {
            campaign.set("AllowPlanetsInMOTD", true).set("AllowLinksInMOTD", false);
            StringUtil.loadSanitizer();

            String clean = StringUtil.sanitize("<b onclick=\"evil()\">Hello</b><script>evil()</script>"
                  + "<a href=\"http://www.example.com\">link</a><planet name=\"New Avalon\">home</planet>");

            assertTrue(clean.contains("<b>Hello</b>"), clean);
            assertFalse(clean.contains("evil"), clean);
            assertTrue(clean.contains("rel=\"nofollow\""), clean);
            assertTrue(clean.contains("<a href=\"JUMPTOPLANETNew Avalon\">home</a>"), clean);
        }
    }

    @Test
    void matrixRowsAreCombinedAndCompared() {
        boolean[] both = { true, true };
        boolean[] first = { true, false };
        boolean[] second = { false, true };

        assertArrayEquals(first, BoolMatrixOps.and(both, first));
        assertNull(BoolMatrixOps.and(both, new boolean[1]));
        assertTrue(BoolMatrixOps.equal(first, new boolean[] { true, false }));
        assertFalse(BoolMatrixOps.equal(first, second));
        assertFalse(BoolMatrixOps.equal(first, new boolean[1]));
        assertTrue(BoolMatrixOps.GreaterOrEqual(first, second));
        assertTrue(BoolMatrixOps.GreaterOrEqual(first, first));
        assertFalse(BoolMatrixOps.GreaterOrEqual(second, first));
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> BoolMatrixOps.GreaterOrEqual(both, new boolean[1]));
    }
}
