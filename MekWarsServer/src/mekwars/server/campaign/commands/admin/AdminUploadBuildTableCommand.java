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
 * Replaces a build table with the one that the client of an administrator sends, and keeps a backup of the old one.
 */
public class AdminUploadBuildTableCommand implements mekwars.server.campaign.commands.Command {

    /*
     * This command allows an Admin to upload a single build table
     * from a directory on their local machine.  The directory structure
     * on the local machine must match that on the server - i.e, ./buildtables/rare
     * ./buildtables/reward and ./buildtables/standard.  The replacement build
     * table is put into place and a backup of the original build table is created.
     */

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "[rare/reward/standard]/Build Table File Name";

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
        String name = command.nextToken();
        String fileName;
        try {
            fileName = SafePath.resolveChild(java.nio.file.Path.of("data", "buildtables"), name).toString();
        } catch (java.io.IOException ex) {
            CampaignMain.campaignMain.toUser("Build tables must be in data/buildtables.", Username, true);
            return;
        }

        if (!command.hasMoreElements()) {
            CampaignMain.campaignMain.toUser(
                  "No file data found. This may be due to the fact that the command line was used intead of the GUI.",
                  Username,
                  true);
            return;
        }
        try {
            java.io.File newTable = new java.io.File(fileName);
            if (newTable.exists()) {
                // Back it up
                String newFileName = fileName + ".bak";
                java.io.File backupFile = new java.io.File(newFileName);
                if (backupFile.exists()) {backupFile.delete();}
                newTable.renameTo(backupFile);
                newTable.delete();
            }
            java.io.FileOutputStream out = new java.io.FileOutputStream(fileName);
            java.io.PrintStream p = new java.io.PrintStream(out);
            while (command.hasMoreTokens()) {
                p.println(command.nextToken());
            }
            p.close();
            out.close();

            CampaignMain.campaignMain.toUser(name + " Saved", Username, true);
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
