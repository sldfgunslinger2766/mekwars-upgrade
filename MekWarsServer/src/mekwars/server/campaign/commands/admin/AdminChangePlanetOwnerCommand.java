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
 * Gives a planet, with all of its influence, to a faction.
 */
public class AdminChangePlanetOwnerCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "planet#newfaction";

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
        mekwars.server.campaign.SPlanet p = null;
        mekwars.server.campaign.SHouse h = null;

        try {
            p = CampaignMain.campaignMain.getPlanetFromPartialString(command.nextToken(), Username);
            h = CampaignMain.campaignMain.getHouseFromPartialString(command.nextToken(), Username);
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("Improper command. Try: /c adminchangeplanetowner#planet#newfaction",
                  Username,
                  true);
            return;
        }

        if (p == null) {
            CampaignMain.campaignMain.toUser("Could not find a matching planet.", Username, true);
            return;
        }

        if (h == null) {
            CampaignMain.campaignMain.toUser("Could not find a matching faction.", Username, true);
            return;
        }

        //breaks passed
        p.setOwner(p.getOwner(), h, true);//pass in old owner using p.getOwner so people get status updates

        java.util.HashMap<Integer, Integer> flu = new java.util.HashMap<Integer, Integer>();
        flu.put(h.getId(), p.getConquestPoints());
        p.getInfluence().setInfluence(flu);
        p.updated();

        //server.MWLogger.modLog(Username + " gave ownership of " + p.getName() + " to " + h.getName() + ".");
        CampaignMain.campaignMain.toUser("You gave ownership of " + p.getName() + " to " + h.getName() + ".",
              Username,
              true);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " gave ownership of " + p.getName() + " to " + h.getName() + ".");

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
