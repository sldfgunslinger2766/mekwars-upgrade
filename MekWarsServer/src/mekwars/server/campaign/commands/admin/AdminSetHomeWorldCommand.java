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
 * MekWars - Copyright (C) 2005
 *
 * Original author - Torren (torren@users.sourceforge.net)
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

/*
 * Created on 10.26.2005
 *
 */
package mekwars.server.campaign.commands.admin;

import mekwars.server.campaign.CampaignMain;

/**
 * Sets whether a planet is a homeworld. Without a value, it reverses the present setting.
 */
public class AdminSetHomeWorldCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Planet Name#[true/false]";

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

        boolean homeworld = false;
        mekwars.server.campaign.SPlanet planet = null;

        try {
            planet = CampaignMain.campaignMain.getPlanetFromPartialString(command.nextToken(), Username);
            if (command.hasMoreTokens()) {homeworld = Boolean.parseBoolean(command.nextToken());} else {
                homeworld = !planet.isHomeWorld();
            }
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("Invalid syntax. Try: adminsethomeworld#Planet#[true/false]",
                  Username);
        }

        if (planet == null) {return;}

        planet.setHomeWorld(homeworld);

        CampaignMain.campaignMain.toUser(planet.getName() + "'s homeworld status set to: " + homeworld + ".",
              Username,
              true);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " has set " + planet.getName() + "'s homeworld status to: " + homeworld + ".");
        planet.updated();
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
