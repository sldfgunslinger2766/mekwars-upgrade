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
package mekwars.server.MWChatServer.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;

import mekwars.server.util.ConnectionLimits;
import org.junit.jupiter.api.Test;

/** Tests the pauses after wrong passwords. */
class SignOnThrottleTest {
    private long now = 1_000_000;
    private final SignOnThrottle throttle =
          new SignOnThrottle(new ConnectionLimits(1, 1, 1, 1, 3, 60), () -> now);

    private void fail(String address, String userId, int times) {
        for (int i = 0; i < times; i++) {
            throttle.addFailure(address, userId);
        }
    }

    @Test
    void thePauseGetsLonger() {
        fail("a", "Hanse", 2);
        assertEquals(0, throttle.getSecondsToWait("a", "Hanse"));
        fail("a", "Hanse", 1);
        assertEquals(60, throttle.getSecondsToWait("a", "HANSE"));

        now += 60_000;
        assertEquals(0, throttle.getSecondsToWait("a", "Hanse"));
        fail("a", "Hanse", 1);
        assertEquals(120, throttle.getSecondsToWait("a", "Hanse"));
        fail("a", "Hanse", 7);
        assertEquals(960, throttle.getSecondsToWait("a", "Hanse"));
    }

    @Test
    void nobodyIsLockedOutFromElsewhere() {
        fail("a", "Hanse", 3);

        assertEquals(0, throttle.getSecondsToWait("b", "Hanse"));
        assertEquals(0, throttle.getSecondsToWait("a", "Melissa"));
    }

    @Test
    void manyNamesFromOneAddressCountTogether() {
        for (int i = 0; i < 12; i++) {
            fail("a", "Player" + i, 1);
        }

        assertEquals(60, throttle.getSecondsToWait("a", "Hanse"));
    }

    @Test
    void theRightPasswordAndTimeHelp() {
        fail("a", "Hanse", 2);
        throttle.addSuccess("a", "Hanse");
        fail("a", "Hanse", 2);
        assertEquals(0, throttle.getSecondsToWait("a", "Hanse"));

        now += 2 * 60 * 60 * 1000;
        fail("a", "Hanse", 2);
        assertEquals(0, throttle.getSecondsToWait("a", "Hanse"));
    }
}
