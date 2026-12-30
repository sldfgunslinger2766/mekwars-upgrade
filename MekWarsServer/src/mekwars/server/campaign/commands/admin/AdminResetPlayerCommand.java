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

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.saves.SavedFile;

/**
 * Resets one player, all players of a faction, or everybody, and logs them out. The administrator must confirm this
 * with {@code CONFIRM}.
 */
public class AdminResetPlayerCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Player Name/Faction Name/All#CONFIRM";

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

        //variables
        String resetType = "";
        String commandConfirmed = "";
        try {
            resetType = command.nextToken();
            commandConfirmed = command.nextToken();
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser(
                  "Improper command. Try: /c adminresetplayer#Player Name/Faction Name/All#CONFIRM",
                  Username,
                  true);
            return;
        }

        if (!commandConfirmed.equals("CONFIRM")) {
            CampaignMain.campaignMain.toUser(
                  "Improper command. Try: /c adminresetplayer#Player Name/Faction Name/All#CONFIRM",
                  Username,
                  true);
            return;
        }

        if (resetType.equalsIgnoreCase("all")) {
            java.io.File[] playerList = new java.io.File("./campaign/players").listFiles();

            for (int i = 0; i < playerList.length; i++) {
                java.io.File playerFile = playerList[i];
                if (playerFile.isDirectory() || !playerFile.getName().endsWith(SavedFile.ENDING)) {continue;}

                mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(playerFile.getName()
                                                                                           .substring(0,
                                                                                                 playerFile.getName()
                                                                                                       .indexOf(
                                                                                                             ".dat")));

                if (player == null) {continue;}

                player.reset("CONFIRM");
                CampaignMain.campaignMain.doLogoutPlayer(player.getName());

            }
            //server.MWLogger.modLog(Username + " has reset all player accounts.");
            CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has reset all player accounts.");
        } else if (CampaignMain.campaignMain.getData().getHouseByName(resetType) != null) {
            // only the full name counts: a part of it is too dangerous for a command that cannot be undone
            java.io.File[] playerList = new java.io.File("./campaign/players").listFiles();

            for (int i = 0; i < playerList.length; i++) {
                java.io.File playerFile = playerList[i];
                if (playerFile.isDirectory() || !playerFile.getName().endsWith(SavedFile.ENDING)) {continue;}

                mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(playerFile.getName()
                                                                                           .substring(0,
                                                                                                 playerFile.getName()
                                                                                                       .indexOf(
                                                                                                             ".dat")));

                if (player == null) {continue;}

                if (player.getMyHouse().getName().equalsIgnoreCase(resetType)) {
                    player.reset("CONFIRM");
                    CampaignMain.campaignMain.doLogoutPlayer(player.getName());
                }

            }
            //server.MWLogger.modLog(Username + " has reset all player accounts for faction "+resetType);
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username + " has reset all player accounts for faction " + resetType);
        } else if (CampaignMain.campaignMain.getPlayer(resetType) != null) {
            mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(resetType);
            player.reset("CONFIRM");
            CampaignMain.campaignMain.doLogoutPlayer(player.getName());
            //server.MWLogger.modLog(Username + " has reset "+player.getName()+"'s account.");
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username + " has reset " + player.getName() + "'s account.");
        } else {
            CampaignMain.campaignMain.toUser("AM:There is no player or faction with the full name " + resetType + ".",
                  Username,
                  true);
            return;
        }

        CampaignMain.campaignMain.forceSavePlayers(Username);
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
