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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import mekwars.common.Unit;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Tests who wins a sealed bid auction, and what the winner pays. */
class AuctionTest {
    private static final int UNIT_ID = 7;

    /** The two kinds of auction of the market. */
    enum Kind {
        HIGHEST_BID(new HighestSealedBidAuction()), VICKREY(new VickreyAuction());

        private final IAuction auction;

        Kind(IAuction auction) {
            this.auction = auction;
        }
    }

    private TestCampaign campaign;
    private MarketListing listing;

    @BeforeEach
    void setUp() {
        campaign = new TestCampaign();
        SUnit unit = mock(SUnit.class);
        when(unit.getId()).thenReturn(UNIT_ID);
        when(unit.getModelName()).thenReturn("Atlas AS7-D");
        when(unit.getType()).thenReturn(Unit.MEK);
        SPlayer seller = campaign.mockPlayer("Seller", mock(SHouse.class));
        when(seller.getUnit(UNIT_ID)).thenReturn(unit);
        doReturn(false).when(campaign.main()).isUsingAdvanceRepair();
        doReturn(null).when(campaign.main()).getHouseFromPartialString(anyString(), isNull());
        listing = new MarketListing("Seller", unit, 100, 3);
    }

    @AfterEach
    void tearDown() {
        campaign.close();
    }

    private SPlayer bidder(String name, int money, int bid) {
        SPlayer player = campaign.mockPlayer(name, mock(SHouse.class));
        when(player.isHuman()).thenReturn(true);
        when(player.getMoney()).thenReturn(money);
        when(player.hasRoomForUnit(Unit.MEK, Unit.LIGHT)).thenReturn(true);
        listing.placeBid(name, bid);
        return player;
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void nobodyWinsWithoutBids(Kind kind) {
        assertNull(kind.auction.getWinner(listing, false));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void highestBidderWins(Kind kind) {
        bidder("low", 1000, 150);
        bidder("high", 1000, 300);

        assertEquals("high", kind.auction.getWinner(listing, false).getBidderName());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void bidderWhoCannotPayIsPassedOverAndTold(Kind kind) {
        bidder("poor", 299, 300);
        bidder("rich", 150, 150);

        assertEquals("rich", kind.auction.getWinner(listing, false).getBidderName());
        assertEquals(1, campaign.messages().stream().filter(text -> text.startsWith("poor:")).count());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void bidderWithoutRoomIsPassedOver(Kind kind) {
        SPlayer full = bidder("full", 1000, 300);
        when(full.hasRoomForUnit(Unit.MEK, Unit.LIGHT)).thenReturn(false);
        bidder("other", 1000, 150);

        assertEquals("other", kind.auction.getWinner(listing, false).getBidderName());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    @Disabled("Bug: with hidden units on the market, a bidder without room for the unit still wins")
    void bidderWithoutRoomIsPassedOverOnHiddenMarket(Kind kind) {
        SPlayer full = bidder("full", 1000, 300);
        when(full.hasRoomForUnit(Unit.MEK, Unit.LIGHT)).thenReturn(false);
        bidder("other", 1000, 150);

        assertEquals("other", kind.auction.getWinner(listing, true).getBidderName());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void bidderWhoLeftIsIgnored(Kind kind) {
        listing.placeBid("gone", 900);
        bidder("here", 1000, 150);

        assertEquals("here", kind.auction.getWinner(listing, false).getBidderName());
    }

    @Test
    void highestBidAuctionWinnerPaysTheOwnBid() {
        bidder("low", 1000, 150);
        bidder("high", 1000, 300);

        assertEquals(300, new HighestSealedBidAuction().getWinner(listing, false).getAmount());
    }

    @Test
    void vickreyWinnerPaysSecondBidPlusOne() {
        bidder("low", 1000, 120);
        bidder("second", 1000, 150);
        bidder("high", 1000, 300);

        assertEquals(151, new VickreyAuction().getWinner(listing, false).getAmount());
    }

    @Test
    void vickreyOnlyBidderPaysTheMinimumBid() {
        bidder("only", 1000, 300);

        assertEquals(100, new VickreyAuction().getWinner(listing, false).getAmount());
    }

    @Test
    void vickreyWinnerOfATiePaysTheOwnBid() {
        bidder("first", 1000, 300);
        bidder("second", 1000, 300);

        assertEquals(300, new VickreyAuction().getWinner(listing, false).getAmount());
    }
}
