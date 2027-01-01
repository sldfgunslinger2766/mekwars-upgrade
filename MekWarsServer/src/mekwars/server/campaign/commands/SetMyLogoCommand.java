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

import java.util.ResourceBundle;

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.PlayerLogo;
import mekwars.server.util.MWPasswd;

/**
 * Sets the address of the picture that is the logo of the player. Without an address, this is the logo of the faction.
 */
public class SetMyLogoCommand implements Command {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.commands.messages");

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

        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);

        if (!command.hasMoreTokens()) {
            player.setMyLogo(player.getMyHouse().getLogo());
        } else {
            String newLogo = command.nextToken().trim();
            if (MWPasswd.getRecord(Username) == null) {
                CampaignMain.campaignMain.toUser(
                      "AM:You cannot set a logo until you registered your Name. Please use the File Menu -> Register Nickname to do so!",
                      Username,
                      true);
                return;
            }
            // The client suggests the present logo, which can be that of the faction
            String factionLogo = player.getMyHouse().getLogo();
            if (newLogo.isEmpty() || newLogo.equals(factionLogo.trim())) {
                player.setMyLogo(factionLogo);
            } else if (PlayerLogo.isAllowed(newLogo)) {
                player.setMyLogo(newLogo);
            } else {
                CampaignMain.campaignMain.toUser("AM:" + MESSAGES.getString("logo.notAllowed"), Username, true);
                return;
            }
        }
        player.setSave();
        CampaignMain.campaignMain.toUser("PL|SUL|" + player.getMyLogo(), Username, false);
        CampaignMain.campaignMain.toUser("AM:You've set your Logo to " + player.getMyLogo(), Username, true);
        CampaignMain.campaignMain.toUser("AM:It'll look like this: <img height=\"150\" width=\"150\" src =\"" +
                                               player.getMyLogo() +
                                               "\">", Username, true);
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
