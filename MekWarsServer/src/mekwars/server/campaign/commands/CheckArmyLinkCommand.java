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

package mekwars.server.campaign.commands;


import mekwars.server.campaign.CampaignMain;

/**
 * Shows how the C3 units in an army of a fighting player are linked. Administrators can also see this for players who
 * do not fight.
 */
public class CheckArmyLinkCommand implements Command {

    int accessLevel = 0;
    String syntax = "";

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

        mekwars.server.campaign.SPlayer p = null;
        int armyid = -1;
        mekwars.server.campaign.SArmy army = null;

        try {
            p = CampaignMain.campaignMain.getPlayer(command.nextToken());
            armyid = Integer.parseInt(command.nextToken());
            army = p.getArmy(armyid);
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper format. Try: /c checkarmylink#name#armyid",
                  Username,
                  true);
            return;
        }

        if (p.getDutyStatus() != mekwars.server.campaign.SPlayer.STATUS_FIGHTING &&
                  CampaignMain.campaignMain.getServer().getUserLevel(Username) <
                        mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN) {
            CampaignMain.campaignMain.toUser("AM:You may only check links in fighting players' amries.",
                  Username,
                  true);
            return;
        }

        StringBuilder toSend = new StringBuilder("Link info for " + p.getName() + "'s Army #" + armyid + ":");
        if (army.getC3Network().size() < 1) {
            toSend.append(" No Linked C3.");
            CampaignMain.campaignMain.toUser(toSend.toString(), Username, true);
        } else {
            java.util.Enumeration<Integer> c3Units = army.getC3Network().keys();
            while (c3Units.hasMoreElements()) {
                Integer c3U = c3Units.nextElement();
                Integer c3M = army.getC3Network().get(c3U);
                toSend.append("<br>Unit " + c3U + " is linked to unit " + c3M + ".");
            }
            CampaignMain.campaignMain.toUser(toSend.toString(), Username, true);
        }
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
