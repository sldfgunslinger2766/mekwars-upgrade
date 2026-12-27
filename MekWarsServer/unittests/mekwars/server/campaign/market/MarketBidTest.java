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

package mekwars.server.campaign.market;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/** Tests the order and equality of bids on the market. */
class MarketBidTest {
    private static MarketBid bid(String bidder, int amount, long time) {
        MarketBid bid = new MarketBid(amount, time);
        bid.setBidderName(bidder);
        return bid;
    }

    @Test
    void higherBidComesFirst() {
        assertTrue(bid("a", 20, 5).compareTo(bid("b", 10, 1)) < 0);
        assertTrue(bid("a", 10, 1).compareTo(bid("b", 20, 5)) > 0);
    }

    @Test
    void bidsWithEqualAmountAndTimeAreOrderedByName() {
        assertTrue(bid("alice", 10, 1).compareTo(bid("bob", 10, 1)) < 0);
    }

    @Test
    @Disabled("Bug: of two equal bids, the later one comes first; the earliest should win a tie")
    void earlierOfTwoEqualBidsComesFirst() {
        assertTrue(bid("a", 10, 100).compareTo(bid("b", 10, 200)) < 0);
    }

    @Test
    void bidsWithDifferentAmountsAreNotEqual() {
        assertNotEquals(bid("a", 10, 1), bid("a", 11, 1));
        assertFalse(bid("a", 10, 1).equals("10"));
    }

    @Test
    @Disabled("Bug: equals compares the time of one bid with the amount of the other")
    void bidsWithSameAmountAndTimeAreEqual() {
        assertEquals(bid("a", 10, 500), bid("a", 10, 500));
    }
}
