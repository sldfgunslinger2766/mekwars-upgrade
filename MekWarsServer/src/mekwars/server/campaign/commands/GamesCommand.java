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

package mekwars.server.campaign.commands;

import mekwars.server.campaign.CampaignMain;

/**
 * Lists the battles that are running and those that have ended, for all factions or only for one.
 */
public class GamesCommand implements Command {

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

        //load player
        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
        if (p == null) {
            CampaignMain.campaignMain.toUser(
                  "AM:Null player. Contact an administrator to report this, immediately!",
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
                if (factionName.trim().length() > 0) {factionSort = true;}
            } catch (Exception ex) {
                CampaignMain.campaignMain.toUser("AM:Games command failed. Check your input. It should be:" +
                                                       "/c games (to get all games) or /c games#faction (for a filtered list)",
                      Username,
                      true);
                return;
            }
        }

        //setup headers
        String runningGames = "<h2>Running Games:</h2>";
        String finishedGames = "<br><h2>Finished Games:</h2>";

        int runningGamesCount = 0;
        java.util.TreeMap<Long, mekwars.server.campaign.operations.ShortOperation> timeSort = new java.util.TreeMap<Long, mekwars.server.campaign.operations.ShortOperation>();

        for (mekwars.server.campaign.operations.ShortOperation currO : CampaignMain.campaignMain.getOpsManager()
                                                                     .getRunningOps()
                                                                     .values()) {

            //filter, if we're sorting by faction
            if (factionSort && !currO.hasPlayerWhoseHouseBeginsWith(factionName)) {continue;}

            //if the game is finished, add it to a finished map, using age as a key
            if (currO.getStatus() == mekwars.server.campaign.operations.ShortOperation.STATUS_FINISHED) {
                timeSort.put(currO.getCompletionTime(), currO);
            }

            //add waiting, running and reporting games to runningGames
            else {

                //get the infoString appropriate for the player
                String currInfo = "";
                if (currO.hasPlayerFrom(p.getMyHouse())) {currInfo += "<br>" + currO.getInfo(true, false);} else {
                    currInfo += "<br>" + currO.getInfo(false, false);
                }

                runningGames += currInfo;
                runningGamesCount++;
            }

        }

        if (runningGamesCount == 0) {runningGames += "<br>- None";}

        //list finished games
        if (timeSort.size() == 0) {finishedGames += "<br>- None";} else {
            for (mekwars.server.campaign.operations.ShortOperation currO : timeSort.values()) {
                finishedGames += "<br>" + currO.getInfo(true, false);
            }
        }

        CampaignMain.campaignMain.toUser("SM|" + runningGames + finishedGames, Username, false);
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
