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
 * Withdraws a bid in an auction of the black market.
 */
public class RecallBidCommand implements Command {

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
            CampaignMain.campaignMain.toUser("AM:Null SPlayer while recalling bid. Report immediately!",
                  Username,
                  true);
            return;
        }

        //get the auction ID and the amount to bid
        int auctionID = -1;
        try {
            auctionID = Integer.parseInt(command.nextToken());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper format. Try: /c recallbid#AuctionID", Username, true);
            return;
        }

        //check the auction ID
        MarketListing auction = CampaignMain.campaignMain.getMarket().getListingByID(auctionID);
        if (auction == null) {
            CampaignMain.campaignMain.toUser("AM:There is no auction with ID#" + auctionID + ".", Username, true);
            return;
        }

        //make sure the requestor is the seller
        if (auction.getBidForPlayer(p) < 1) {
            CampaignMain.campaignMain.toUser("AM:You have no bid on this unit.", Username, true);
            return;
        }

        /*
         * All checks cleared. Remove the listing. No need to remove
         * the FOR_SALE, send PL|SUS to the player, or set save. All
         * are handled by .removeListing().
         */
        MarketListing bidList = CampaignMain.campaignMain.getMarket().getListingByID(auctionID);
        bidList.placeBid(Username, -1);//placing a negative bid actually removes from the Hash. See MarketListing.

        //let the player know the bid was recalled
        CampaignMain.campaignMain.toUser("AM:You've rescinded your bid for the " +
                                               (CampaignMain.campaignMain.getBooleanConfig("HiddenBMUnits") ?
                                                      auction.getListedHiddenModelName() :
                                                      auction.getListedModelName()) +
                                               ".", Username, true);

        //send BM|CU to bidder
        CampaignMain.campaignMain.toUser("BM|CU|" + auction.toString(auctionID, p), Username, false);

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}

}
