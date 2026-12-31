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

package mekwars.server.campaign.commands.admin;

import mekwars.server.campaign.CampaignMain;

/**
 * Moves influence on a planet from one faction to another.
 */
public class AdminExchangePlanetOwnershipCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "planet#winner#loser#amount";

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
        mekwars.server.campaign.SPlanet planet = null;
        mekwars.server.campaign.SHouse winningHouse = null;
        mekwars.server.campaign.SHouse losingHouse = null;
        int amount = 0;

        try {
            planet = CampaignMain.campaignMain.getPlanetFromPartialString(command.nextToken(), Username);
            winningHouse = CampaignMain.campaignMain.getHouseFromPartialString(command.nextToken(), Username);
            losingHouse = CampaignMain.campaignMain.getHouseFromPartialString(command.nextToken(), Username);
            amount = Integer.parseInt(command.nextToken());

        } catch (Exception e) {
            CampaignMain.campaignMain.toUser(
                  "Improper command. Try: /c adminexchangeplanetownership#planet#winner#loser#amount",
                  Username,
                  true);
            return;
        }

        if (planet == null) {
            CampaignMain.campaignMain.toUser("Could not find a matching planet.", Username, true);
            return;
        }

        if (winningHouse == null) {
            CampaignMain.campaignMain.toUser("Could not find a matching faction for the winner.", Username, true);
            return;
        }

        if (losingHouse == null) {
            CampaignMain.campaignMain.toUser("Could not find a matching faction for the loser.", Username, true);
            return;
        }

        if (amount <= 0) {
            CampaignMain.campaignMain.toUser("Get real try a number above 0!", Username, true);
            return;
        }

        //breaks passed
        int newAmount = planet.doGainInfluence(winningHouse, losingHouse, amount, true);

        //server.MWLogger.modLog(Username + " took " + newAmount + "% of "+ planet.getName() + " from " + losingHouse.getName() + " and gave it to " + winningHouse.getName() + ".");
        CampaignMain.campaignMain.toUser("You took " +
                                               newAmount +
                                               "% of " +
                                               planet.getName() +
                                               " from " +
                                               losingHouse.getName() +
                                               " and gave it to " +
                                               winningHouse.getName() +
                                               ".", Username, true);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username +
                    " took " +
                    newAmount +
                    "% of " +
                    planet.getName() +
                    " from " +
                    losingHouse.getName() +
                    " and gave it to " +
                    winningHouse.getName() +
                    ".");
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
