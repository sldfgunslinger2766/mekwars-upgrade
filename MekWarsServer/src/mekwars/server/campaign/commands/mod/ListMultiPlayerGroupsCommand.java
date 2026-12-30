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

import mekwars.common.House;
import mekwars.server.campaign.CampaignMain;


/**
 * Lists the groups of players who are known to share an IP address, as far as the players are online.
 */
public class ListMultiPlayerGroupsCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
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

        //WARNING: CODE EFFECIENCY VERY BAD. COULD CAUSE HIGH SERVER LOAD IF USED OFTEN
        String toSend = "AM:List of Multiplayergroups:";

        /*
         * INCREDIBLY EVIL!
         */
        java.util.Hashtable<String, mekwars.server.campaign.SPlayer> allPlayers = new java.util.Hashtable<String, mekwars.server.campaign.SPlayer>();
        for (House vh : CampaignMain.campaignMain.getData().getAllHouses()) {
            mekwars.server.campaign.SHouse h = (mekwars.server.campaign.SHouse) vh;
            allPlayers.putAll(h.getAllOnlinePlayers());
        }
        /*
         * End PHENOMENAL EVIL.
         */

        java.util.Hashtable<Integer, java.util.Vector<mekwars.server.campaign.SPlayer>> result = new java.util.Hashtable<Integer, java.util.Vector<mekwars.server.campaign.SPlayer>>();
        java.util.Enumeration<mekwars.server.campaign.SPlayer> e = allPlayers.elements();
        while (e.hasMoreElements()) {
            //Check all players for equal Groupentries..
            mekwars.server.campaign.SPlayer p = e.nextElement();
            if (p.getGroupAllowance() != 0) {
                java.util.Vector<mekwars.server.campaign.SPlayer> v;
                if (result.get(p.getGroupAllowance()) == null) {
                    v = new java.util.Vector<mekwars.server.campaign.SPlayer>(1, 1);
                } else {v = result.get(p.getGroupAllowance());}
                v.add(p);
                result.put(p.getGroupAllowance(), v);
            }
        }

        java.util.Enumeration<Integer> groups = result.keys();
        while (groups.hasMoreElements()) {
            Integer GroupID = groups.nextElement();
            java.util.Vector<mekwars.server.campaign.SPlayer> members = result.get(GroupID);
            toSend += "<br>Group #" + GroupID + ":";
            for (int i = 0; i < members.size(); i++) {
                mekwars.server.campaign.SPlayer p = (mekwars.server.campaign.SPlayer) members.elementAt(i);
                toSend += p.getName() + " + ";
            }
            toSend = toSend.substring(0, toSend.lastIndexOf("+") - 1);

        }
        CampaignMain.campaignMain.toUser(toSend, Username, true);

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
