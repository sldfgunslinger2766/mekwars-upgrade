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
 * MekWars - Copyright (C) 2005
 *
 * Original Author - Nathan Morris (urgru@users.sourceforge.net)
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
 * Takes a unit from a player and gives it to the faction of the player.
 */
public class AdminDonateCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "";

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


        String targetName = "name#unitid";
        mekwars.server.campaign.SPlayer target = null;
        int unitID = -1;
        mekwars.server.campaign.SUnit m = null;

        try {
            targetName = (String) command.nextElement();
            target = CampaignMain.campaignMain.getPlayer(targetName);
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("Improper format. Try: /c admindonate#name#unitid", Username, true);
            return;
        }

        if (target == null) {
            CampaignMain.campaignMain.toUser("Target player could not be found. Try again.", Username, true);
            return;
        }

        //non null target, so attempt the scrap
        try {
            unitID = Integer.parseInt((String) command.nextElement());
            m = target.getUnit(unitID);
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("Improper format. Try: /c admindonate#name#unitid", Username, true);
            return;
        }

        //break out if the player doesn't have a unit with that id
        if (m == null) {
            CampaignMain.campaignMain.toUser("Target player doesn't have a unit with ID# " + unitID + ".",
                  Username,
                  true);
            return;
        }

        //tell the user about the scrap
        CampaignMain.campaignMain.toUser("You forced " +
                                               targetName +
                                               " to donate his " +
                                               m.getModelName() +
                                               " (ID#" +
                                               m.getId() +
                                               ").", Username, true);
        CampaignMain.campaignMain.toUser(Username +
                                               " forced you to donate your " +
                                               m.getModelName() +
                                               " (ID#" +
                                               m.getId() +
                                               ")", targetName, true);
        //server.MWLogger.modLog(Username + " forced + " + targetName + " to donate his " + m.getModelName() + " (ID#" + m.getId() + ").");
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " forced " + targetName + " to donate his " + m.getModelName() + " (ID#" + m.getId() + ").");

        //and then do it ...
        target.removeUnit(unitID, true);
        target.getMyHouse().addUnit(m, true);
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}//end AdminDonateCommand
