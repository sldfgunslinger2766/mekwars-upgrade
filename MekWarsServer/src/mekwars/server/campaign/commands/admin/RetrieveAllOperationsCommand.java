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
 * MekWars - Copyright (C) 2007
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

//Syntax retrievealloperations#optype
/**
 * Sends all operation files of a type to the client.
 */
public class RetrieveAllOperationsCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "optype[Short/Long/Speical]";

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

        try {
            opType = command.nextToken();
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("Syntax retrievealloperations#optype", Username, true);
            return;
        }

        java.io.File opFiles;
        try {
            opFiles = SafePath.resolveChild(java.nio.file.Path.of("data", "operations"), opType).toFile();
        } catch (java.io.IOException ex) {
            CampaignMain.campaignMain.toUser("Operations must be in data/operations.", Username, true);
            return;
        }


        if (!opFiles.exists()) {
            CampaignMain.campaignMain.toUser("No files found for Op type " + opType, Username, true);
            return;
        }

        StringBuilder opData = new StringBuilder();

        for (java.io.File opFile : opFiles.listFiles()) {
            try {
                java.io.FileInputStream fis = new java.io.FileInputStream(opFile);
                java.io.BufferedReader dis = new java.io.BufferedReader(new java.io.InputStreamReader(fis));
                opData.append(opFile.getName().substring(0, opFile.getName().lastIndexOf(".txt")) + "#");
                while (dis.ready()) {
                    opData.append(dis.readLine().replaceAll("#", "(pound)") + "#");
                }
                dis.close();
                fis.close();
                CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has retrieved " + opFile.getName());

                CampaignMain.campaignMain.toUser("PL|RSOD|" + opData.toString(), Username, false);
                //Clean it out for use again.
                opData.setLength(0);
            } catch (Exception ex) {
                CampaignMain.campaignMain.toUser("Unable to read " + opFile.getName(), Username, true);
                return;
            }
        }

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}//end RetrieveAllOperations
