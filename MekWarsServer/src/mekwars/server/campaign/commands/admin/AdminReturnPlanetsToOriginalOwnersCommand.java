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
 * MekWars - Copyright (C) 2007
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

import java.util.ArrayList;
import java.util.List;

import megamek.logging.MMLogger;
import mekwars.common.House;
import mekwars.common.Planet;
import mekwars.server.campaign.CampaignMain;

/**
 * Gives all planets back to their original owners. The administrator must confirm this twice.
 */
public class AdminReturnPlanetsToOriginalOwnersCommand implements mekwars.server.campaign.commands.Command {
    private static final MMLogger LOGGER = MMLogger.create(AdminReturnPlanetsToOriginalOwnersCommand.class);

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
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

        //look for confirmation
        if (!command.hasMoreTokens() || !command.nextToken().equalsIgnoreCase("confirm")) {
            CampaignMain.campaignMain.toUser(
                  "Do you want to return all planets to their original owners? If so, [<a href=\"MEKWARS/c adminreturnplanetstooriginalowners#confirm\">click to confirm.</a>]",
                  Username,
                  true);
            return;
        }

        //check for double confirmation
        if (!command.hasMoreTokens() || !command.nextToken().equalsIgnoreCase("confirm")) {
            CampaignMain.campaignMain.toUser(
                  "Are you *ABSOLUTELY SURE* you want to return planets to their original owners? This cannot be easily reversed. If so, [<a href=\"MEKWARS/c adminreturnplanetstooriginalowners#confirm#confirm\">click to re-confirm.</a>]",
                  Username,
                  true);
            return;
        }

        // look for the owners first, so that nothing changes if one of them does not exist any more
        List<String> planetsWithoutOwner = new ArrayList<>();
        for (Planet planet : CampaignMain.campaignMain.getData().getAllPlanets()) {
            String originalOwner = planet.getOriginalOwner();
            if (CampaignMain.campaignMain.getHouseFromPartialString(originalOwner, null) == null) {
                planetsWithoutOwner.add(planet.getName() + " (" + originalOwner + ")");
            }
        }
        if (!planetsWithoutOwner.isEmpty()) {
            CampaignMain.campaignMain.toUser("AM:No planet was returned, because the original owners of these planets" +
                                                   " do not exist: " +
                                                   String.join(", ", planetsWithoutOwner) +
                                                   ". Change them with AdminSetPlanetOriginalOwner.", Username, true);
            return;
        }

        for (House currH : CampaignMain.campaignMain.getData().getAllHouses()) {
            mekwars.server.campaign.SHouse h = (mekwars.server.campaign.SHouse) currH;
            // also takes away the warehouses and the unit support of the planets, which addPlanet adds again
            for (mekwars.server.campaign.SPlanet planet : new ArrayList<>(h.getPlanets().values())) {
                h.removePlanet(planet);
            }
            h.setComponentProduction(0);

        }

        //doubly confirmed. loop through every planet and restore it to the original owner
        for (Planet currP : CampaignMain.campaignMain.getData().getAllPlanets()) {

            //cast to planet
            mekwars.server.campaign.SPlanet p = (mekwars.server.campaign.SPlanet) currP;
            LOGGER.info("Returning planet " + p.getName() + " to original owner");
            int totalCP = p.getConquestPoints();
            //get original owner
            mekwars.server.campaign.SHouse origOwner = CampaignMain.campaignMain.getHouseFromPartialString(p.getOriginalOwner(),
                  Username);
            //change the ownership in the respective SHouses
            p.setOwner(p.getOwner(), origOwner, true);

            //change the planet's influence table

            java.util.HashMap<Integer, Integer> flu = new java.util.HashMap<Integer, Integer>();
            flu.put(origOwner.getId(), totalCP);
            p.getInfluence().setInfluence(flu);

            //set updated flag so players' maps refresh
            p.updated();
        }

        //server.MWLogger.modLog(Username + " restored all plants to their original owners.");
        CampaignMain.campaignMain.toUser("You restored all plants to their original owners.", Username, true);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " restored all plants to their original owners.");

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
