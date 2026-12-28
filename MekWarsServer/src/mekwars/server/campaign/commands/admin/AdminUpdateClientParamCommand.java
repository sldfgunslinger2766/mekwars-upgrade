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
 * MekWars - Copyright (C) 2006
 *
 * Original author - jtighe (torren@sourceforge.net)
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

import mekwars.server.campaign.CampaignMain;

/**
 * AdminUpdateClientParam allows an admin to set a client param for a single player or all players online. Unlike other
 * commands, this cannot be delegated to lower userlevels. Instead, it is locked IAuthenticator.ADMIN.
 * <p>
 * Format: adminupdateclientparam#targetname[ALL]#param#param value
 */
public class AdminUpdateClientParamCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Player Name[ALL]#param#param value";

    @Override
    public String getSyntax() {return syntax;}

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}//cannot be changed

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        //access level check. hard check'ed to admin.
        if (CampaignMain.campaignMain.getServer().getUserLevel(Username) <
                  mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN) {
            CampaignMain.campaignMain.toUser("Only admins may use the update client param command.",
                  Username,
                  true);
            return;
        }

        String playerName;
        String param;
        String paramValue;
        try {
            playerName = command.nextToken();
            param = command.nextToken();
            paramValue = command.nextToken();
        } catch (java.util.NoSuchElementException e) {
            CampaignMain.campaignMain.toUser(
                  "Improper format. Try: /adminupdateclientparam player Name[ALL]#param#param value",
                  Username,
                  true);
            return;
        }

        //ensure the player exits
        if (!playerName.equalsIgnoreCase("all") && CampaignMain.campaignMain.getPlayer(playerName) == null) {
            CampaignMain.campaignMain.toUser("update client param failed. Could not find player: " + playerName,
                  Username,
                  true);
            return;
        }

        if (!playerName.equalsIgnoreCase("all")) {
            CampaignMain.campaignMain.toUser("PL|UCP|" + param + "|" + paramValue, playerName, false);
        } else {
            CampaignMain.campaignMain.doSendToAllOnlinePlayers("PL|UCP|" + param + "|" + paramValue, false);
        }

        //checks passed. we have a valid player and command name. tell everyone about the spoof ...
        //MWLogger.modLog(Username + " used update client param to update " + playerName + "'s " + param + " to " + paramValue);
        CampaignMain.campaignMain.doSendModMail("WARNING",
              Username + " used update client param to update " + playerName + "'s " + param + " to " + paramValue);
        CampaignMain.campaignMain.toUser("you updated " + playerName + "'s " + param + " to " + paramValue,
              Username,
              true);

    }//end process()
}//end AdminTerminateAllCommand
