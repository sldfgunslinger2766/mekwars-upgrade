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
 * Original Author: jtighe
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
 * Sets the color in which the list of players shows the players of a faction.
 */
public class AdminSetHousePlayerColorCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Faction Name#htmlhexcolor";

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

        String HouseName = "";
        mekwars.server.campaign.SHouse faction = null;
        String houseColor;
        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);

        try {
            HouseName = command.nextToken();
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser(
                  "Improper command. Try: /c adminsethouseplayercolormod#faction#htmlhexcolor",
                  Username,
                  true);
            return;
        }

        faction = CampaignMain.campaignMain.getHouseFromPartialString(HouseName);
        if (faction == null) {
            CampaignMain.campaignMain.toUser("Couldn't find a faction with that name.", Username, true);
            return;
        }

        if (userLevel < mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR) {faction = player.getMyHouse();}

        try {
            houseColor = command.nextToken();
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser(
                  "Improper command. Try: /c adminsethouseplayercolormod#faction#htmlhexcolor",
                  Username,
                  true);
            return;
        }

        faction.setHousePlayerColors(houseColor);
        faction.updated();

        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " changed the faction playerlist color for " + HouseName);
        //server.MWLogger.modLog(Username + " changed the faction playerlist color for " + HouseName);

        CampaignMain.campaignMain.toUser(HouseName + " color changed.", Username, true);

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
