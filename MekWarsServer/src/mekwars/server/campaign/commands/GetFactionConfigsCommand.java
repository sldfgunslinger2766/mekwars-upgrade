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
 * Original author - Torren (torren@users.sourceforge.net)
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

/*
 * Created on 02.25.2007
 *
 */
package mekwars.server.campaign.commands;
import megamek.logging.MMLogger;
import mekwars.common.util.TokenReader;
import mekwars.server.campaign.CampaignMain;

/**
 * @author Torren (Jason Tighe) Send a factions config to the player. Optional Faction Name variable for Staff to pull
 *       different factions configs.
 */
public class GetFactionConfigsCommand implements Command {
    private static final MMLogger LOGGER = MMLogger.create(GetFactionConfigsCommand.class);

    int accessLevel = 0;
    String syntax = "";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        try {
            if (accessLevel != 0) {
                int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
                if (userLevel < getExecutionLevel()) {
                    CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                           userLevel +
                                                           ". Required: " +
                                                           accessLevel +
                                                           ".", Username, true);
                    CampaignMain.campaignMain.toUser("PL|FC|DONE#DONE", Username, false);
                    return;
                }
            }

            mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);
            String factionName = player.getMyHouse().getName();
            mekwars.server.campaign.SHouse faction = null;
            long timeStamp = -1;

            try {
                timeStamp = TokenReader.readLong(command);
            } catch (Exception ex) {
                CampaignMain.campaignMain.toUser("PL|FC|DONE#DONE", Username, false);
                return;
            }

            if (command.hasMoreElements()) {
                factionName = TokenReader.readString(command);
            }

            faction = CampaignMain.campaignMain.getHouseFromPartialString(factionName);

            if (faction == null || faction.getConfig() == null) {
                CampaignMain.campaignMain.toUser("PL|FC|DONE#DONE", Username, false);
                return;
            }

            /*
             * No reason to update. you're up to date. Calling this command from
             * AdminMenu causes it to fully update each time.
             */
            if (timeStamp >= faction.getLongConfig("TIMESTAMP")) {
                CampaignMain.campaignMain.toUser("PL|FC|DONE#DONE", Username, false);
                return;
            }

            StringBuffer result = new StringBuffer("PL|FC|");
            String delimiter = "#";

            java.util.Enumeration<Object> keys = faction.getConfig().keys();
            while (keys.hasMoreElements()) {
                String key = (String) keys.nextElement();
                String value = faction.getConfig(key);
                result.append(key);
                result.append(delimiter);
                result.append(value);
                result.append(delimiter);
            }// End While

            result.append("DONE#DONE");
            CampaignMain.campaignMain.toUser(result.toString(), Username, false);
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("PL|FC|DONE#DONE", Username, false);
            LOGGER.error(ex, "");
        }
    }

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }

    @Override
    public String getSyntax() {
        return syntax;
    }
}// end GetFactionConfigsCommand
