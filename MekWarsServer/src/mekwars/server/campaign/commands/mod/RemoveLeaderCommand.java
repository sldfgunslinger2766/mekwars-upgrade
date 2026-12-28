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
 * MekWars - Copyright (C) 2007
 *
 * Original author - jtighe (torren@users.sourceforge.net)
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
 * Remove a part from a player.
 */
public class RemoveLeaderCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "Player Name";

    @Override
    public String getSyntax() {return syntax;}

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
        mekwars.server.campaign.SPlayer player;

        try {
            String target = command.nextToken();
            player = CampaignMain.campaignMain.getPlayer(target);
            player.getMyHouse().removeLeader(player.getName());
            int level = CampaignMain.campaignMain.getIntegerConfig("factionLeaderLevel");
            //if they where just a normal leader then send them back to level 2
            //if they where giving higher then normal access because of mods or admin
            //status or even a admin lacky then let them keep their level.
            if (player.getPassword().getAccess() <= level) {
                level = 2;
                CampaignMain.campaignMain.updatePlayersAccessLevel(target, level);
            }
            CampaignMain.campaignMain.toUser("AM:You have been demoted as a faction leader by " + Username + ".",
                  target);
            CampaignMain.campaignMain.doSendHouseMail(player.getMyHouse(),
                  "Note",
                  player.getName() + " has been demoted from the faction leadership.");
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username + " has removed " + player.getName() + " as a faction leader.");
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("Invalid syntax: /addleader UserName", Username);
        }

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
