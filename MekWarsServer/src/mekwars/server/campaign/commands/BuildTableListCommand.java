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
import mekwars.common.util.BuildTableFile;
import mekwars.common.util.BuildTableLine;
import mekwars.common.util.SafePath;
import mekwars.common.util.UnitFileNames;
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

        String filePath = "data/buildtables";

        if (command.hasMoreTokens()) {
            String requestedPath = command.nextToken();
            try {
                filePath = SafePath.resolveChild(java.nio.file.Path.of("data", "buildtables"),
                      requestedPath).toString();
            } catch (java.io.IOException ex) {
                CampaignMain.campaignMain.toUser("AM:Unsafe build table path.", Username, true);
                return;
            }
        }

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
                String table = BuildTableFile.getTitle(file.toPath());
                for (BuildTableLine line : BuildTableFile.read(file.toPath()).lines()) {
                    if (!line.isTable()) {
                        String fileWithOutChance = UnitFileNames.toFileName(line.name());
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
                                             line.weight() +
                                             " " +
                                             UnitFileNames.removeExtension(line.name()) +
                                             "</a><br>";
                        }
                    } else {
                        String otherTable = line.name() + BuildTableFile.getClassSuffix(table);
                        String tempFilePath = filePath.substring(0, filePath.lastIndexOf("/"));
                        results += "<a href=\"MEKWARS/c buildtablelist#" +
                                         tempFilePath +
                                         "/" +
                                         otherTable +
                                         ".txt\">" +
                                         line.weight() +
                                         " " +
                                         otherTable +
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
        }
    }

    public int getExecutionLevel() {return accessLevel;}

    public void setExecutionLevel(int i) {accessLevel = i;}

    public String getSyntax() {return syntax;}
}
