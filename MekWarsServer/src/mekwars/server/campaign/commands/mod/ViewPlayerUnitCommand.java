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
 * Original author - jtighe (torren@users.sourceforge.net)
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

package mekwars.server.campaign.commands.mod;

import mekwars.common.util.UnitUtils;
import mekwars.server.campaign.CampaignMain;

/**
 * Sends a Players Unit data to a Mod/Admin
 */
public class ViewPlayerUnitCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "Player Name#Unit ID#Show Damage[true/false]";

    @Override
    public String getSyntax() {return syntax;}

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

        //get the player you wish to use
        mekwars.server.campaign.SPlayer p;
        mekwars.server.campaign.SUnit unit;
        int unitId;
        boolean damage = false;
        try {
            p = CampaignMain.campaignMain.getPlayer(command.nextToken());
            unitId = Integer.parseInt(command.nextToken());
            damage = Boolean.parseBoolean(command.nextToken());
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("Syntax: ViewPlayerUnit#Name#UnitID#ShowDamage[true/false]",
                  Username);
            return;
        }

        if (p == null) {
            CampaignMain.campaignMain.toUser("Player does not exist!", Username);
            return;
        }
        unit = p.getUnit(unitId);

        if (unit == null) {
            CampaignMain.campaignMain.toUser(p.getName() + " does not have unit #" + unitId, Username);
            return;
        }

        String fileName = unit.getEntity().getChassis() + " " + unit.getEntity().getModel();
        if (!damage) {
            CampaignMain.campaignMain.toUser("PL|VUI|" +
                                                   fileName +
                                                   "#" +
                                                   unit.getBVForMatch() +
                                                   "#" +
                                                   unit.getPilot().getGunnery() +
                                                   "#" +
                                                   unit.getPilot().getPiloting() +
                                                   "#" +
                                                   UnitUtils.unitBattleDamage(unit.getEntity(), true),
                  Username,
                  false);
        } else {
            CampaignMain.campaignMain.toUser("PL|VURD|" +
                                                   fileName +
                                                   "#" +
                                                   UnitUtils.unitBattleDamage(unit.getEntity(), true),
                  Username,
                  false);
        }
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " has viewed " + p.getName() + "'s " + unit.getModelName());
        CampaignMain.campaignMain.toUser(Username + " has viewed your " + unit.getModelName() + ".", p.getName());

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
