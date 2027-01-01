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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import megamek.common.units.BipedMek;
import mekwars.common.Unit;
import mekwars.common.util.UnitUtils;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Tests the market: listing units, bids, withdrawing sales and the end of a sale, and what the players are told. */
class MarketTest {
    private TestCampaign campaign;
    private MockedStatic<UnitUtils> unitUtils;
    private Market market;
    private SHouse sellerHouse;
    private SPlayer seller;
    private SUnit unit;

    @BeforeEach
    void setUp() {
        campaign = new TestCampaign();
        campaign.set("RareChance", 0);
        doReturn(null).when(campaign.main()).getHouseFromPartialString(anyString(), isNull());
        unitUtils = mockStatic(UnitUtils.class);
        unitUtils.when(() -> UnitUtils.canStartUp(any())).thenReturn(true);
        market = new Market();
        sellerHouse = mock(SHouse.class);
        seller = player("Seller", sellerHouse);
        unit = unit(41, "Atlas AS7-D");
        when(seller.getUnit(41)).thenReturn(unit);
    }

    @AfterEach
    void tearDown() {
        unitUtils.close();
        campaign.close();
    }

    private SPlayer player(String name, SHouse house) {
        SPlayer player = campaign.mockPlayer(name, house);
        when(player.isHuman()).thenReturn(true);
        when(player.getMoney()).thenReturn(10_000);
        when(player.hasRoomForUnit(Unit.MEK, Unit.LIGHT)).thenReturn(true);
        return player;
    }

    private static SUnit unit(int id, String model) {
        SUnit unit = mock(SUnit.class);
        when(unit.getId()).thenReturn(id);
        when(unit.getModelName()).thenReturn(model);
        when(unit.getUnitFilename()).thenReturn(model + ".mtf");
        when(unit.getType()).thenReturn(Unit.MEK);
        when(unit.getWeightClass()).thenReturn(Unit.LIGHT);
        return unit;
    }

    @Test
    void listingAUnitOffersItAndTellsEverybody() {
        market.addListing("Seller", unit, 500, 3);

        MarketListing listing = market.getListingForUnit(41);
        assertEquals(500, listing.getMinBid());
        assertEquals(3, listing.getSaleTicks());
        assertTrue(market.hasActiveListings(seller));
        verify(unit).setStatus(Unit.STATUS_FOR_SALE);
        assertTrue(campaign.messages().stream().anyMatch(text -> text.startsWith("*: BM|AU|0*41*Atlas AS7-D*")));
        assertTrue(campaign.messages().contains("Seller: PL|SUS|41#" + Unit.STATUS_FOR_SALE));
    }

    @Test
    void damagedUnitCannotBeSold() {
        when(unit.getEntity()).thenReturn(new BipedMek());
        unitUtils.when(() -> UnitUtils.hasArmorDamage(any())).thenReturn(true);

        market.addListing("Seller", unit, 500, 3);

        assertNull(market.getListingForUnit(41));
        assertEquals("Seller: You cannot sell damaged units on the Black Market!", campaign.messages().getFirst());
    }

    @Test
    void damagedUnitCanBeSoldIfTheServerAllowsIt() {
        unitUtils.when(() -> UnitUtils.hasCriticalDamage(any())).thenReturn(true);
        campaign.set("AllowDonatingOfDamagedUnits", true);

        market.addListing("Seller", unit, 500, 3);

        assertNotNull(market.getListingForUnit(41));
    }

    @Test
    void brokenUnitFileIsNotListed() {
        market.addListing("Seller", unit(42, "Error loading unit"), 500, 3);

        assertNull(market.getListingForUnit(42));
    }

    @Test
    void newListingTakesTheFirstFreeNumber() {
        market.addListing("Seller", unit, 500, 3);
        SUnit second = unit(42, "Locust LCT-1V");
        market.addListing("Seller", second, 500, 3);
        when(seller.getUnit(42)).thenReturn(second);
        market.removeListing(0);

        market.addListing("Seller", unit, 500, 3);

        assertEquals(41, market.getListingByID(0).getListedUnitID());
        assertEquals(42, market.getListingByID(1).getListedUnitID());
    }

    @Test
    void hiddenMarketDoesNotNameTheUnit() {
        campaign.set("HiddenBMUnits", true);

        market.addListing("Seller", unit, 500, 3);

        MarketListing listing = market.getListingByID(0);
        String sent = listing.toString(0, null);
        assertFalse(sent.contains("Atlas"), sent);
        assertFalse(market.getMarketInfoString().contains("Atlas"));
    }

    @Test
    void listingShowsEachPlayerTheOwnBidAndSale() {
        market.addListing("Seller", unit, 500, 3);
        SPlayer bidder = player("Bidder", mock(SHouse.class));
        MarketListing listing = market.getListingByID(0);
        listing.placeBid("BIDDER", 700);

        String[] forBidder = listing.toString(0, bidder).split("\\*");
        String[] forSeller = listing.toString(0, seller).split("\\*");

        assertEquals("false", forBidder[6]);
        assertEquals("700", forBidder[7]);
        assertEquals("true", forSeller[6]);
        assertEquals("0", forSeller[7]);
    }

    @Test
    void newBidReplacesTheOldOneAndNoAmountWithdrawsIt() {
        market.addListing("Seller", unit, 500, 3);
        MarketListing listing = market.getListingByID(0);
        listing.placeBid("Bidder", 700);
        listing.placeBid("bidder", 600);
        assertEquals(600, market.getPlayerBidOnAuction("BIDDER", 0));
        assertEquals(1, listing.getAllBids().size());

        listing.placeBid("Bidder", 0);

        assertEquals(0, market.getPlayerBidOnAuction("Bidder", 0));
        assertTrue(listing.getAllBids().isEmpty());
        assertEquals(0, market.getPlayerBidOnAuction("Bidder", 99));
    }

    @Test
    void bidListNamesTheAuctionsWithABid() {
        market.addListing("Seller", unit, 500, 3);
        market.getListingByID(0).placeBid("Bidder", 700);

        assertTrue(market.getPlayerBidsString("Bidder").contains("You bid 700 for Atlas AS7-D (Auction #0)"));
    }

    @Test
    void bidListLeavesOutAuctionsWithoutABid() {
        market.addListing("Seller", unit, 500, 3);

        assertEquals("Current Bids:<br> ", market.getPlayerBidsString("Bidder"));
    }

    @Test
    void withdrawnSaleReturnsTheUnit() {
        market.addListing("Seller", unit, 500, 3);
        campaign.messages().clear();

        market.removePlayerListings(seller);

        assertNull(market.getListingByID(0));
        assertFalse(market.hasActiveListings(seller));
        verify(unit).setStatus(Unit.STATUS_OK);
        verify(seller).setSave();
        assertTrue(campaign.messages().contains("Seller: PL|SUS|41#" + Unit.STATUS_OK));
        assertTrue(campaign.messages().contains("*: BM|RU|0"));
    }

    @Test
    void completeStatusHasEveryListing() {
        market.sendCompleteMarketStatus(seller);
        assertTrue(campaign.messages().isEmpty());
        market.addListing("Seller", unit, 500, 3);
        market.addListing("Seller", unit(42, "Locust LCT-1V"), 500, 3);
        campaign.messages().clear();

        market.sendCompleteMarketStatus(seller);

        String sent = campaign.messages().getFirst();
        assertTrue(sent.startsWith("Seller: BM|AD|0*41*"), sent);
        assertEquals(2, sent.split("\\$").length, sent);
    }

    @Test
    void saleGoesOnWhileTicksAreLeft() {
        market.addListing("Seller", unit, 500, 1);

        market.tick();

        assertEquals(0, market.getListingByID(0).getSaleTicks());
    }

    @Test
    void endOfSaleMovesUnitAndMoneyLessTheFee() {
        campaign.set("AuctionFee", 0.1);
        SHouse buyerHouse = mock(SHouse.class);
        SPlayer buyer = player("Buyer", buyerHouse);
        market.addListing("Seller", unit, 500, 0);
        market.getListingByID(0).placeBid("Buyer", 900);

        market.tick();

        // the only bid of a Vickrey auction pays the minimum, 500
        verify(buyer).addMoney(-500);
        verify(seller).addMoney(450);
        verify(seller).removeUnit(unit, false);
        verify(buyer).addUnit(unit, true, true);
        verify(sellerHouse).addDispossessedPilot(unit, false);
        assertNull(market.getListingByID(0));
    }

    /** A faction whose name begins like that of the player must not be taken for the seller. */
    @Test
    void nameOfASellerMayBeTheBeginningOfAFaction() {
        SHouse league = mock(SHouse.class);
        when(league.getName()).thenReturn("Seller League");
        doReturn(league).when(campaign.main()).getHouseFromPartialString("Seller", null);
        SPlayer buyer = player("Buyer", mock(SHouse.class));

        market.addListing("Seller", unit, 500, 0);
        assertTrue(campaign.messages().contains("Seller: PL|SUS|41#" + Unit.STATUS_FOR_SALE));
        market.getListingByID(0).placeBid("Buyer", 900);
        market.tick();

        verify(seller).addMoney(anyInt());
        verify(buyer).addUnit(unit, true, true);
    }

    @Test
    void factionsAreOnlyFoundByTheirWholeName() {
        SHouse league = mock(SHouse.class);
        when(league.getName()).thenReturn("Hanseatic League");
        doReturn(league).when(campaign.main()).getHouseFromPartialString(startsWith("Hanse"), isNull());

        assertNull(Market.findFaction("Hanse"));
        assertEquals(league, Market.findFaction("Hanseatic League"));
        assertEquals(league, Market.findFaction("Faction_Hanseatic League"));
    }

    @Test
    void highestBidAuctionChargesTheBid() {
        campaign.set("UseVickeryAuctionType", false).set("UseHighestSealedBidAuctionType", true);
        market = new Market();
        SPlayer buyer = player("Buyer", mock(SHouse.class));
        market.addListing("Seller", unit, 500, 0);
        market.getListingByID(0).placeBid("Buyer", 900);

        market.tick();

        verify(buyer).addMoney(-900);
    }

    @Test
    void unsoldUnitStaysWithTheSeller() {
        market.addListing("Seller", unit, 500, 0);

        market.tick();

        assertNull(market.getListingByID(0));
        verify(unit).setStatus(Unit.STATUS_OK);
        verify(seller, never()).removeUnit(any(), anyBoolean());
        assertTrue(campaign.messages().contains("Seller: No one purchased your Atlas AS7-D."));
    }

    @Test
    void unsoldUnitIsTheOnlyOneWhoseStatusChanges() {
        market.addListing("Seller", unit, 500, 0);
        campaign.messages().clear();

        market.tick();

        assertTrue(campaign.messages()
              .stream()
              .filter(text -> text.contains("PL|SUS|"))
              .allMatch(text -> text.equals("Seller: PL|SUS|41#" + Unit.STATUS_OK)), campaign.messages().toString());
    }

    @Test
    void unsoldFactionUnitIsDestroyed() {
        SHouse newbies = mock(SHouse.class);
        doReturn(newbies).when(campaign.main()).getHouseFromPartialString("SOL", null);
        when(newbies.getUnit(41)).thenReturn(unit);
        campaign.set("NewbieHouseName", "SOL");
        market.addListing("Faction_SOL", unit, 500, 3);

        market.removeAllListings();

        verify(newbies).removeUnit(unit, false);
        assertNull(market.getListingByID(0));
    }

    @Test
    void bidListDoesNotNameTheUnitsOfAHiddenMarket() {
        campaign.set("HiddenBMUnits", true);
        market.addListing("Seller", unit, 500, 3);
        market.getListingByID(0).placeBid("Bidder", 700);

        String bids = market.getPlayerBidsString("Bidder");

        assertTrue(bids.contains("You bid 700 for Light Mek (Auction #0)"), bids);
        assertFalse(bids.contains("Atlas"), bids);
    }
}
