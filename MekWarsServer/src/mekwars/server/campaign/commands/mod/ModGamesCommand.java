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

package mekwars.server.campaign.commands.mod;


import mekwars.server.campaign.CampaignMain;

/**
 * Lists all battles, or those of one faction, with details that only the staff may see.
 */
public class ModGamesCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "[Faction]";

    @Override
    public String getSyntax() {return syntax;}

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

        //load player
        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
        if (p == null) {
            CampaignMain.campaignMain.toUser("Null player. Contact an administrator to report this, immediately!",
                  Username,
                  true);
            return;
        }

        //sort for a specific faction?
        boolean factionSort = false;
        String factionName = "";

        //look for a filtration string
        if (command.hasMoreElements()) {
            try {
                factionName = command.nextToken().toLowerCase();
                if (!factionName.isEmpty() && !factionName.startsWith(" ")) {factionSort = true;}
            } catch (Exception ex) {
                CampaignMain.campaignMain.toUser("Games command failed. Check your input. It should be:" +
                                                       "/c modames (to get all games) or /c modgames#faction (for a filtered list)",
                      Username,
                      true);
                return;
            }
        }

        //setup headers
        String runningGames = "<h2>Running Games (MOD VIEW):</h2><br>";
        String finishedGames = "<h2>Finished Games (MOD VIEW):</h2><br>";

        int runningGamesCount = 0;
        int finishedGamesCount = 0;

        for (mekwars.server.campaign.operations.ShortOperation currO : CampaignMain.campaignMain.getOpsManager()
                                                                     .getRunningOps()
                                                                     .values()) {

            //filter, if we're sorting by faction
            if (factionSort && !currO.hasPlayerWhoseHouseBeginsWith(factionName)) {continue;}

            //get the infoString appropriate for the player
            String currInfo = "";
            currInfo += currO.getInfo(true, true) + "<br>";

            //if the game is finished, add it to finishedGames
            if (currO.getStatus() == mekwars.server.campaign.operations.ShortOperation.STATUS_FINISHED) {
                finishedGames += currInfo;
                finishedGamesCount++;
            }

            //add waiting, running and reporting games to runningGames
            else {
                runningGames += currInfo;
                runningGamesCount++;
            }
        }

        if (runningGamesCount == 0) {runningGames += "- None<br>";}

        if (finishedGamesCount == 0) {finishedGames += "- None<br>";}

        CampaignMain.campaignMain.toUser("SM|" + runningGames + finishedGames, Username, false);

        //show use of command to mods.
        //server.MWLogger.modLog(Username + " used /c modgames.");
        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " used /c modgames.");
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
