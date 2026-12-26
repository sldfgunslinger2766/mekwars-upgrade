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

/**
 * Lets an attacker fight a bot at once instead of waiting for a player who defends: {@code /c botdefend#attack number}
 */
public class BotDefendCommand implements Command {
    private int accessLevel = 0;

    @Override
    public void process(StringTokenizer command, String userName) {
        int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(userName);
        if (userLevel < accessLevel) {
            CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " + userLevel
                                                   + ". Required: " + accessLevel + ".", userName);
            return;
        }

        int operationId;
        try {
            operationId = Integer.parseInt(command.nextToken());
        } catch (RuntimeException exception) {
            CampaignMain.campaignMain.toUser("AM:Improper format. Try: /c botdefend#" + getSyntax(), userName);
            return;
        }
        CampaignMain.campaignMain.getBotPlayerManager().choose(operationId, userName);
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
        return "attack number";
    }
}
