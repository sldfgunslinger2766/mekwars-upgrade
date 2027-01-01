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

package mekwars.server.campaign.commands.mod;

import java.text.MessageFormat;
import java.util.ResourceBundle;
import java.util.StringTokenizer;

import mekwars.common.chaos.ChaosRules;
import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.commands.Command;

/** Gives a player support points, or takes them away with a negative number. */
public class GrantSupportPointsCommand implements Command {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.commands.mod.GrantSupportPointsCommand");

    private int accessLevel = IAuthenticator.MODERATOR;

    @Override
    public void process(StringTokenizer command, String userName) {
        CampaignMain campaign = CampaignMain.campaignMain;
        int userLevel = campaign.getServer().getUserLevel(userName);
        if (userLevel < accessLevel) {
            tell(userName, "noAccess", userLevel, accessLevel);
            return;
        }
        if (!new ChaosRules(campaign::getConfig).getParts().usesSupportPoints()) {
            tell(userName, "notUsed");
            return;
        }

        String playerName;
        int amount;
        try {
            playerName = command.nextToken();
            amount = Integer.parseInt(command.nextToken().trim());
        } catch (RuntimeException ex) {
            tell(userName, "syntax", getSyntax());
            return;
        }
        SPlayer player = campaign.getPlayer(playerName);
        if (player == null) {
            tell(userName, "unknownPlayer", playerName);
            return;
        }

        int given = player.addSupportPoints(amount);
        tell(player.getName(), "received", given, userName, player.getSupportPoints());
        tell(userName, "granted", given, player.getName(), player.getSupportPoints());
        campaign.doSendModMail("NOTE", MessageFormat.format(MESSAGES.getString("note"), userName, given,
              player.getName()));
    }

    private static void tell(String userName, String key, Object... arguments) {
        CampaignMain.campaignMain.toUser("AM:" + MessageFormat.format(MESSAGES.getString(key), arguments), userName, true);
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
        return "Player Name#Amount";
    }
}
