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

//import java.util.Hashtable;

import mekwars.common.AdvancedTerrain;
import mekwars.common.Continent;
import mekwars.common.PlanetEnvironments;
import mekwars.server.campaign.CampaignMain;

//import mekwars.common.Terrain;
//import mekwars.common.PlanetEnvironment;

/**
 * Assigns an advanced terrain, with its gravity, temperature and other conditions, to a terrain of a planet.
 */
public class SetAdvancedPlanetTerrainCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Planet Name$Terrain ID$AdvTerrain ID";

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

        mekwars.server.campaign.SPlanet planet = (mekwars.server.campaign.SPlanet) CampaignMain.campaignMain.getData()
                                                                         .getPlanetByName(command.nextToken());
        if (planet == null) {
            CampaignMain.campaignMain.toUser("Unknown Planet", Username, true);
            return;
        }

        int id = Integer.parseInt(command.nextToken());
        int aid = Integer.parseInt(command.nextToken());
        //		int conid = 0;

        AdvancedTerrain AT = CampaignMain.campaignMain.getData().getAdvancedTerrain(aid);
        PlanetEnvironments originalPe = planet.getEnvironments();
        PlanetEnvironments changedPe = new PlanetEnvironments();
        Continent[] Cont = originalPe.toArray();

        for (int x = 0; x < originalPe.size(); x++) {
            if (Cont[x].getEnvironment().getId() == id) {
                changedPe.add(new Continent(Cont[x].getSize(), Cont[x].getEnvironment(), AT));
            } else {
                changedPe.add(Cont[x]);
            }
        }

        planet.setEnvironments(changedPe);
        planet.updated();

        CampaignMain.campaignMain.toUser("Advanced Terrain set for terrain: " +
                                               CampaignMain.campaignMain.getData()
                                                     .getTerrain(id)
                                                     .getName() +
                                               "(" +
                                               AT.getName() +
                                               ") on planet " +
                                               planet.getName(), Username, true);
        //server.MWLogger.modLog(Username + " set Advanced Terrain for terrain: "+aTerrain.getDisplayName()+" on planet "+planet.getName());
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username +
                    " has set Advanced Terrain for terrain: " +
                    CampaignMain.campaignMain.getData().getTerrain(id).getName() +
                    "(" +
                    AT.getName() +
                    ") on planet " +
                    planet.getName());

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
