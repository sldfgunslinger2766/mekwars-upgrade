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

/**
 * @author jtighe This Command is used by server admins to update owners for a planet.
 *
 */

package mekwars.server.campaign.commands.admin;

import mekwars.common.House;
import mekwars.server.campaign.CampaignMain;

/**
 * Sets how much influence a faction has on a planet.
 */
public class AdminUpdatePlanetOwnershipCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Planet Name#Faction Name#amount";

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
        mekwars.server.campaign.SPlanet planet = null;
        House house = null;
        String houseName;
        int ownerShip = 0;
        int id = -1;

        try {
            planet = CampaignMain.campaignMain.getPlanetFromPartialString(command.nextToken(), Username);
            houseName = command.nextToken();
            house = CampaignMain.campaignMain.getHouseFromPartialString(houseName, null);
            ownerShip = Integer.parseInt(command.nextToken());

        } catch (Exception e) {
            CampaignMain.campaignMain.toUser(
                  "Improper command. Try: /c adminupdateplanetownership#planet#faction#amount",
                  Username,
                  true);
            return;
        }

        if (planet == null) {
            CampaignMain.campaignMain.toUser("Could not find a matching planet.", Username, true);
            return;
        }

        if (house == null && !houseName.equalsIgnoreCase("none")) {
            CampaignMain.campaignMain.toUser("Could not find a matching faction to remove.", Username, true);
            return;
        }

        if (ownerShip <= 0) {
            CampaignMain.campaignMain.toUser("Ownership cannot be less then or equal to 0", Username, true);
            return;
        }

        if (house != null) {id = house.getId();}

        if (ownerShip == planet.getInfluence().getInfluence(id)) {return;}

        planet.getInfluence().updateHouse(id, ownerShip);
        planet.updated();

        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " updated " + houseName + " ownership of " + planet.getName() + " to " + ownerShip + ".");
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
