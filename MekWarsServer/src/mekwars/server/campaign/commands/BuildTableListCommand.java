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
 * Original author - nmorris (urgru@users.sourceforge.net)
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */

package mekwars.server.campaign.commands;
import megamek.common.units.Entity;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;


public class BuildTableListCommand implements Command {
    private static final MMLogger LOGGER = MMLogger.create(BuildTableListCommand.class);

    int accessLevel = 2;
    String syntax = "";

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
        //Syntax BuildTableList#Path

        String filePath = "./data/buildtables";

        if (command.hasMoreTokens()) {filePath = command.nextToken();}

        java.io.BufferedReader dis = null;
        try {
            java.io.File file = new java.io.File(filePath);
            String results = "Files in " + filePath + "<br>";
            if (file.isDirectory()) {
                String[] fileList = file.list();
                for (int i = 0; i < fileList.length; i++) {
                    results += "<a href=\"MEKWARS/c buildtablelist#" +
                                     filePath +
                                     "/" +
                                     fileList[i] +
                                     "\">" +
                                     fileList[i] +
                                     "</a><br>";
                }
            }
            if (file.isFile()) {
                java.io.FileInputStream fis = new java.io.FileInputStream(file);
                dis = new java.io.BufferedReader(new java.io.InputStreamReader(fis));
                while (dis.ready()) {
                    String line = dis.readLine();
                    if (line.length() <= 1) {continue;}
                    if (line.indexOf(".") != -1) {
                        String fileWithOutChance = line.substring(line.indexOf(" ")).trim();
                        Entity ent = mekwars.server.campaign.SUnit.loadMech(fileWithOutChance);
                        if (ent.getModel().equals("OMG-UR-FD")) {
                            LOGGER.error(fileWithOutChance + " errored in Build Table: " + filePath);
                            results += fileWithOutChance.trim() + "<br>";
                        } else {
                            results += "<a href=\"MEKINFO" +
                                             ent.getChassis() +
                                             " " +
                                             ent.getModel() +
                                             "#" +
                                             ent.calculateBattleValue() +
                                             "#4#5\">" +
                                             line.trim() +
                                             "</a><br>";
                        }
                    } else if (file.getName().indexOf("_") >= 0) {
                        String typeWeight = file.getName().substring(file.getName().indexOf("_"));
                        line = line + typeWeight.trim();
                        String fileWithOutChance;
                        try {
                            fileWithOutChance = line.substring(line.indexOf(" "));
                        } catch (Exception ex) {
                            fileWithOutChance = line;
                        }
                        String tempFilePath = filePath.substring(0, filePath.lastIndexOf("/"));
                        results += "<a href=\"MEKWARS/c buildtablelist#" +
                                         tempFilePath +
                                         "/" +
                                         fileWithOutChance.trim() +
                                         "\">" +
                                         line +
                                         "</a><br>";
                    }

                }
            }
            CampaignMain.campaignMain.toUser("SM|" + results, Username, false);
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("AM:Unknown path try again!", Username, true);
            LOGGER.error("Error with build table list");
            LOGGER.error(ex, "");
            return;
        } finally {
            try {
                if (dis != null) {
                    dis.close();
                }
            } catch (java.io.IOException e) {
                LOGGER.error(e, "");
            }
        }


    }

    public int getExecutionLevel() {return accessLevel;}

    public void setExecutionLevel(int i) {accessLevel = i;}

    public String getSyntax() {return syntax;}
}
