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

import mekwars.common.Influences;
import mekwars.server.campaign.CampaignMain;

/**
 * Creates the training faction, named by the setting {@code NewbieHouseName}, and its planet Solaris VII.
 */
public class AdminCreateSolarisCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "";

    @Override
    public String getSyntax() {
        return syntax;
    }

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        // access level check
        int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
        if (userLevel < getExecutionLevel()) {
            CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                   userLevel +
                                                   ". Required: " +
                                                   accessLevel +
                                                   ".", Username, true);
            return;
        }

        // Add the Newbie-SHouse
        mekwars.server.campaign.SHouse solaris = new mekwars.server.campaign.NewbieHouse(CampaignMain.campaignMain.getData()
                                                                               .getUnusedHouseID(),
              CampaignMain.campaignMain.getConfig("NewbieHouseName"),
              "#33CCCC",
              4,
              5,
              "SOL");

        CampaignMain.campaignMain.addHouse(solaris);
        java.util.HashMap<Integer, Integer> solFlu = new java.util.HashMap<Integer, Integer>();
        solFlu.put(CampaignMain.campaignMain.getHouseFromPartialString(CampaignMain.campaignMain.getConfig(
              "NewbieHouseName"), null).getId(), 100);
        mekwars.server.campaign.SPlanet newbieP = new mekwars.server.campaign.SPlanet(0,
              "Solaris VII",
              new Influences(solFlu),
              0,
              0,
              -3,
              -2);
        CampaignMain.campaignMain.addPlanet(newbieP);

        solaris.addPlanet(newbieP);
        CampaignMain.campaignMain.toUser(CampaignMain.campaignMain.getConfig("NewbieHouseName"),
              Username,
              true);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " has created " + CampaignMain.campaignMain.getConfig("NewbieHouseName"));

    }

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }
}
