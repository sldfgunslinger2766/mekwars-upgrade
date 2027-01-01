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

package mekwars.server.campaign.commands;

import mekwars.common.Army;
import mekwars.server.campaign.CampaignMain;

/**
 * Sets how many units more than an army its opponents may have. It needs the setting {@code AllowLimiters}.
 */
public class ArmyUpperLimiterCommand implements Command {

    int accessLevel = 0;
    String syntax = "";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        //access check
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

        if (command.hasMoreElements()) {

            //first, make sure limiters are allowed ...
            boolean limitsAllowed = Boolean.parseBoolean(CampaignMain.campaignMain.getConfig("AllowLimiters"));
            if (!limitsAllowed) {
                CampaignMain.campaignMain.toUser("AM:Limits are disabled.", Username, true);
                return;
            }


            int armyid = Integer.parseInt((String) command.nextElement());
            if (command.hasMoreElements()) {

                int limit = Integer.parseInt(command.nextToken());
                mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
                if (p != null) {
                    if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
                        CampaignMain.campaignMain.toUser("AM:You cannot change limits while active.",
                              Username,
                              true);
                        return;
                    }
                    mekwars.server.campaign.SArmy army = p.getArmy(armyid);
                    if (army != null) {

                        if (limit < Army.NO_LIMIT) {//-1 is NO_LIMIT
                            CampaignMain.campaignMain.toUser("AM:You may not set negative limits.",
                                  Username,
                                  true);
                            return;
                        }

                        //check to make sure that the proposed limit doesnt hit the buffer
                        int bufferAmt = CampaignMain.campaignMain.getIntegerConfig("UpperLimitBuffer");
                        if (limit < bufferAmt && limit != Army.NO_LIMIT) {
                            CampaignMain.campaignMain.toUser("AM:You must set an upper limit of " +
                                                                   bufferAmt +
                                                                   "or more.", Username, true);
                            return;
                        }

                        army.setUpperLimiter(limit);
                        p.setSave();

                        if (limit == -1) {
                            CampaignMain.campaignMain.toUser("AM:Army #" + armyid + "'s upper limit disabled.",
                                  Username,
                                  true);
                        } else {
                            CampaignMain.campaignMain.toUser("AM:Army #" +
                                                                   armyid +
                                                                   "'s upper limit set to " +
                                                                   limit +
                                                                   ".", Username, true);
                        }

                        CampaignMain.campaignMain.toUser("PL|SAB|" +
                                                               army.getID() +
                                                               "#" +
                                                               army.getLowerLimiter() +
                                                               "#" +
                                                               army.getUpperLimiter(), Username, false);
                    }
                }
            }
        }
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
