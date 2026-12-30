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
import megamek.logging.MMLogger;
import mekwars.common.util.SafePath;
import mekwars.server.campaign.CampaignMain;


/**
 * Sends one MUL file from {@code data/armies} to the client.
 */
public class RetrieveMulCommand implements mekwars.server.campaign.commands.Command {
    private static final MMLogger LOGGER = MMLogger.create(RetrieveMulCommand.class);

    /*
     * This command allows an Admin to upload a single build table
     * from a directory on their local machine.  The directory structure
     * on the local machine must match that on the server - i.e, ./buildtables/rare
     * ./buildtables/reward and ./buildtables/standard.  The replacement build
     * table is put into place and a backup of the original build table is created.
     */

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "FileName";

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
            fileName = SafePath.resolveChild(java.nio.file.Path.of("data", "armies"), name).toString();
        } catch (java.io.IOException ex) {
            CampaignMain.campaignMain.toUser("Mul files must be in data/armies.", Username, true);
            return;
        }
        java.io.BufferedReader br = null;
        try {
            java.io.File mul = new java.io.File(fileName);
            if (!mul.exists()) {
                CampaignMain.campaignMain.toUser("Unable to find file " + name, Username);
                return;
            }
            StringBuffer sendData = new StringBuffer("PL|RMF|");
            java.io.FileInputStream fis = new java.io.FileInputStream(mul);
            br = new java.io.BufferedReader(new java.io.InputStreamReader(fis));

            sendData.append(mul.getName());
            sendData.append("#");
            while (br.ready()) {
                sendData.append(br.readLine());

                if (sendData.lastIndexOf("#") == sendData.length() - 1) {sendData.append(" ");}
                sendData.append("#");
            }
            CampaignMain.campaignMain.toUser(sendData.toString(), Username, false);

        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("File Not found", Username, true);
            return;
        } finally {
            if (br != null) {
                try {
                    br.close();
                } catch (java.io.IOException e) {
                    LOGGER.error(e, "");
                }
            }
        }

        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has retrived mul file " + name);

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
