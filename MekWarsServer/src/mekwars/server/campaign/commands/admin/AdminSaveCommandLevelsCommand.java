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

        java.util.TreeMap<String, mekwars.server.campaign.commands.Command> commandTable = new java.util.TreeMap<String, mekwars.server.campaign.commands.Command>(
              CampaignMain.campaignMain.getServerCommands());
        java.io.PrintStream p = null;
        try {

            java.io.File fp = new java.io.File("./data/commands");
            if (!fp.exists()) {fp.mkdir();}

            java.io.FileOutputStream out = new java.io.FileOutputStream("./data/commands/commands.dat");
            p = new java.io.PrintStream(out);

            String commandName = "";
            for (java.util.Iterator<String> i = commandTable.keySet().iterator();
                  i.hasNext();
                  commandName = (String) i.next()) {
                mekwars.server.campaign.commands.Command commandMethod = CampaignMain.campaignMain.getServerCommands()
                                                                       .get(commandName);
                if (commandName == null || commandMethod == null) {continue;}
                p.println(commandName.toUpperCase() + "#" + commandMethod.getExecutionLevel());
            }
        } catch (Exception ex) {
            LOGGER.error(ex, "");
            LOGGER.error("Unable to save command levels");
        } finally {
            p.close();
        }
        CampaignMain.campaignMain.toUser("AM:Command levels saved!", Username, true);
        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has saved the command levels to file.");

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
