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

/**
 * @author jtighe
 *       <p>
 *       Command Saves the black market sales and Production data.
 */
package mekwars.server.campaign.commands.admin;

import megamek.logging.MMLogger;
import mekwars.common.Equipment;
import mekwars.server.campaign.CampaignMain;

/**
 * Saves the costs and the production of all parts of the black market to {@code data/blackmarketsettings.dat}.
 */
public class AdminSaveBlackMarketConfigsCommand implements mekwars.server.campaign.commands.Command {
    private static final MMLogger LOGGER = MMLogger.create(AdminSaveBlackMarketConfigsCommand.class);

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


        try {
            java.io.PrintStream ps = new java.io.PrintStream(new java.io.FileOutputStream(
                  "./data/blackmarketsettings.dat"));
            ps.println("#Timestamp=" + System.currentTimeMillis());

            for (String key : CampaignMain.campaignMain.getBlackMarketEquipmentTable().keySet()) {
                Equipment bme = CampaignMain.campaignMain.getBlackMarketEquipmentTable().get(key);
                if (bme.getMaxProduction() <= 0) {continue;}
                ps.print(bme.getEquipmentInternalName());
                ps.print("#");//if the maxCost is less then mincost set min cost to the same as max
                ps.print(Math.min(bme.getMaxCost(), bme.getMinCost()));
                ps.print("#");
                ps.print(bme.getMaxCost());
                ps.print("#");//if the maxProduction is less then minProduction set minProduction to the same as max.
                ps.print(Math.min(bme.getMaxProduction(), bme.getMinProduction()));
                ps.print("#");
                ps.print(bme.getMaxProduction());
                ps.println("#");
            }
            ps.close();
        } catch (java.io.FileNotFoundException fe) {
            LOGGER.error("blackmarketsettings.dat not found");
        } catch (Exception ex) {
            LOGGER.error(ex, "");
        }

        CampaignMain.campaignMain.toUser("AM:Black Market Settings saved!", Username, true);
        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has saved the Black Market Settings");

    }//end process

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
