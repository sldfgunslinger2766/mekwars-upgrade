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

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.ReserveProposal;

/**
 * Refuses an attack that another player proposed while both are in reserve.
 */
public class DeclineAttackFromReserveCommand implements Command {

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

        mekwars.server.campaign.SPlayer ap = null;

        try {
            ap = CampaignMain.campaignMain.getPlayer(command.nextToken());
        } catch (Exception ex) {
            return;
        }

        ReserveProposal proposal = (ap == null) ? null : ap.getReserveProposal();
        if ((proposal == null) || !proposal.isFor(Username)) {
            CampaignMain.campaignMain.toUser("AM:There is no such proposal for you.", Username, true);
            return;
        }

        long launchTime = ap.getLastAttackFromReserve();

        if (launchTime +
                  (Long.parseLong(CampaignMain.campaignMain.getConfig("AttackFromReserveResponseTime")) * 60000) <
                  System.currentTimeMillis()) {
            CampaignMain.campaignMain.toUser("AM:Sorry but this offer has already expired.", Username, true);
            return;
        }

        if (!ap.takeReserveProposal(proposal)) {
            CampaignMain.campaignMain.toUser("AM:Sorry but this offer has already expired.", Username, true);
            return;
        }

        ap.setLastAttackFromReserve(launchTime -
                                          (Long.parseLong(CampaignMain.campaignMain.getConfig(
                                                "AttackFromReserveResponseTime")) * 60000));

        CampaignMain.campaignMain.toUser("AM:" + Username + " has declined your proposal.", ap.getName(), true);
        CampaignMain.campaignMain.toUser("AM:You have declined " + ap.getName() + "'s proposal.", Username, true);

    }//end process

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}

}//end AttackFromReserveCommand
