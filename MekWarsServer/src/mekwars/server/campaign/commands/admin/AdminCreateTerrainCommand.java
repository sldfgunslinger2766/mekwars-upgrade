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

import java.text.MessageFormat;
import java.util.ResourceBundle;

import megamek.logging.MMLogger;
import mekwars.common.Continent;
import mekwars.common.StaticMap;
import mekwars.common.Terrain;
import mekwars.server.campaign.CampaignMain;


/**
 * Adds a terrain to a planet, with its advanced terrain and the chance that a battle takes place there. The terrain can
 * also be a static map.
 */
public class AdminCreateTerrainCommand implements mekwars.server.campaign.commands.Command {
    private static final MMLogger LOGGER = MMLogger.create(AdminCreateTerrainCommand.class);

    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.commands.admin.messages");

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Planet Name#TerrainType#AdvancedTerrain#Chance";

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

        try {
            mekwars.server.campaign.SPlanet p = CampaignMain.campaignMain.getPlanetFromPartialString(command.nextToken(),
                  Username);
            String terraintype = command.nextToken();
            String advTerrainType = command.nextToken();
            int chance = Integer.parseInt(command.nextToken());

            if (p == null) {
                CampaignMain.campaignMain.toUser("Planet not found:", Username, true);
                return;
            }

            if (StaticMap.isTerrainName(terraintype)
                  && (StaticMap.findSize(terraintype.substring(StaticMap.TERRAIN_PREFIX.length())) == null)) {
                CampaignMain.campaignMain.toUser(MessageFormat.format(MESSAGES.getString("staticMap.noBoard"),
                      terraintype), Username, true);
                return;
            }
            Terrain terrain = StaticMap.findTerrain(CampaignMain.campaignMain.getData(), terraintype);
            if (terrain == null) {
                CampaignMain.campaignMain.toUser(MessageFormat.format(MESSAGES.getString("terrain.unknown"),
                      terraintype), Username, true);
                return;
            }

            Continent cont = new Continent(chance,
                  terrain,
                  CampaignMain.campaignMain.getData().getAdvancedTerrainByName(advTerrainType));
            p.getEnvironments().add(cont);
            p.updated();

            //server.MWLogger.modLog(Username + " added terrain to " + p.getName() + " (" + terraintype + ").");
            CampaignMain.campaignMain.toUser("Terrain added to " +
                                                   p.getName() +
                                                   "(" +
                                                   terraintype +
                                                   "-" +
                                                   advTerrainType +
                                                   ").", Username, true);
            if (StaticMap.isTerrainName(terraintype)
                  && !CampaignMain.campaignMain.getBooleanConfig("UseStaticMaps")) {
                CampaignMain.campaignMain.toUser(MESSAGES.getString("staticMap.off"), Username, true);
            }
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username +
                        " added terrain to planet " +
                        p.getName() +
                        "(" +
                        terraintype +
                        "-" +
                        advTerrainType +
                        ").");
        } catch (Exception ex) {
            LOGGER.error(ex, "");
        }
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
