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

/*
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

package mekwars.server.campaign.commands;

import mekwars.common.Unit;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.market.MarketListing;

/**
 * Places a bid in an auction of the black market.
 */
public class BidCommand implements Command {

    int accessLevel = 0;
    String syntax = "";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        //access check
        if (accessLevel != 0) {
            int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
            if (userLevel < getExecutionLevel()) {
                CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                       userLevel +
                                                       ". Required: " +
                                                       accessLevel +
                                                       ".", Username, true);
                return;
            }
        }

        //load the SPlayer
        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
        if (p == null) {
            CampaignMain.campaignMain.toUser("AM:Null SPlayer while bidding. Report immediately!",
                  Username,
                  true);
            return;
        }

        //get the auction ID and the amount to bid
        int auctionID = -1;
        int bidAmount = -1;
        try {
            auctionID = Integer.parseInt(command.nextToken());
            bidAmount = Integer.parseInt(command.nextToken());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper format. Try: /c bid#AuctionID#Amount", Username, true);
            return;
        }

        //players whose factions don't have market buying access cannot bid
        if (!p.getMyHouse().mayBuyFromBM()) {
            CampaignMain.campaignMain.toUser(
                  "AM:You are not allowed to buy units from the market. Your faction forbids it!",
                  Username,
                  true);
            return;
        }

        // check xp
        int minBMEXP = CampaignMain.campaignMain.getIntegerConfig("MinEXPforBMBuying");
        if (p.getExperience() < minBMEXP) {
            CampaignMain.campaignMain.toUser(
                  "AM:You are not allowed to buy units from the Market. Required Experience: " + minBMEXP + ".",
                  Username,
                  true);
            return;
        }

        //check the auction ID
        MarketListing auction = CampaignMain.campaignMain.getMarket().getListingByID(auctionID);
        if (auction == null) {
            CampaignMain.campaignMain.toUser("AM:There is no auction with ID#" + auctionID + ".", Username, true);
            return;
        }

        //make sure the bid meets the minimum requirement
        int minBid = auction.getMinBid();
        if (bidAmount < minBid) {
            if (!CampaignMain.campaignMain.getBooleanConfig("HiddenBMUnits")) {
                CampaignMain.campaignMain.toUser("AM:Minimum bid for the " +
                                                       auction.getListedModelName()
                                                       +
                                                       " is " +
                                                       CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                             false,
                                                             minBid) +
                                                       ". Nice try.", Username, true);
            } else {
                CampaignMain.campaignMain.toUser("AM:Minimum bid for the " +
                                                       auction.getListedHiddenModelName()
                                                       +
                                                       " is " +
                                                       CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                             false,
                                                             minBid) +
                                                       ". Nice try.", Username, true);
            }
            return;
        }

        //check the player's flu
        int bidFluCost = CampaignMain.campaignMain.getIntegerConfig("BMBidFlu");
        if (p.getInfluence() < bidFluCost) {
            CampaignMain.campaignMain.toUser("AM:You need " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(false,
                                                         true,
                                                         bidFluCost) +
                                                   " to place a bid.", Username, true);
            return;
        }

        // Check that the house is allowed to bid on this type of unit
        int uType = auction.getUnitType();
        int uWeight = auction.getUnitWeight();
        boolean canBuy = CampaignMain.campaignMain.getHouseForPlayer(p.getName()).canBuyFromBM(uType, uWeight);
        //		boolean canBuy = p.getMyHouse().canBuyFromBM(uType, uWeight);
        if (!canBuy) {
            CampaignMain.campaignMain.toUser("AM:Your faction is not allowed to purchase " +
                                                   Unit.getWeightClassDesc(uWeight) + " " +
                                                   Unit.getTypeClassDesc(uType) + " from the Black Market.",
                  Username,
                  true);
            return;
        }

        /*
         * All checks cleared. Decrease the player's influence and add his bid.
         */
        auction.placeBid(Username, bidAmount);
        p.addInfluence(-bidFluCost);

        CampaignMain.campaignMain.toUser("AM:You bid " +
                                               CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                     false,
                                                     bidAmount) +
                                               " for the "
                                               +
                                               (CampaignMain.campaignMain.getBooleanConfig("HiddenBMUnits") ?
                                                      auction.getListedHiddenModelName() :
                                                      auction.getListedModelName())
                                               +
                                               " (-" +
                                               CampaignMain.campaignMain.moneyOrFluMessage(false,
                                                     true,
                                                     bidFluCost)
                                               +
                                               ").", Username, true);

        //send BM|CU to bidder
        CampaignMain.campaignMain.toUser("BM|CU|" + auction.toString(auctionID, p), Username, false);

    }//end process(string)

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
