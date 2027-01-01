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
 * Shows a moderator the most important data of a player, such as status, money, version of the client and IP address.
 */
public class CheckCommand implements mekwars.server.campaign.commands.Command {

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

        mekwars.server.campaign.SPlayer p = null;
        try {
            p = CampaignMain.campaignMain.getPlayer(command.nextToken());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper format. Try: /c check#name", Username, true);
            return;
        }

        if (p == null) {
            CampaignMain.campaignMain.toUser("AM:Couldn't find a user with that name.", Username, true);
            return;
        }

        //String to return
        String toMod = p.getColoredName() + " is currently ";

        //player's status
        int status = p.getDutyStatus();
        if (status == mekwars.server.campaign.SPlayer.STATUS_FIGHTING) {toMod += "fighting. ";} else if (status ==
                                                                                                       mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            toMod += "active. ";
        } else {toMod += "inactive. ";}

        //player's resources and levels
        toMod += "He has " + CampaignMain.campaignMain.moneyOrFluMessage(true, true, p.getMoney()) + ", ";
        toMod += p.getExperience() + " EXP, ";
        toMod += CampaignMain.campaignMain.moneyOrFluMessage(false, true, p.getInfluence()) + " and ";
        toMod += p.getReward() + " " + CampaignMain.campaignMain.getConfig("RPShortName") + "s.<br>";
        toMod += " - client version is " + p.getPlayerClientVersion() + ".<br>";
        toMod += " - IP addess is " + CampaignMain.campaignMain.getServer().getIP(p.getName()) + ".<br>";
        toMod += " - Userlevel is " + CampaignMain.campaignMain.getServer().getUserLevel(p.getName()) + ".";
        toMod += " - Multiplayer group is " + p.getGroupAllowance() + " (0 == no group).";

        //send messages and log use
        CampaignMain.campaignMain.toUser(toMod, Username, true);
        //server.MWLogger.modLog(Username + " checked " + p.getName());
        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " checked " + p.getName());

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
