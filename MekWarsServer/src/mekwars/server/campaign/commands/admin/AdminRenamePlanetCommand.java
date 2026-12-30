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

package mekwars.server.campaign.commands.admin;

import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.saves.SavedFile;

/**
 * Renames a planet, including its saved file.
 */
public class AdminRenamePlanetCommand implements mekwars.server.campaign.commands.Command {
    private static final MMLogger LOGGER = MMLogger.create(AdminRenamePlanetCommand.class);

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "PlanetID#OldName#NewName";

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

        int pID = -1;
        String oldName = "";
        String newName = "";

        if (command.hasMoreElements()) {pID = Integer.parseInt(command.nextToken());}
        if (command.hasMoreElements()) {oldName = command.nextToken();}
        if (command.hasMoreElements()) {newName = command.nextToken();}

        if (pID == -1 || oldName.isEmpty() || newName.isEmpty()) {
            // Incorrect command format
            CampaignMain.campaignMain.toUser("Improper command. Try: /adminrenameplanet planetID#oldName#newName",
                  Username,
                  true);
            return;
        }

        mekwars.server.campaign.SPlanet p = CampaignMain.campaignMain.getPlanetFromPartialString(oldName, Username);

        if (p == null) {
            CampaignMain.campaignMain.toUser("Could not find a matching planet.", Username, true);
            return;
        }

        p.setName(newName);
        try {
            SavedFile.delete(java.nio.file.Path.of("campaign", "planets",
                  oldName.toLowerCase().trim() + SavedFile.ENDING));
        } catch (java.io.IOException ex) {
            LOGGER.error(ex, "Unable to delete the file of a planet");
        }
        CampaignMain.campaignMain.savePlanetData();

        CampaignMain.campaignMain.updateHousePlanetUpdate();
        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " renamed " + oldName + " to " + newName);

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

}
