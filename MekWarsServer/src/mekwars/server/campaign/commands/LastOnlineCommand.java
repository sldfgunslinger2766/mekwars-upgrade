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

import mekwars.common.House;
import mekwars.server.campaign.CampaignMain;

/**
 * Shows when a player was last online.
 */
public class LastOnlineCommand implements Command {

    int accessLevel = 0;
    String syntax = "";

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

        String name = command.nextToken().toLowerCase();

        mekwars.server.campaign.SmallPlayer smallp = null;
        java.util.Iterator<House> i = CampaignMain.campaignMain.getData().getAllHouses().iterator();
        boolean playerFound = false;
        while (i.hasNext() && !playerFound) {
            mekwars.server.campaign.SHouse h = (mekwars.server.campaign.SHouse) i.next();
            smallp = h.getSmallPlayers().get(name);
            if (smallp != null) {playerFound = true;}
        }//end while(more elements && haven't found target yet)

        if (smallp == null || smallp.getLastOnline() == 0) {
            CampaignMain.campaignMain.toUser("AM:Target player doesn't exist, or has not been"
                                                   + " online since the last server restart.", Username, true);
            return;
        }

        //smallp exists. send info.
        java.util.Date lastDate = new java.util.Date(smallp.getLastOnline());
        String result = smallp.getName() +
                              " (" +
                              smallp.getMyHouse().getColoredName() +
                              ") was last online: " +
                              lastDate +
                              ". ";
        result += "That's " + ((System.currentTimeMillis() - smallp.getLastOnline()) / 86400000) + " days";
        result += ", " + ((System.currentTimeMillis() - smallp.getLastOnline()) % 86400000) / 3600000 + " hours";
        CampaignMain.campaignMain.toUser(result, Username, true);

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
