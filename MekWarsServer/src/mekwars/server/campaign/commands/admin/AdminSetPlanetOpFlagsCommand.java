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
 * MekWars - Copyright (C) 2006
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


import mekwars.common.Planet;
import mekwars.server.campaign.CampaignMain;

/**
 * Replaces the operation flags of a planet. The flag of connector systems is kept.
 */
public class AdminSetPlanetOpFlagsCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Planet Name#FlagCode#FlagCode#...<br>NOTE: you can repeat FlagCode multiple times.<br>NOTE:This will reset all the flags for the planet to these flags!";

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

        if (!command.hasMoreTokens()) {
            CampaignMain.campaignMain.toUser(
                  "Syntax AdminSetPlanetOpFlags#Planet#FlagCode#FlagCode#...<br>NOTE: you can repeat FlagCode multiple times.<br>NOTE:This will reset all the flags for the planet to these flags!",
                  Username);
            return;
        }

        mekwars.server.campaign.SPlanet planet = (mekwars.server.campaign.SPlanet) CampaignMain.campaignMain.getData()
                                                                         .getPlanetByName(command.nextToken());
        if (planet == null) {
            CampaignMain.campaignMain.toUser("Unknown Planet", Username, true);
            return;
        }

        java.util.TreeMap<String, String> map = new java.util.TreeMap<String, String>();
        try {
            while (command.hasMoreTokens()) {
                String key = command.nextToken();
                if (CampaignMain.campaignMain.getData().getPlanetOpFlags().containsKey(key)) {
                    map.put(key, CampaignMain.campaignMain.getData().getPlanetOpFlags().get(key));
                } else {CampaignMain.campaignMain.toUser(key + " is not a valid plant ops flag!", Username);}
            }
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser(
                  "Syntax AdminSetPlanetOpFlags#Planet#FlagCode#FlagCode#...<br>NOTE: you can repeat FlagCode multiple times.<br>NOTE:This will reset all the flags for the planet to these flags!",
                  Username);
            return;
        }

        if (planet.isConnector()) {
            map.put(Planet.CONNECTOR_FLAG, Planet.CONNECTOR_FLAG_NAME);
        }
        planet.setPlanetFlags(map);
        CampaignMain.campaignMain.toUser("Op flags set for " + planet.getName(), Username, true);
        //server.MWLogger.modLog(Username + " set the op flags for "+planet.getName());
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " has set the op flags for " + planet.getName());

        planet.updated();
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
