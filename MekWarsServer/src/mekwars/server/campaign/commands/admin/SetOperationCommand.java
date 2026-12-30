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
 * Original author - jtighe (torren@users.sourceforge.net)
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

//Syntax setoperation#optype#opname#data
/**
 * Saves an operation file that the client of an administrator sends. It also deletes the file with the checksums, so
 * that all clients load the operations again.
 */
public class SetOperationCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Op Type[Short/Long/Special]#Op Name";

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

        String opType;
        String opName;

        try {
            opType = command.nextToken();
            opName = command.nextToken();
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("Syntax setoperation#optype#opname", Username, true);
            return;
        }

        java.io.File opFile;
        try {
            opFile = SafePath.resolveChild(java.nio.file.Path.of("data", "operations"),
                  opType + "/" + opName + ".txt").toFile();
        } catch (java.io.IOException ex) {
            CampaignMain.campaignMain.toUser("Operations must be in data/operations.", Username, true);
            return;
        }

        try {
            java.io.FileOutputStream fos = new java.io.FileOutputStream(opFile);
            java.io.PrintStream ps = new java.io.PrintStream(fos);
            while (command.hasMoreTokens()) {
                ps.println(command.nextToken().replaceAll("\\(pound\\)", "#"));
            }
            ps.close();
            fos.close();

        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("Unable to write to " + opFile.getName(), Username, true);
            return;
        }

        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has updated " + opFile.getName());
        // Delete md5 file so clients will refresh properly
        java.io.File md5File = new java.io.File("./data/operations/opsmd5.txt");
        if (md5File.exists()) {
            md5File.delete();
        }
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}//end RetrieveShortOperation
