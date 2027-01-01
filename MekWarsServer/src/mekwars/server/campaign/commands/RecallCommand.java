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

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.market.MarketListing;

/**
 * Takes a unit of the player off the black market. This is no longer possible once somebody has bid on it.
 */
public class RecallCommand implements Command {

    int accessLevel = 0;
    String syntax = "";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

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
            CampaignMain.campaignMain.toUser("AM:Null SPlayer while recalling unit. Report immediately!",
                  Username,
                  true);
            return;
        }

        //get the auction ID and the amount to bid
        int auctionID = -1;
        try {
            auctionID = Integer.parseInt(command.nextToken());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper format. Try: /c recall#AuctionID", Username, true);
            return;
        }

        //check the auction ID
        MarketListing auction = CampaignMain.campaignMain.getMarket().getListingByID(auctionID);
        if (auction == null) {
            CampaignMain.campaignMain.toUser("AM:There is no auction with ID#" + auctionID + ".", Username, true);
            return;
        }

        //make sure the requestor is the seller
        if (!auction.getSellerName().equalsIgnoreCase(Username)) {
            CampaignMain.campaignMain.toUser("AM:Only the selling player may terminate an auction.",
                  Username,
                  true);
            return;
        }

        //if the auction has received bids, it cant be killed
        if (auction.getAllBids().size() > 0) {
            CampaignMain.campaignMain.toUser("AM:There are bids on the " + auction.getListedModelName()
                                                   + ". Sale may not be stopped.", Username, true);
            return;
        }

        /*
         * All checks cleared. Remove the listing. No need to remove
         * the FOR_SALE, send PL|SUS to the player, or set save. All
         * are handled by .removeListing().
         */
        CampaignMain.campaignMain.getMarket().removeListing(auctionID);

        //let the player know the unit was recalled
        CampaignMain.campaignMain.toUser("The " +
                                               auction.getListedModelName() +
                                               " is no longer for sale on the Market.", Username, true);
        CampaignMain.campaignMain.doSendHouseMail(p.getMyHouse(),
              "NOTE",
              p.getName() + " cancelled an auction [" + auction.getListedModelName() + "].");

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}

}
