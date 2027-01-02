/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

import java.util.Locale;
import java.util.StringTokenizer;

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.contracts.Contracts;
import mekwars.server.campaign.months.CampaignMonths;

/** What a player does with their contract: {@code /c contract#[offer/sign/status/endmonth/break]} */
public class ContractCommand implements Command {
    private static final String CONFIRM = "CONFIRM";

    private int accessLevel = 0;

    @Override
    public void process(StringTokenizer command, String userName) {
        CampaignMain campaign = CampaignMain.campaignMain;
        int userLevel = campaign.getServer().getUserLevel(userName);
        if (userLevel < accessLevel) {
            Answers.send(userName, "repairShop.noAccess", userLevel, accessLevel);
            return;
        }
        SPlayer player = campaign.getPlayer(userName);
        String action = command.hasMoreTokens() ? command.nextToken().trim().toLowerCase(Locale.ROOT) : "status";
        switch (action) {
            case "offer" -> Contracts.offer(player);
            case "sign" -> Contracts.sign(player);
            case "status" -> Contracts.describe(player);
            case "endmonth" -> CampaignMonths.endEarly(player);
            case "break" -> Contracts.breakContract(player,
                  command.hasMoreTokens() && CONFIRM.equalsIgnoreCase(command.nextToken().trim()));
            default -> campaign.toUser(Contracts.getText("syntax"), userName, true);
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
        return "offer/sign/status/endmonth/break";
    }
}
