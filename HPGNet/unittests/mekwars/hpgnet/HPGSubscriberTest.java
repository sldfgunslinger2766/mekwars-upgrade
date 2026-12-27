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

package mekwars.hpgnet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the numbers, warnings and table row of a server on the tracker. */
class HPGSubscriberTest {
    @TempDir
    private Path folder;

    private HPGNet tracker;
    private HPGSubscriber subscriber;

    @BeforeEach
    void setUp() {
        tracker = TestTracker.in(folder);
        subscriber = TestTracker.subscriber(tracker, "Alpha");
    }

    private void lastSeen(int daysAgo) {
        subscriber.setLastUpdated(Date.from(Instant.now().minus(Duration.ofDays(daysAgo))));
        subscriber.calculateThreatLevel();
        subscriber.generateHTMLString();
    }

    @Test
    void theMostPlayersAndGamesAndAllFinishedGamesAreKept() {
        subscriber.update(10, 2, 3);
        subscriber.update(4, 5, 1);

        assertEquals(4, subscriber.getCurrentPlayers());
        assertEquals(10, subscriber.getMaxPlayers());
        assertEquals(5, subscriber.getMaxGames());
        assertEquals(4, subscriber.getTotalGames());
    }

    @Test
    void onlyOneWeekOfHistoryCounts() {
        subscriber.update(50, 0, 1);
        for (int report = 0; report < 1008; report++) {
            subscriber.update(1, 0, 0);
        }

        assertEquals(1, subscriber.getMaxPlayers());
        assertEquals(0, subscriber.getTotalGames());
    }

    @Test
    void silentServersAreWarnedAndThenRemoved() {
        lastSeen(15);
        assertEquals(HPGSubscriber.THREAT_LEVEL_NONE, subscriber.getThreatLevel());
        assertTrue(subscriber.getTrackerEntry().startsWith("<tr class='green'>"));
        lastSeen(17);
        assertEquals(HPGSubscriber.THREAT_LEVEL_YELLOW, subscriber.getThreatLevel());
        assertTrue(subscriber.getTrackerEntry().startsWith("<tr class='yellow'>"));
        lastSeen(24);
        assertEquals(HPGSubscriber.THREAT_LEVEL_RED, subscriber.getThreatLevel());
        lastSeen(31);
        assertEquals(HPGSubscriber.THREAT_LEVEL_PURGE, subscriber.getThreatLevel());
        assertTrue(subscriber.getTrackerEntry().startsWith("<tr class='red'>"));
    }

    @Test
    @Disabled("Bug: the days until removal leave out the whole months")
    void theRowTellsTheDaysUntilRemoval() {
        tracker.getConfig().setProperty("purgedays", "45");

        subscriber.generateHTMLString();

        assertTrue(subscriber.getTrackerEntry().contains("removed from the tracker in 45 days"),
              subscriber.getTrackerEntry());
    }

    @Test
    @Disabled("Bug: a server name or description with HTML goes into the page unescaped")
    void textOfServersIsEscaped() {
        subscriber.setDescription("<script>alert(1)</script>");

        subscriber.generateHTMLString();

        assertTrue(!subscriber.getTrackerEntry().contains("<script>"));
    }
}
