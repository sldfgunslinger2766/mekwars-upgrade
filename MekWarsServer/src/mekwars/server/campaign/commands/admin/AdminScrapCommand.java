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

import mekwars.common.campaign.pilot.Pilot;
import mekwars.server.campaign.CampaignMain;

/**
 * @author Helge Richter
 */
public class AdminScrapCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Target Player#Unit ID";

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

        //SPlayer admin =  CampaignMain.cm.getPlayer(Username);
        String targetName = (String) command.nextElement();
        mekwars.server.campaign.SPlayer target = CampaignMain.campaignMain.getPlayer(targetName);

        if (target == null) {
            CampaignMain.campaignMain.toUser("Target player could not be found. Try again.", Username, true);
            return;
        }

        //non null target, so attempt the scrap
        int unitID = Integer.parseInt((String) command.nextElement());
        mekwars.server.campaign.SUnit m = target.getUnit(unitID);

        //break out if the player doesn't have a unit with that id
        if (m == null) {
            CampaignMain.campaignMain.toUser("Target player doesn't have a unit with ID# " + unitID + ".",
                  Username,
                  true);
            return;
        }

        /*
         * Server ops seem to think that adminscrap'ed pilots are somehow ending up in faction
         * pilot queues. I see no evidence that this is happening, and suspect that standard scraps
         * are being called in place of admin scraps. Even so, adding a bump up to faction's default
         * piloting skills before removal to assuage them. @urgru 11/12/04
         */
        Pilot currPilot = m.getPilot();
        currPilot.setGunnery(target.getMyHouse().getPilotQueues().getBaseGunnery(m.getType()));
        currPilot.setPiloting(target.getMyHouse().getPilotQueues().getBasePiloting(m.getType()));

        //tell the player you're going to scrap the unit ...
        CampaignMain.campaignMain.toUser("AM:" + targetName + "'s " + m.getModelName() + " was scrapped.",
              Username,
              true);
        CampaignMain.campaignMain.toUser("AM:" +
                                               Username +
                                               " scrapped your " +
                                               m.getModelName() +
                                               " (ID#" +
                                               m.getId() +
                                               ")", targetName, true);
        //server.MWLogger.modLog(Username + " scrapped a "+ m.getModelName() + " belonging to " + targetName);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " scrapped a " + m.getModelName() + " belonging to " + targetName);

        //then do it
        target.removeUnit(unitID, true);

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}//end AdminScrapCommand
