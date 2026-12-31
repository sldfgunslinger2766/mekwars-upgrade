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
 * Original author - nmorris (urgru@users.sourceforge.net)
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


import mekwars.server.campaign.CampaignMain;

/*
 * A command which is used to pase lane or army information
 * into a factionchat stream. Convenience command used by links
 * in MyStatusCommand and in portions of the client GUI.
 */
/**
 * Shows an army or a unit of the player in the chat of the faction.
 */
public class ShowToHouseCommand implements Command {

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

        //get the player
        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);

        if (p == null) {
            CampaignMain.campaignMain.toUser("AM:Null player. Report this to an admin. Show fails.",
                  Username,
                  true);
            return;
        }

        String showType = "";
        try {
            showType = command.nextToken();
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper usage. Try: /c showtofaction#type#id", Username, true);
            return;
        }

        //get ID to remove
        int id = -1;
        try {
            id = Integer.parseInt(command.nextToken());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper usage. Try: /c showtofaction#type#id", Username, true);
            return;
        }

        //determine type and generate a return
        try {
            if (showType.toLowerCase().startsWith("a")) {
                CampaignMain.campaignMain.doSendHouseMail(p.getMyHouse(),
                      Username,
                      "My army: " + p.getArmy(id).getDescription(true, false, false));
            }
            if (showType.toLowerCase().startsWith("u")) {
                CampaignMain.campaignMain.doSendHouseMail(p.getMyHouse(),
                      Username,
                      "My unit: " + p.getUnit(id).getDescription(false));
            }
            return;
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Error while attempting to Show. Incorrect ID?", Username, true);
            return;
        }

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
