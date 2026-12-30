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


/**
 * Lists the folders and files of the build tables.
 */
public class BuildTableListCommand implements Command {
    private static final MMLogger LOGGER = MMLogger.create(BuildTableListCommand.class);
    private static final java.nio.file.Path TABLES = java.nio.file.Path.of("data", "buildtables");

    int accessLevel = 2;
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
        //Syntax BuildTableList#Path

        // the path below the folder of the build tables, as in the links; empty for the folder itself
        String tablePath = "";
        java.io.File file = TABLES.toFile();

        if (command.hasMoreTokens()) {
            try {
                java.nio.file.Path tables = TABLES.toAbsolutePath().normalize();
                java.nio.file.Path requested = SafePath.resolveChild(tables, removeTableFolder(command.nextToken()));
                file = requested.toFile();
                tablePath = tables.relativize(requested).toString().replace('\\', '/');
            } catch (java.io.IOException ex) {
                CampaignMain.campaignMain.toUser("AM:Unsafe build table path.", Username, true);
                return;
            }
        }
        String filePath = "data/buildtables" + (tablePath.isEmpty() ? "" : "/" + tablePath);

        try {
            String results = "Files in " + filePath + "<br>";
            if (file.isDirectory()) {
                String[] fileList = file.list();
                for (int i = 0; i < fileList.length; i++) {
                    results += "<a href=\"MEKWARS/c buildtablelist#" +
                                     (tablePath.isEmpty() ? "" : tablePath + "/") +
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
                        String folder = tablePath.substring(0, tablePath.lastIndexOf('/') + 1);
                        results += "<a href=\"MEKWARS/c buildtablelist#" +
                                         folder +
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

    /** Removes the folder of the build tables from a path. Players may type the whole path, as links once had it. */
    private static String removeTableFolder(String path) {
        String withoutFolder = path.replace('\\', '/').replaceFirst("^(\\./)?data/buildtables(/|$)", "");
        return withoutFolder.isBlank() ? "." : withoutFolder;
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
