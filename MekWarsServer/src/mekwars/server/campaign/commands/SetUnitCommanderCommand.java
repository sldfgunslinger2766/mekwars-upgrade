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

/*
 * Created on 08.22.2007
 *
 */
package mekwars.server.campaign.commands;

import mekwars.common.Unit;
import megamek.common.units.VTOL;
import mekwars.server.campaign.CampaignMain;

/**
 * @author Jason Tighe
 *
 */
public class SetUnitCommanderCommand implements Command {

    int accessLevel = 0;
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

        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
        mekwars.server.campaign.SHouse house = p.getMyHouse();
        int mechid = -1;
        int armyid = -1;
        boolean commander = false;

        try {
            mechid = Integer.parseInt(command.nextToken());
            armyid = Integer.parseInt(command.nextToken());
            commander = Boolean.parseBoolean(command.nextToken());

        } catch (Exception e) {
            CampaignMain.campaignMain.toUser(
                  "AM:Incorrect syntax. Try: /setUnitCommander unit ID#army ID#true/false",
                  Username,
                  true);
            return;
        }

        mekwars.server.campaign.SUnit m = p.getUnit(mechid);
        mekwars.server.campaign.SArmy army = p.getArmy(armyid);

        if (m == null) {
            CampaignMain.campaignMain.toUser("AM:Could not find a unit with the given ID.", Username, true);
            return;
        }

        if (m.getStatus() == Unit.STATUS_FOR_SALE) {
            CampaignMain.campaignMain.toUser("AM:Units that are for sale on the Market.", Username, true);
            return;
        }

        if (m.getPilot() == null || m.getPilot().getName().equalsIgnoreCase("vacant")) {
            CampaignMain.campaignMain.toUser("AM:This unit does not have a pilot to be a commander for!",
                  Username);
            return;
        }

        if (!house.getBooleanConfig("allowUnitCommander" + Unit.getTypeClassDesc(m.getType()))) {
            CampaignMain.campaignMain.toUser(Unit.getTypeClassDesc(m.getType()) +
                                                   " units are not allowed to be set as unit commanders!",
                  Username);
            return;
        }

        if (!house.getBooleanConfig("allowUnitCommanderVTOL") && m.getEntity() instanceof VTOL) {
            CampaignMain.campaignMain.toUser("AM:VTOL units are not allowed to be set as unit commanders!",
                  Username);
            return;
        }

        if (m.getEntity().isOffBoard()) {
            CampaignMain.campaignMain.toUser("AM:Off board units are not allowed to be set as unit commanders!",
                  Username);
            return;
        }

        if (p.getAmountOfTimesUnitExistsInArmies(m.getId()) < 1) {
            CampaignMain.campaignMain.toUser("AM:the " + m.getModelName() + " is not in any armies!", Username);
            return;
        }

        if (army.isCommander(m.getId()) && commander) {
            CampaignMain.campaignMain.toUser("AM:" +
                                                   m.getModelName() +
                                                   " is already a unit commander for this army!", Username);
            return;
        }
        //start Baruk Khazad!  20151108b
        boolean isInArmy = false;
        for (mekwars.server.campaign.SArmy currA : p.getArmies()) {
            if (currA.isUnitInArmy(m) && !currA.isDisabled()) {
                isInArmy = true;
                break;
            }
        }
        if (isInArmy && p.getDutyStatus() != mekwars.server.campaign.SPlayer.STATUS_RESERVE) {
            CampaignMain.campaignMain.toUser(
                  "AM:Your army is on patrol or fighting and needs to return to base first.",
                  Username,
                  true);
            return;
        }
        //end Baruk Khazad!  20151108b


        p.setSave();

        if (commander) {
            army.addCommander(m.getId());
            CampaignMain.campaignMain.toUser("AM:Unit #" + m.getId() + " has been set as unit commander",
                  Username);
        } else {
            CampaignMain.campaignMain.toUser("AM:Unit #" + m.getId() + " has been removed as unit commander",
                  Username);
            army.removeCommander(m.getId());
        }
        CampaignMain.campaignMain.toUser("PL|SAD|" + army.toString(true, "%"), Username, false);
        CampaignMain.campaignMain.getOpsManager().checkOperations(army, true);

    }// end process()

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

}// end ScrapCommand
