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
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */

package mekwars.server.campaign.commands.leader;

import mekwars.common.util.ComponentToCritsConverter;
import mekwars.server.campaign.CampaignMain;

/**
 * Sets how many spare parts of a kind the faction makes from its components, and from which type and weight class.
 * Staff can do this for any faction.
 */
public class SetComponentConversionCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = CampaignMain.campaignMain.getIntegerConfig("factionLeaderLevel");
    String syntax = "Crit Name#Weight#Type#Max Production#House[Optional Staff Only]";

    @Override
    public String getSyntax() {
        return syntax;
    }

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

        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);
        mekwars.server.campaign.SHouse house = player.getMyHouse();
        String crit = command.nextToken();
        int weight = Integer.parseInt(command.nextToken());
        int type = Integer.parseInt(command.nextToken());
        int maxProduction = Integer.parseInt(command.nextToken());

        if (CampaignMain.campaignMain.getServer().isModerator(Username) && command.hasMoreElements()) {
            house = CampaignMain.campaignMain.getHouseFromPartialString(command.nextToken(), Username);
        }

        if (crit.equalsIgnoreCase("all")) {
            house.getComponentConverter().clear();
            ComponentToCritsConverter converter = new ComponentToCritsConverter();
            converter.setComponentUsedType(type);
            converter.setComponentUsedWeight(weight);
            converter.setMinCritLevel(maxProduction);
            house.getComponentConverter().put(converter.getCritName(), converter);
        } else {
            house.getComponentConverter().remove("All");
            ComponentToCritsConverter converter = new ComponentToCritsConverter();
            converter.setCritName(crit);
            converter.setComponentUsedType(type);
            converter.setComponentUsedWeight(weight);
            converter.setMinCritLevel(maxProduction);
            house.getComponentConverter().put(converter.getCritName(), converter);
        }

        CampaignMain.campaignMain.doSendHouseMail(house,
              "NOTE",
              player.getName() +
                    " has set components to crit conversion for " +
                    crit +
                    " for " +
                    mekwars.server.campaign.SUnit.getWeightClassDesc(weight) +
                    "/" +
                    mekwars.server.campaign.SUnit.getTypeClassDesc(type) +
                    " to a max of " +
                    maxProduction +
                    "  crits.");
    }

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }
}
