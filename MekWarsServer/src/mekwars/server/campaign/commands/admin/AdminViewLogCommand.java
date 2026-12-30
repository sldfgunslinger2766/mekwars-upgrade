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


import mekwars.common.util.SafePath;
import mekwars.server.campaign.CampaignMain;

/**
 * Shows an administrator a file from the folder of the server, such as a log. It refuses files that are very large.
 */
public class AdminViewLogCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "/path/file";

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

        String fileName = command.nextToken();
        java.io.File logFile;
        try {
            // the names can start with a slash, although they are relative to the folder of the server
            logFile = SafePath.resolveChild(java.nio.file.Path.of("."), fileName.replaceFirst("^/+", "")).toFile();
        } catch (java.io.IOException ex) {
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username + " tried to viewed file " + fileName + " but was denied!");
            CampaignMain.campaignMain.toUser("Sorry but you are not allowed to backout of the root directory!",
                  Username,
                  true);
            return;
        }
        try {
            if (logFile.length() > 3072000) {
                CampaignMain.campaignMain.toUser(
                      "The file you are trying to open is over 3 megs that is not allowed!",
                      Username,
                      true);
                return;
            }
            java.io.FileInputStream fis = new java.io.FileInputStream(logFile);
            java.io.BufferedReader dis = new java.io.BufferedReader(new java.io.InputStreamReader(fis));
            while (dis.ready()) {
                CampaignMain.campaignMain.toUser("SM|" + dis.readLine(), Username, false);
            }
            fis.close();
            dis.close();
            CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has viewed file " + fileName);
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("File Not found", Username, true);
            return;
        }

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
