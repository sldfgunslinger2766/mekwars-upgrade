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

import mekwars.server.campaign.CampaignMain;

// AdminAllowHouseDefection#House#true/false
/**
 * Allows or forbids players to defect to a faction or from it. Without a value, it reverses the present setting.
 */
public class AdminAllowHouseDefectionCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "factionname#to/from#true/false";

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
            mekwars.server.campaign.SHouse faction = (mekwars.server.campaign.SHouse) CampaignMain.campaignMain.getData()
                                                                            .getHouseByName(command.nextToken());
            if (faction == null) {
                CampaignMain.campaignMain.toUser("Unknown faction!", Username, true);
                return;
            }
            String toFrom = command.nextToken();

            boolean lock;
            if (command.hasMoreElements()) {lock = Boolean.parseBoolean(command.nextToken());} else {
                if (toFrom.equalsIgnoreCase("to")) {
                    if (faction.getHouseDefectionTo()) {lock = false;} else {lock = true;}
                } else {
                    if (faction.getHouseDefectionFrom()) {lock = false;} else {lock = true;}
                }
            }

            if (toFrom.equalsIgnoreCase("to")) {faction.setHouseDefectionTo(lock);} else {
                faction.setHouseDefectionFrom(lock);
            }

            if (!lock) {
                CampaignMain.campaignMain.toUser("You've blocked defection " +
                                                       toFrom.toLowerCase() +
                                                       " " +
                                                       faction.getName(), Username, true);
                //server.MWLogger.modLog(Username + " has blocked defection "+toFrom.toLowerCase()+" "+ faction.getName());
                CampaignMain.campaignMain.doSendModMail("NOTE",
                      Username + " has blocked defection " + toFrom.toLowerCase() + " " + faction.getName());
            } else {
                CampaignMain.campaignMain.toUser("You've allowed defection " +
                                                       toFrom.toLowerCase() +
                                                       " " +
                                                       faction.getName(), Username, true);
                //server.MWLogger.modLog(Username + " has allowed defection "+toFrom.toLowerCase()+" "+ faction.getName());
                CampaignMain.campaignMain.doSendModMail("NOTE",
                      Username + " has allowed defections " + toFrom.toLowerCase() + " " + faction.getName());
            }

            faction.updated();
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser(
                  "Command failed. Make sure format was: /c adminallowhousedefection#factionname#to/from#true/false",
                  Username,
                  true);
        }

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
