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

import mekwars.common.Unit;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.pilot.SPilot;

/**
 * Shows the base skills of a faction's new pilots, and the pilots who wait for a unit there.
 */
public class AdminHousePilotsCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "faction";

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
        mekwars.server.campaign.SHouse h = null;

        try {
            h = CampaignMain.campaignMain.getHouseFromPartialString(command.nextToken(), Username);
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("Improper command. Try: /c adminhousepilots#faction",
                  Username,
                  true);
            return;
        }

        if (h == null) {
            CampaignMain.campaignMain.toUser("Couldn't find a faction with that name.", Username, true);
            return;
        }

        //input looks good. fetch queue from house
        mekwars.server.campaign.PilotQueues currQ = h.getPilotQueues();
        StringBuilder toReturn = new StringBuilder();

        //loop through queue and put results in a StringBuilder
        for (int type = 0; type < Unit.MAX_BUILD; type++) {
            toReturn.append("Faction Base Pilot: " +
                                  currQ.getBaseGunnery(type) +
                                  "/" +
                                  currQ.getBasePiloting(type) +
                                  "<br>");
            toReturn.append("Faction Base Pilot Skills: " + currQ.getBasePilotSkill(type) + "<br>");
            toReturn.append("<b>Queue for " + Unit.getTypeClassDesc(type) + ":</b><OL>");
            java.util.LinkedList<SPilot> l = currQ.getPilotQueue(type);
            for (SPilot currP : l) {
                toReturn.append("<LI>" +
                                      currP.getName() +
                                      "(" +
                                      currP.getGunnery() +
                                      "/" +
                                      currP.getPiloting() +
                                      ") [" +
                                      currP.getSkillString(true) +
                                      "]</LI>");
            }
            toReturn.append("</OL>");
        }

        h.updated();
        //send to caller and notify mod channel
        CampaignMain.campaignMain.toUser(toReturn.toString(), Username, true);
        //server.MWLogger.modLog(Username + " checked House " + h.getName() + " Pilots");
        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " checked House " + h.getName() + " Pilots");


    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
