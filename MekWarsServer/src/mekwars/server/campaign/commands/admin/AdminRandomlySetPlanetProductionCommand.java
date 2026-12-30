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
 * MekWars - Copyright (C) 2008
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

import mekwars.common.House;
import mekwars.common.Planet;
import mekwars.server.campaign.CampaignMain;

/**
 * Gives every planet a random component production between two values, or none. The administrator must confirm this
 * twice.
 */
public class AdminRandomlySetPlanetProductionCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "min#max[set to 0 to reset all planets to 0]";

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

        int min = Integer.parseInt(command.nextToken());
        int max = Integer.parseInt(command.nextToken());

        if (max == 0) {min = 0;}
        // look for confirmation
        if (!command.hasMoreTokens() || !command.nextToken().equalsIgnoreCase("confirm")) {
            CampaignMain.campaignMain.toUser(
                  "Do you want to change all of the planets production? If so, [<a href=\"MEKWARS/c AdminRandomlySetPlanetProduction#" +
                        min +
                        "#" +
                        max +
                        "#confirm\">click to confirm.</a>",
                  Username,
                  true);
            return;
        }

        // check for double confirmation
        if (!command.hasMoreTokens() || !command.nextToken().equalsIgnoreCase("confirm")) {
            CampaignMain.campaignMain.toUser(
                  "Are you *ABSOLUTELY SURE* you want to change all of the planets production? This cannot be easily reversed. If so, [<a href=\"MEKWARS/c AdminRandomlySetPlanetProduction#" +
                        min +
                        "#" +
                        max +
                        "#confirm#confirm\">click to re-confirm.</a>",
                  Username,
                  true);
            return;
        }

        // doubly confirmed. loop through every planet and restore it to the
        // original owner
        for (Planet currP : CampaignMain.campaignMain.getData().getAllPlanets()) {

            // cast to planet
            mekwars.server.campaign.SPlanet p = (mekwars.server.campaign.SPlanet) currP;

            if (p.isConnector() || ((p.getCompProduction() > 0) && (max > 0))) {
                continue;
            }

            int production = CampaignMain.campaignMain.getRandomNumber(max);

            production = Math.max(production, min);
            // change production
            p.setCompProduction(production);

            // set updated flag so players' maps refresh
            p.updated();
        }

        // the production of a faction is the sum of that of its planets
        for (House currH : CampaignMain.campaignMain.getData().getAllHouses()) {
            mekwars.server.campaign.SHouse h = (mekwars.server.campaign.SHouse) currH;
            int productionAmount = 0;
            for (mekwars.server.campaign.SPlanet planet : h.getPlanets().values()) {
                productionAmount += planet.getCompProduction();
            }
            h.setComponentProduction(productionAmount);
        }

        CampaignMain.campaignMain.toUser("You have set production for all of the planets.", Username, true);
        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has set production for all of the planets.");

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
