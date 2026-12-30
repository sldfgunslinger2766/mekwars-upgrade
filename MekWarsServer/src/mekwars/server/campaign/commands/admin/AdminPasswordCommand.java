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

package mekwars.server.campaign.commands.admin;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.util.MWPasswd;

/**
 * Manages the accounts of the server: saves the password file, removes the password of a player, or sets the user level
 * of a player.
 */
public class AdminPasswordCommand implements mekwars.server.campaign.commands.Command {
    private static final MMLogger LOGGER = MMLogger.create(AdminPasswordCommand.class);

    // conforming methods
    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Admin Password Commands:<br>" +
                          " /c adminpassword#save - save the password file<br>" +
                          " /c adminpassword#remove#NAME - remove NAME's password<br>" +
                          " /c adminpassword#level#NAME#LEVEL - set a player's userlevel.<br>" +
                          " EXAMPLE: /c adminpassword#remove#urgru<br>" +
                          " EXAMPLE: /c adminpassword#level#urgru#200";

    @Override
    public String getSyntax() {
        return syntax;
    }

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

        if (!command.hasMoreTokens()) {
            CampaignMain.campaignMain.toUser("Admin Password Commands:<br>" +
                                                   " /c adminpassword#save - save the password file<br>" +
                                                   " /c adminpassword#remove#NAME - remove NAME's password<br>" +
                                                   " /c adminpassword#level#NAME#LEVEL - set a player's userlevel.<br>" +
                                                   " EXAMPLE: /c adminpassword#remove#urgru<br>" +
                                                   " EXAMPLE: /c adminpassword#level#urgru#200", Username, true);
            return;
        }

        String action = command.nextToken();
        if (action.equalsIgnoreCase("save")) {
            try {
                MWPasswd.save();
                CampaignMain.campaignMain.toUser("Password-file saved!", Username, true);
                CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has saved the password-file.");
            } catch (Exception ex) {
                CampaignMain.campaignMain.toUser("Problems saving password file!", Username, true);
            }
        } else if (action.equalsIgnoreCase("remove")) {
            String target = command.nextToken();
            MWPasswd.removeRecord(target);
            try {
                MWPasswd.save();
            } catch (Exception ex) {
                LOGGER.error(ex, "");
            }
            CampaignMain.campaignMain.toUser("Password for " + target + " removed!", Username, true);
            CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has removed " + target + "'s password");
        } else if (action.equalsIgnoreCase("level")) {

            String target = command.nextToken();
            int level = Integer.parseInt(command.nextToken());
            mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(target);

            try {
                MWPasswd.getRecord(target).setAccess(level);
            } catch (Exception ex) {
                CampaignMain.campaignMain.toUser(target +
                                                       " is not registered. Have them register, then try again.",
                      Username);
                return;
            }

            try {
                CampaignMain.campaignMain.getServer().getClient(target).setAccessLevel(level);
                CampaignMain.campaignMain.getServer().getUser(target).setLevel(level);
                CampaignMain.campaignMain.getServer().sendRemoveUserToAll(target, false);
                CampaignMain.campaignMain.getServer().sendNewUserToAll(target, false);
                if (p != null) {
                    MWPasswd.writeRecord(p.getPassword(), target);
                    CampaignMain.campaignMain.doSendToAllOnlinePlayers("PI|DA|" +
                                                                             CampaignMain.campaignMain.getPlayerUpdateString(
                                                                                   p), false);
                }

            } catch (Exception ex) {
                LOGGER.error(ex, "");
            }

            CampaignMain.campaignMain.toUser("Level for " + target + " set to " + level + "!", Username, true);
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username + " has set " + target + "'s level to " + level);
        }
    }

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }
}
