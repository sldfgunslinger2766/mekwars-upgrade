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

package mekwars.server.campaign.commands.admin;

import mekwars.common.flags.PlayerFlags;
import mekwars.server.campaign.CampaignMain;


/**
 * Sets, adds or deletes the default flags of players, and tells all clients.
 */
public class AdminUpdateDefaultPlayerFlagsCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "[D or S]#flagname[#value if action is Set]...";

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
        PlayerFlags flags = CampaignMain.campaignMain.getDefaultPlayerFlags();
        String action;
        String flagName;
        boolean value = false;

        while (command.hasMoreTokens()) {
            action = command.nextToken();
            flagName = command.nextToken();

            if (action.equalsIgnoreCase("S")) {
                value = Boolean.parseBoolean(command.nextToken());
                if (!flags.getFlagNames().contains(flagName)) {
                    int id = flags.getAvailableID();
                    flags.addFlag(flagName, id, value);
                    CampaignMain.campaignMain.doSendToAllOnlinePlayers("PF|AF|" +
                                                                             flagName +
                                                                             "|" +
                                                                             Integer.toString(id) +
                                                                             "|" +
                                                                             Boolean.toString(value) +
                                                                             "|", false);
                    CampaignMain.campaignMain.toUser("Added DefaultPlayerFlag " +
                                                           flagName +
                                                           " with a value of " +
                                                           Boolean.toString(value), Username, true);
                } else {
                    flags.setFlag(flagName, value);
                    CampaignMain.campaignMain.doSendToAllOnlinePlayers("PF|SSDF|" +
                                                                             flagName +
                                                                             "|" +
                                                                             Boolean.toString(value) +
                                                                             "|", false);
                    CampaignMain.campaignMain.toUser("Setting DefaultPlayerFlag " +
                                                           flagName +
                                                           " to a value of " +
                                                           Boolean.toString(value), Username, true);
                }
            } else if (action.equalsIgnoreCase("D")) {
                flags.clearFlag(flagName);
                CampaignMain.campaignMain.doSendToAllOnlinePlayers("PF|DF|" + flagName + "|", false);
                CampaignMain.campaignMain.toUser("Removed DefaultPlayerFlag " + flagName, Username, true);
            }
        }
        CampaignMain.campaignMain.getDefaultPlayerFlags().save();
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

}
