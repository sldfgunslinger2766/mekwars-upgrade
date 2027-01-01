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

// AdminGrantComponents#Faction#Type#WeightClass#Components
/**
 * Gives a faction components for units of a type and weight class.
 */
public class AdminGrantComponentsCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "faction#type#weight#numcomponents";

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
        String typestring = "";
        String weightstring = "";
        int comps = -1;
        int unitType = Unit.MEK;
        int unitWeight = Unit.LIGHT;

        try {
            h = (mekwars.server.campaign.SHouse) CampaignMain.campaignMain.getData().getHouseByName(command.nextToken());
            typestring = command.nextToken();
            weightstring = command.nextToken();
            comps = Integer.parseInt(command.nextToken());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser(
                  "Improper command. Try: /c admingrancomponents#faction#type#weight#numcomponents",
                  Username,
                  true);
            return;
        }

        if (h == null) {
            CampaignMain.campaignMain.toUser("Couldn't find a faction with that name.", Username, true);
            return;
        }

        try {
            unitType = Integer.parseInt(typestring);
        } catch (Exception ex) {
            unitType = Unit.getTypeIDForName(typestring);
        }

        try {
            unitWeight = Integer.parseInt(weightstring);
        } catch (Exception ex) {
            unitWeight = Unit.getWeightIDForName(weightstring.toUpperCase());
        }

        h.addPP(unitWeight, unitType, comps, true);
        CampaignMain.campaignMain.toUser("You granted " + comps + " Comps to " + h.getName(), Username, true);
        //server.MWLogger.modLog(Username + " granted " + comps+ " Comps to " + h.getName());
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " granted " + comps + " Comps to " + h.getName());

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
