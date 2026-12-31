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
 * @author jtighe This command is used to set Black Market Settings for max/min cost and production.
 *
 */
package mekwars.server.campaign.commands.admin;

import megamek.logging.MMLogger;
import mekwars.common.Equipment;
import mekwars.server.campaign.CampaignMain;

/**
 * Sets the lowest and the highest cost and production of a part on the black market.
 */
public class AdminSetBlackMarketSettingCommand implements mekwars.server.campaign.commands.Command {
    private static final MMLogger LOGGER = MMLogger.create(AdminSetBlackMarketSettingCommand.class);

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Item Name#Min Cost#Max Cost#Min Production#Max Production";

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

        //get config var and new setting
        String key = "";
        String minCost = "";
        String maxCost = "";
        String minProduction = "";
        String maxProduction = "";


        try {
            key = command.nextToken();
            minCost = command.nextToken();
            maxCost = command.nextToken();
            minProduction = command.nextToken();
            maxProduction = command.nextToken();

            Equipment bme = CampaignMain.campaignMain.getBlackMarketEquipmentTable().get(key);

            if (bme == null) {
                bme = new Equipment();
                bme.setEquipmentInternalName(key);
            }

            bme.setMinCost(Double.parseDouble(minCost));
            bme.setMaxCost(Double.parseDouble(maxCost));
            bme.setMinProduction(Integer.parseInt(minProduction));
            bme.setMaxProduction(Integer.parseInt(maxProduction));

            CampaignMain.campaignMain.getBlackMarketEquipmentTable().put(key, bme);

        } catch (Exception ex) {
            LOGGER.error(ex, "");
        }

        //NOTE:
        //NO MODMAIL for setting changes. Server Config GUI would spam too much.

    }//end process

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
