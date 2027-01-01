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
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;


/**
 * Saves the user levels that all commands need to {@code data/commands/commands.dat}.
 */
public class AdminSaveCommandLevelsCommand implements mekwars.server.campaign.commands.Command {
    private static final MMLogger LOGGER = MMLogger.create(AdminSaveCommandLevelsCommand.class);

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "";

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

        java.util.TreeMap<String, mekwars.server.campaign.commands.Command> commandTable = new java.util.TreeMap<>(
              CampaignMain.campaignMain.getServerCommands());

        java.nio.file.Path file = java.nio.file.Path.of("data", "commands", "commands.dat");
        try {
            java.nio.file.Files.createDirectories(file.getParent());
            try (java.io.PrintStream p = new java.io.PrintStream(new java.io.FileOutputStream(file.toFile()))) {
                for (var entry : commandTable.entrySet()) {
                    p.println(entry.getKey().toUpperCase() + "#" + entry.getValue().getExecutionLevel());
                }
            }
        } catch (java.io.IOException ex) {
            LOGGER.error(ex, "Unable to save command levels");
            CampaignMain.campaignMain.toUser("AM:The command levels could not be saved.", Username, true);
            return;
        }

        CampaignMain.campaignMain.toUser("AM:Command levels saved!", Username, true);
        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has saved the command levels to file.");

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
