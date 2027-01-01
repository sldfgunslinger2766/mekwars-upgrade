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

//import mekwars.server.MWChatServer.auth.IAuthenticator;

//import mekwars.common.campaign.pilot.Pilot;

import megamek.codeUtilities.MathUtility;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.chaos.StartForce;

/**
 * @author Salient for the SolFreeBuild option. This will allow SOL players to remove units they created from their
 *       inventory
 */
public class SolDeleteUnitCommand implements Command {

    int accessLevel = 1;
    String syntax = "Unit ID";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        //access level checks
        int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
        mekwars.server.campaign.SHouse h = p.getMyHouse();

        if (userLevel < getExecutionLevel()) {
            CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                   userLevel +
                                                   ". Required: " +
                                                   accessLevel +
                                                   ".", Username, true);
            return;
        }

        if (StartForce.isOpen(p)) {
            SUnit returned = command.hasMoreTokens() ? p.getUnit(MathUtility.parseInt(command.nextToken().strip(), -1)) : null;
            if (returned == null) {
                Answers.send(Username, "startForce.syntax", "soldeleteunit#" + syntax);
            } else {
                StartForce.removeUnit(p, returned);
            }
            return;
        }

        if (!Boolean.parseBoolean(CampaignMain.campaignMain.getConfig("Sol_FreeBuild"))) {
            CampaignMain.campaignMain.toUser("AM:This command is disabled on this server.", Username, true);
            return;
        }

        if (!h.getName().equalsIgnoreCase(CampaignMain.campaignMain.getConfig("NewbieHouseName"))) {
            CampaignMain.campaignMain.toUser("AM: Only players in " +
                                                   CampaignMain.campaignMain.getConfig("NewbieHouseName") +
                                                   " can use this command.", Username, true);
            return;
        }


        //non null target, so attempt the scrap
        int unitID = Integer.parseInt((String) command.nextElement());
        mekwars.server.campaign.SUnit u = p.getUnit(unitID);

        //break out if the player doesn't have a unit with that id
        if (u == null) {
            CampaignMain.campaignMain.toUser("Target player doesn't have a unit with ID# " + unitID + ".",
                  Username,
                  true);
            return;
        }

        if (Answers.refuseMissingFile(u, Username)) {
            return;
        }

        //tell the player
        CampaignMain.campaignMain.toUser("AM:" + Username + "'s " + u.getModelName() + " was removed.",
              Username,
              true);

        p.removeUnit(unitID, true);

        //if the limit is on for SOL players, they have the ability to use this command to delete units
        //So, when they do, we need to subtract one from their free mek counter.
        //though.. i think this may be dead code, pretty sure if there is a limit the del option wont show
        if (CampaignMain.campaignMain.getConfig("FreeBuild_LimitPostDefOnly").equalsIgnoreCase("false") &&
                  h.getName().equalsIgnoreCase(CampaignMain.campaignMain.getConfig("NewbieHouseName")) &&
                  Integer.parseInt((h.getConfig("FreeBuild_Limit"))) > 0) {
            p.addMekToken(-1);
        }

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}//end SolDeleteUnitCommand
