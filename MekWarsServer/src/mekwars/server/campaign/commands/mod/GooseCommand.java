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

package mekwars.server.campaign.commands.mod;


import mekwars.server.campaign.CampaignMain;

/**
 * A joke: a moderator gooses a player. It has no effect on the campaign.
 */
public class GooseCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "Player Name";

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

        try {
            String player = command.nextToken();
            mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(player);

            if (p == null) {
                CampaignMain.campaignMain.toUser("AM:Sorry you cannot find " + player + " to goose!", Username);
                return;
            }

            if (p.getName().equalsIgnoreCase("torren") ||
                      p.getName().equalsIgnoreCase("spork") ||
                      userLevel < CampaignMain.campaignMain.getServer().getUserLevel(p.getName())) {
                CampaignMain.campaignMain.toUser(p.getName() +
                                                       " grabs your hand and breaks it just before your able to goose 'em!",
                      Username);
                CampaignMain.campaignMain.toUser(Username + " tried to goose you but you deftly avoided it!",
                      p.getName());
                CampaignMain.campaignMain.doSendModMail("NOTE",
                      Username + " tried to goose " + p.getName() + " and nearly lost their hand for it.");
                return;
            }


            CampaignMain.campaignMain.toUser("AM:You goose " + p.getName() + ".", Username, true);
            CampaignMain.campaignMain.toUser("AM:" + Username + " goosed you!", p.getName());
            CampaignMain.campaignMain.doSendModMail("NOTE", Username + " goosed " + p.getName() + ".");
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("AM:You really need to specify whom you would like to goose",
                  Username);
            return;
        }
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
