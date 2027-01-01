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

import mekwars.common.CampaignData;
import mekwars.common.House;
import mekwars.common.Unit;
import mekwars.server.campaign.CampaignMain;

// AdminGrantComponents#Faction#Type#WeightClass#Components
/**
 * Sets the components of one faction or of all factions to their maximum, to a number, or to zero.
 */
public class AdminResetFactionComponentsCommand implements mekwars.server.campaign.commands.Command {

    final int actionFill = 0;
    final int actionEmpty = 1;
    final int actionFillTo = 2;
    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "faction name or all#Full or a number";

    public AdminResetFactionComponentsCommand() {

    }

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

        //vars
        mekwars.server.campaign.SHouse h = null;
        int action = -1;
        int amountToFillTo = 0;
        String fname = "";
        String requestedAmount = "";

        if (!command.hasMoreTokens()) {
            CampaignMain.campaignMain.toUser("Improper command.  Try /adminResetFactionComponents " + syntax,
                  Username);
            return;
        }
        fname = command.nextToken();

        if (!command.hasMoreTokens()) {
            CampaignMain.campaignMain.toUser("Improper command.  Try /adminResetFactionComponents " + syntax,
                  Username);
            return;
        }
        requestedAmount = command.nextToken();
        if (requestedAmount.trim().equalsIgnoreCase("full")) {
            action = actionFill;
        } else {
            try {
                amountToFillTo = Integer.parseInt(requestedAmount);
            } catch (Exception e) {
                CampaignMain.campaignMain.toUser("Improper amount.  Could not parse " +
                                                       requestedAmount +
                                                       " into Integer.", Username);
                return;
            }
            if (amountToFillTo == 0) {
                action = actionEmpty;
            } else {
                action = actionFillTo;
            }
        }

        if (fname.trim().equalsIgnoreCase("all")) {
            // Cycle through the factions
            for (House faction : CampaignData.cd.getAllHouses()) {
                // Call the function that actually does all the work
                if (((mekwars.server.campaign.SHouse) faction).isNewbieHouse() || faction.getName().equalsIgnoreCase("None")) {
                    continue;
                }
                reset((mekwars.server.campaign.SHouse) faction, action, amountToFillTo);
                CampaignMain.campaignMain.toUser("You reset components for " + faction.getName(), Username, true);
                CampaignMain.campaignMain.doSendModMail("NOTE",
                      Username + " reset components for " + faction.getName());
            }
        } else {
            try {
                h = (mekwars.server.campaign.SHouse) CampaignMain.campaignMain.getData().getHouseByName(fname);
                if (h == null) {
                    CampaignMain.campaignMain.toUser("Unable to find faction " + fname, Username);
                    return;
                }
            } catch (Exception e) {
                CampaignMain.campaignMain.toUser("Unable to find faction " + fname, Username);
                return;
            }
            reset(h, action, amountToFillTo);
            CampaignMain.campaignMain.toUser("You reset components for " + h.getName(), Username, true);
            CampaignMain.campaignMain.doSendModMail("NOTE", Username + " reset components for " + h.getName());

        }
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    private void reset(mekwars.server.campaign.SHouse h, int action, int fillTo) {
        for (int weight = Unit.LIGHT; weight <= Unit.ASSAULT; weight++) {
            for (int type = Unit.MEK; type < Unit.MAX_BUILD; type++) {
                if (action == actionFill) {
                    h.addPP(weight, type, h.getMaxAllowedPP(weight, type) - h.getPP(weight, type), true);
                } else {
                    h.addPP(weight, type, fillTo - h.getPP(weight, type), true);
                }
            }
        }
    }
}
