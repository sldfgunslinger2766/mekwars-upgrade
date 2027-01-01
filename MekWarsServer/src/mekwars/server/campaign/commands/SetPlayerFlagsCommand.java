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

package mekwars.server.campaign.commands;

import mekwars.server.campaign.CampaignMain;

/**
 * Lets a moderator set, clear or switch the flags of a player.
 */
public class SetPlayerFlagsCommand implements Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    ;
    String syntax = "/c SetPlayerFlags#Player#FlagName#[true|false|toggle]...";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
        if (userLevel < getExecutionLevel()) {
            CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                   userLevel +
                                                   ". Required: " +
                                                   accessLevel +
                                                   ".", Username, true);
            return;
        }

        String pName = command.nextToken();
        if (pName == null) {
            CampaignMain.campaignMain.toUser("AM: missing user name, use syntax " + getSyntax(), Username, true);
            return;
        }

        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(pName);
        if (p == null) {
            CampaignMain.campaignMain.toUser("AM: unable to load player " + pName, Username, true);
            return;
        }

        while (command.hasMoreTokens()) {
            String fName = command.nextToken();
            String value;
            if (command.hasMoreTokens()) {
                value = command.nextToken();
            } else {
                CampaignMain.campaignMain.toUser("AM: Missing value for flag " + fName, Username, true);
                return;
            }
            if (value.equalsIgnoreCase("toggle")) {
                value = Boolean.toString(!p.getFlagStatus(fName));
            }
            String userCommand = "PF|SF|" + fName + "|" + value + "|";
            p.setFlagStatus(fName, value);
            p.setSave();
            CampaignMain.campaignMain.toUser(userCommand, pName, false);
        }
        CampaignMain.campaignMain.toUser("AM: Flags set for " + pName, Username, true);
    }

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }

    @Override
    public String getSyntax() {
        return syntax;
    }


}
