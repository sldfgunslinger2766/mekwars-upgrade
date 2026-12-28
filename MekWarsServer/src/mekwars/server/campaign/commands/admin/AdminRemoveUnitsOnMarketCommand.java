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
 * Original Author - Helge Richter (McWizard)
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

/*
 * Created on 17.04.2004
 *
 */
package mekwars.server.campaign.commands.admin;

import mekwars.server.campaign.CampaignMain;

/**
 * @author Helge Richter
 */
public class AdminRemoveUnitsOnMarketCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "[player][all][number]";

    @Override
    public String getSyntax() {return syntax;}

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        //access level check
        int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
        if (userLevel < getExecutionLevel()) {
            CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                   userLevel +
                                                   ". Required: " +
                                                   accessLevel +
                                                   ".", Username, true);
            return;
        }

        //vars
        String toRemove = "";

        try {
            toRemove = command.nextToken();
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser(
                  "Improper command. Try: /c adminremoveunitsonmarker#[player][all][number]",
                  Username,
                  true);
            return;
        }

        if (toRemove.equalsIgnoreCase("all")) {
            CampaignMain.campaignMain.getMarket().removeAllListings();
            CampaignMain.campaignMain.toUser("You removed all units from the market.", Username, true);
            CampaignMain.campaignMain.doSendModMail("NOTE", Username + " removed all units from the BM.");
            CampaignMain.campaignMain.getServer().sendChat(Username + " removed all units from the BM.");
            return;
        }


        //check to see if a specific auction is given.
        int auctionNumber = -1;
        try {
            auctionNumber = Integer.parseInt(toRemove);
        } catch (Exception ex) {
            //do nothing
        }

        if (auctionNumber > -1) {
            CampaignMain.campaignMain.getMarket().removeListing(auctionNumber);
            CampaignMain.campaignMain.toUser("You removed auction #" + auctionNumber + " from the market.",
                  Username,
                  true);
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username + " removed auction #" + auctionNumber + " from the market.");
        } else {

            mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(toRemove);
            if (p == null) {
                CampaignMain.campaignMain.toUser("Couldn't find a player named " + toRemove + ".",
                      Username,
                      true);
                return;
            }

            if (!CampaignMain.campaignMain.getMarket().hasActiveListings(p)) {
                CampaignMain.campaignMain.toUser(p.getName() + " doesn't have any running auctions.",
                      Username,
                      true);
                return;
            }

            CampaignMain.campaignMain.getMarket().removePlayerListings(p);

            CampaignMain.campaignMain.toUser("You cancelled all of " + p.getName() + "'s auctions.",
                  Username,
                  true);
            CampaignMain.campaignMain.toUser(Username + " cancelled all of your running auctions.",
                  p.getName(),
                  true);
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username + " cancelled all of " + toRemove + "'s auctions.");
        }
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
