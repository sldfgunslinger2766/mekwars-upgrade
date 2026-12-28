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
 * Original author - Jason Tighe (torren@users.sourceforge.net)
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */

package mekwars.server.campaign.commands;

import mekwars.common.House;
import mekwars.server.campaign.CampaignMain;


/**
 * Syntax  /ListSubFaction FactionName
 */

public class ListSubFactionCommand implements Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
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

        String factionName = "";
        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);

        try {
            if (command.hasMoreTokens() && CampaignMain.campaignMain.getServer().isModerator(Username)) {
                factionName = command.nextToken();
            } else {factionName = player.getMyHouse().getName();}
        } catch (Exception ex) {
            factionName = player.getMyHouse().getName();
        }

        if (factionName.equalsIgnoreCase("all")) {

            for (House faction : CampaignMain.campaignMain.getData().getAllHouses()) {
                StringBuffer result = new StringBuffer("SM|Subfaction list for faction ");
                result.append(faction.getName());
                for (String subFactionName : faction.getSubFactionList().keySet()) {
                    result.append("<BR>");
                    result.append(subFactionName);
                }

                CampaignMain.campaignMain.toUser(result.toString(), Username, false);
                result.setLength(0);
            }
            return;
        }

        mekwars.server.campaign.SHouse faction = CampaignMain.campaignMain.getHouseFromPartialString(factionName,
              Username);

        if (faction == null) {return;}

        StringBuffer result = new StringBuffer("SM|Subfaction list for faction ");
        result.append(faction.getName());
        for (String subFactionName : faction.getSubFactionList().keySet()) {
            result.append("<BR>");
            result.append(subFactionName);
        }

        CampaignMain.campaignMain.toUser(result.toString(), Username, false);
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
