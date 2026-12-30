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
 * Original Author - Nathan Morris (urgru)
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
 * A simple helper which takes in data for 2 commands, and fires their process() methods. Used to provide html/link
 * which removes one no-play entry and adds another simultaneousnly (previously had to present the users with 2 links,
 * one for each command operation).
 *
 * urgru
 */

package mekwars.server.campaign.commands.helpers;

//imports

import mekwars.server.campaign.CampaignMain;

/**
 * Removes one player from the no-play list and adds another. Links in the chat use it, so that players need only one
 * click.
 */
public class RemoveAndAddNoPlayHelper implements mekwars.server.campaign.commands.Command {

    //process the command.
    int accessLevel = 0;
    String syntax = "";

    @Override
    public String getSyntax() {return syntax;}

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        if (accessLevel != 0) {
            int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
            if (userLevel < getExecutionLevel()) {
                CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                       userLevel +
                                                       ". Required: " +
                                                       accessLevel +
                                                       ".", Username, true);
                return;
            }
        }

        String nameToRemove = "remove#" + command.nextToken() + "#CONFIRM";
        String nameToAdd = "add#" + command.nextToken() + "#CONFIRM";

        java.util.StringTokenizer removeTokenizer = new java.util.StringTokenizer(nameToRemove, "#");
        java.util.StringTokenizer addTokenizer = new java.util.StringTokenizer(nameToAdd, "#");

        //do the remove
        mekwars.server.campaign.commands.NoPlayCommand noplayCommand = new mekwars.server.campaign.commands.NoPlayCommand();
        noplayCommand.process(removeTokenizer, Username);

        //then the add
        noplayCommand.process(addTokenizer, Username);

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

}//end HireAndRequestNewHelper
