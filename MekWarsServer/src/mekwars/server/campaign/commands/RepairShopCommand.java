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

package mekwars.server.campaign.commands;

import java.util.StringTokenizer;

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.RepairShop;
import mekwars.server.campaign.RepairShop.Service;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;

/**
 * Repairs or rearms a unit in the {@link RepairShop}. Without a price, the player is only told what it costs.
 */
public class RepairShopCommand implements Command {
    private int accessLevel = 0;

    @Override
    public void process(StringTokenizer command, String userName) {
        CampaignMain campaign = CampaignMain.campaignMain;
        int userLevel = campaign.getServer().getUserLevel(userName);
        if (userLevel < accessLevel) {
            Answers.send(userName, "repairShop.noAccess", userLevel, accessLevel);
            return;
        }

        Service service;
        int unitId;
        int highestPrice;
        try {
            service = Service.find(command.nextToken().trim());
            unitId = Integer.parseInt(command.nextToken().trim());
            highestPrice = command.hasMoreTokens() ? Integer.parseInt(command.nextToken().trim()) : -1;
        } catch (RuntimeException ex) {
            Answers.send(userName, "repairShop.syntax", getSyntax());
            return;
        }

        SPlayer player = campaign.getPlayer(userName);
        SUnit unit = Answers.findUnit(player, unitId, userName);
        if ((unit != null) && !Answers.refuseMissingFile(unit, userName)) {
            RepairShop.order(player, unit, service, highestPrice);
        }
    }

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int level) {
        accessLevel = level;
    }

    @Override
    public String getSyntax() {
        return "repair, armor or rearm#Unit ID#Highest price";
    }
}
