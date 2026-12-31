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

package mekwars.server.campaign.commands;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.InetAddress;
import java.util.LinkedList;
import java.util.Map;
import java.util.TreeMap;

import mekwars.common.Unit;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.market.Market;
import mekwars.server.campaign.market.MarketListing;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the commands with which units and pilots change their owner. */
class TradeCommandsTest extends CommandTestBase {
    private SUnit unit;

    @BeforeEach
    void setPrices() {
        unit = giveUnit(hanse);
        campaign.set("MinEXPforBMSelling", 0).set("BMNoClan", false).set("MeksMayBeSoldOnBM", true)
              .set("BMSellFlu", 10).set("BMFluSizeCost", 5).set("MinBMSalesTicks", 2).set("MaxBMSalesTicks", 5)
              .set("MinBMSalesPrice", 20).set("MaxBMSalesPrice", 500).set("AllowSellingOfDamagedUnits", true)
              .set("MinEXPforBMBuying", 0).set("BMBidFlu", 3).set("UseDirectSell", true).set("UseTechnicians", false)
              .set("IPCheck", false).set("SellDirectHeavyMekPrice", 40).set("TransferPayment", 1)
              .set("SenderPaysOnTransfer", true).set("ReceiverPaysOnTransfer", true).set("TransferScrapLevel", 50)
              .set("DonationsAllowed", 1).set("AllowDonatingOfDamagedUnits", true)
              .set("DonationCostMultiplier", 0.5).set("AllowPersonalPilotQueues", true).set("ScrapsAllowed", 1)
              .set("ScrapCostMultiplier", 0.5).set("TechsForHeavyMek", 3);
        when(davion.maySellOnBM()).thenReturn(true);
        when(davion.mayBuyFromBM()).thenReturn(true);
        when(davion.canBuyFromBM(anyInt(), anyInt())).thenReturn(true);
        when(davion.getPriceForUnit(Unit.HEAVY, Unit.MEK)).thenReturn(300);
        when(davion.getInfluenceForUnit(Unit.HEAVY, Unit.MEK)).thenReturn(60);
        when(davion.getPPCost(Unit.HEAVY, Unit.MEK)).thenReturn(80);
        // remembers what a player offers
        for (SPlayer player : new SPlayer[] { hanse, melissa, theodore }) {
            doCallRealMethod().when(player).offerDirectSale(anyString(), anyInt(), anyInt());
            doCallRealMethod().when(player).takeDirectSaleOffer(anyString(), anyInt(), anyInt());
        }
        when(campaign.operations().getScrapThreads()).thenReturn(new TreeMap<>());
    }

    @Test
    void unitIsOfferedOnTheMarket() {
        Market market = replaceMarket(Market.class);

        send(new SellCommand(), "5#3#100", hanse);

        verify(market).addListing("Hanse", unit, 100, 3);
        verify(hanse).addInfluence(-20);
    }

    @Test
    void offerHasLimits() {
        Market market = replaceMarket(Market.class);
        for (String offer : new String[] { "", "x#3#100", "6#3#100", "5#1#100", "5#6#100", "5#3#19", "5#3#501" }) {
            campaign.messages().clear();
            send(new SellCommand(), offer, hanse);
            assertFalse(campaign.messages().isEmpty(), offer);
        }
        when(hanse.getInfluence()).thenReturn(19);
        send(new SellCommand(), "5#3#100", hanse);
        when(hanse.getInfluence()).thenReturn(1000);
        when(hanse.getAmountOfTimesUnitExistsInArmies(UNIT)).thenReturn(1);
        send(new SellCommand(), "5#3#100", hanse);
        when(hanse.getAmountOfTimesUnitExistsInArmies(UNIT)).thenReturn(0);
        when(unit.getStatus()).thenReturn(Unit.STATUS_FOR_SALE);
        send(new SellCommand(), "5#3#100", hanse);

        verify(market, never()).addListing(anyString(), any(), anyInt(), anyInt());
        verify(hanse, never()).addInfluence(anyInt());
    }

    @Test
    void onlyTheSellerEndsAnOfferWithoutBids() {
        Market market = replaceMarket(Market.class);
        MarketListing listing = listing(market);
        send(new RecallCommand(), "7", melissa);
        verify(market, never()).removeListing(anyInt());

        send(new RecallCommand(), "7", hanse);
        verify(market).removeListing(7);
        assertMessage("no longer for sale");
        assertFalse(listing.getSellerName().isEmpty());
    }

    @Test
    void bidNeedsTheLowestPriceAndInfluence() {
        campaign.set("HiddenBMUnits", false);
        MarketListing listing = listing(replaceMarket(Market.class));
        send(new BidCommand(), "7#99", melissa);
        send(new BidCommand(), "8#100", melissa);
        when(melissa.getInfluence()).thenReturn(2);
        send(new BidCommand(), "7#100", melissa);
        verify(listing, never()).placeBid(anyString(), anyInt());

        when(melissa.getInfluence()).thenReturn(3);
        send(new BidCommand(), "7#100", melissa);
        verify(listing).placeBid("Melissa", 100);
        verify(melissa).addInfluence(-3);
    }

    @Test
    void bidCanBeWithdrawn() {
        MarketListing listing = listing(replaceMarket(Market.class));
        send(new RecallBidCommand(), "7", melissa);
        verify(listing, never()).placeBid(anyString(), anyInt());

        when(listing.getBidForPlayer(melissa)).thenReturn(100);
        send(new RecallBidCommand(), "7", melissa);
        verify(listing).placeBid("Melissa", -1);
    }

    @Test
    void directSaleNeedsBothPlayers() {
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100", hanse);
        verify(melissa, never()).addUnit(any(), anyBoolean());

        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100#CONFIRM", melissa);
        verify(melissa).addMoney(-140);
        verify(hanse).addMoney(100);
        verify(hanse).removeUnit(UNIT, true);
        verify(melissa).addUnit(unit, true);
    }

    @Test
    void directSaleWithoutAnOfferIsRefused() {
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100#CONFIRM", melissa);
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100", melissa);

        verify(melissa, never()).addUnit(any(), anyBoolean());
        assertMessage("moderators: Melissa tried to illegally buy");
    }

    @Test
    void offerIsUsedOnlyOnce() {
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100", hanse);
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100#CONFIRM", theodore);
        verify(melissa, never()).addUnit(any(), anyBoolean());

        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100#CONFIRM", melissa);
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100#CONFIRM", melissa);
        verify(melissa).addUnit(unit, true);
    }

    @Test
    void impossiblePricesAreRefused() {
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#-1", hanse);
        assertMessage("must not be negative");
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#" + Integer.MAX_VALUE, hanse);
        assertMessage("price is too high");

        verify(hanse, never()).offerDirectSale(anyString(), anyInt(), anyInt());
    }

    @Test
    void directSaleNeedsMoney() {
        when(melissa.getMoney()).thenReturn(139);
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100", hanse);
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100#CONFIRM", melissa);

        verify(melissa, never()).addUnit(any(), anyBoolean());
        verify(hanse, never()).addMoney(anyInt());
    }

    @Test
    void unitIsTransferredWithinTheFaction() {
        when(hanse.getCurrentTechPayment()).thenReturn(7);
        when(melissa.getCurrentTechPayment()).thenReturn(8);

        send(new TransferUnitCommand(), "Theodore#5", hanse);
        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());

        send(new TransferUnitCommand(), "Melissa#5", hanse);
        verify(hanse).addMoney(-7);
        verify(melissa).addMoney(-8);
        verify(hanse).removeUnit(UNIT, true);
        verify(melissa).addUnit(unit, true);
    }

    @Test
    void neglectedUnitCanBreakOnTheWay() {
        when(unit.getMaintenanceLevel()).thenReturn(50);
        doReturn(50).when(campaign.main()).getRandomNumber(100);
        send(new TransferUnitCommand(), "Melissa#5", hanse);
        assertMessage("not well maintained");
        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());

        send(new TransferUnitCommand(), "Melissa#5#CONFIRM", hanse);
        verify(hanse).removeUnit(UNIT, true);
        verify(hanse).addMoney(-150);
        verify(hanse).addInfluence(-1000);
        verify(melissa, never()).addUnit(any(), anyBoolean());
    }

    @Test
    void sameComputerIsNoTradingPartner() {
        campaign.set("IPCheck", true);
        when(campaign.server().getIP(anyString())).thenReturn(InetAddress.getLoopbackAddress());

        send(new TransferUnitCommand(), "Melissa#5", hanse);
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100", hanse);

        assertMessage("has the same IP");
        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());
        verify(hanse, never()).offerDirectSale(anyString(), anyInt(), anyInt());
    }

    @Test
    void pilotStaysIfTheTransferFails() {
        campaign.set("MaxAllowedPilotsInQueueToBuyFromHouse", 1);
        SPilot pilot = new SPilot("Cara", 4, 5);
        when(hanse.getPersonalPilotQueue().getPilot(Unit.MEK, Unit.HEAVY, 0)).thenReturn(pilot);
        for (SPlayer player : new SPlayer[] { melissa, theodore }) {
            when(player.getPersonalPilotQueue().getPilotQueue(Unit.MEK, Unit.HEAVY)).thenReturn(new LinkedList<>());
        }
        String cara = "#" + Unit.MEK + "#" + Unit.HEAVY + "#0";

        send(new TransferPilotCommand(), "Theodore" + cara, hanse);
        verify(hanse.getPersonalPilotQueue()).addPilot(pilot, Unit.HEAVY);
        send(new TransferPilotCommand(), "Melissa" + cara, hanse);
        verify(hanse).setSave();
        verify(melissa).setSave();
        verify(melissa.getPersonalPilotQueue()).addPilot(pilot, Unit.HEAVY);
    }

    @Test
    void donationCostsMoneyAndThePilotStays() {
        send(new DonateCommand(), "5", hanse);

        verify(hanse).addMoney(-150);
        verify(hanse).addInfluence(-30);
        verify(hanse).addDonationThisTick();
        verify(hanse).removeUnit(UNIT, true);
        verify(davion).addUnit(unit, true);
        verify(hanse.getPersonalPilotQueue()).addPilot(any(), eq(Unit.HEAVY));
    }

    @Test
    void donationsAreLimited() {
        when(hanse.getDonationsThisTick()).thenReturn(1);
        send(new DonateCommand(), "5", hanse);
        when(hanse.getDonationsThisTick()).thenReturn(0);
        when(hanse.getMoney()).thenReturn(149);
        send(new DonateCommand(), "5", hanse);

        verify(davion, never()).addUnit(any(), anyBoolean());
        verify(hanse, never()).addMoney(anyInt());
    }

    @Test
    void scrappingNeedsAConfirmation() {
        send(new ScrapCommand(), "5", hanse);
        assertMessage("Click here to scrap");
        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());

        send(new ScrapCommand(), "5#CONFIRM", hanse);
        verify(hanse).addMoney(-150);
        verify(hanse).addInfluence(-30);
        verify(hanse).addScrapThisTick();
        verify(hanse).removeUnit(UNIT, true);
        verify(davion).addPP(Unit.HEAVY, Unit.MEK, 20, true);
    }

    @Test
    void wreckOfABattleIsPaid() {
        when(unit.getScrappableFor()).thenReturn(70);
        when(hanse.getScrapsThisTick()).thenReturn(1);

        send(new ScrapCommand(), "5", hanse);

        verify(hanse).addMoney(70);
        verify(hanse).removeUnit(UNIT, true);
    }

    // The next tests show errors in the program. They expect the right behavior and are to be enabled with the fix.

    @Test
    void onlyTheOwnerOffersAUnit() {
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#0", theodore);
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#0#CONFIRM", melissa);

        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());
    }

    @Test
    void buyerCannotOfferInSmallLetters() {
        send(new DirectSellUnitCommand(), "melissa#Hanse#5#0", melissa);
        send(new DirectSellUnitCommand(), "melissa#Hanse#5#0#CONFIRM", melissa);

        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());
    }

    @Test
    void buyerCannotChangeThePrice() {
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100", hanse);
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#-900#CONFIRM", melissa);

        verify(hanse, never()).addMoney(-900);
        verify(melissa, never()).addMoney(860);
    }

    @Test
    void buyerNeedsRoomAlsoWithTheCheckOfAddresses() throws Exception {
        campaign.set("IPCheck", true);
        when(campaign.server().getIP("Hanse")).thenReturn(InetAddress.getByName("10.0.0.1"));
        when(campaign.server().getIP("Melissa")).thenReturn(InetAddress.getByName("10.0.0.2"));
        when(melissa.hasRoomForUnit(anyInt(), anyInt())).thenReturn(false);

        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100", hanse);
        assertMessage("has no room");

        when(melissa.hasRoomForUnit(anyInt(), anyInt())).thenReturn(true);
        when(unit.getStatus()).thenReturn(Unit.STATUS_UNMAINTAINED);
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100", hanse);
        assertMessage("may not sell unmaintained");

        when(unit.getStatus()).thenReturn(Unit.STATUS_OK);
        when(campaign.server().getIP("Melissa")).thenReturn(InetAddress.getByName("10.0.0.1"));
        send(new DirectSellUnitCommand(), "Melissa#Hanse#5#100", hanse);
        assertMessage("has the same IP");
        verify(hanse, never()).offerDirectSale(anyString(), anyInt(), anyInt());
    }

    @Test
    void unitForSaleIsNotTransferred() {
        when(unit.getStatus()).thenReturn(Unit.STATUS_FOR_SALE);

        send(new TransferUnitCommand(), "Melissa#5", hanse);
        send(new TransferUnitCommand(), "Melissa#5#CONFIRM", hanse);

        assertMessage("may not be transferred");
        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());
    }

    @Test
    void wreckIsPaidToAPoorPlayer() {
        when(unit.getScrappableFor()).thenReturn(70);
        when(hanse.getMoney()).thenReturn(0);

        send(new ScrapCommand(), "5", hanse);

        verify(hanse).addMoney(70);
        verify(hanse).removeUnit(UNIT, true);
    }

    @Test
    void donatedWreckIsPaidToAPoorPlayer() {
        when(unit.getScrappableFor()).thenReturn(70);
        when(hanse.getMoney()).thenReturn(0);

        send(new DonateCommand(), "5", hanse);

        verify(hanse).addMoney(35);
        verify(davion).addUnit(unit, true);
    }

    @Test
    void unitWithoutItsFileCanOnlyBeKept() {
        when(unit.isOMGUnit()).thenReturn(true);
        when(unit.getModelName()).thenReturn("OMG-UR-FD");
        campaign.set("Sol_FreeBuild", true).set("NewbieHouseName", "Davion");
        Market market = replaceMarket(Market.class);
        Map<Command, String> commands = Map.of(new SellCommand(), "5#3#100",
              new DirectSellUnitCommand(), "Melissa#Hanse#5#100",
              new TransferUnitCommand(), "Melissa#5#CONFIRM",
              new DonateCommand(), "5",
              new ScrapCommand(), "5#CONFIRM",
              new SolDeleteUnitCommand(), "5");

        commands.forEach((command, arguments) -> {
            campaign.messages().clear();
            send(command, arguments, hanse);
            assertMessage("unit #5 (Orion.mtf)");
        });

        verify(market, never()).addListing(anyString(), any(), anyInt(), anyInt());
        verify(hanse, never()).offerDirectSale(anyString(), anyInt(), anyInt());
        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());
        verify(hanse, never()).addMoney(anyInt());
    }

    private MarketListing listing(Market market) {
        MarketListing listing = mock(MarketListing.class);
        when(listing.getSellerName()).thenReturn("Hanse");
        when(listing.getAllBids()).thenReturn(new TreeMap<>());
        when(listing.getMinBid()).thenReturn(100);
        when(market.getListingByID(7)).thenReturn(listing);
        return listing;
    }
}
