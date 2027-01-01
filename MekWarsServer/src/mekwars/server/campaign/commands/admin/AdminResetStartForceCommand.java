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
package mekwars.server.campaign.commands.admin;

import java.text.MessageFormat;
import java.util.ResourceBundle;
import java.util.StringTokenizer;

import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.chaos.StartForce;
import mekwars.server.campaign.commands.Command;

/** Lets a player choose the force for the start of the campaign again. All units and points of the player are lost. */
public class AdminResetStartForceCommand implements Command {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.server.campaign.chaos.StartForce");
    private static final ResourceBundle ANSWERS = ResourceBundle.getBundle("mekwars.server.campaign.commands.messages");

    private int accessLevel = IAuthenticator.ADMIN;

    @Override
    public void process(StringTokenizer command, String userName) {
        CampaignMain campaign = CampaignMain.campaignMain;
        int userLevel = campaign.getServer().getUserLevel(userName);
        if (userLevel < accessLevel) {
            campaign.toUser("AM:" + String.format(ANSWERS.getString("repairShop.noAccess"), userLevel, accessLevel),
                  userName, true);
            return;
        }
        SPlayer player = command.hasMoreTokens() ? campaign.getPlayer(command.nextToken()) : null;
        if (player == null) {
            campaign.toUser("AM:" + String.format(ANSWERS.getString("startForce.syntax"), "adminresetstartforce#" + getSyntax()), userName, true);
            return;
        }
        // units of a running battle must stay
        boolean isFree = (player.getDutyStatus() != SPlayer.STATUS_ACTIVE) && (player.getDutyStatus() != SPlayer.STATUS_FIGHTING);
        if (!StartForce.isEnabled() || !isFree || player.getMyHouse().isNewbieHouse()) {
            campaign.toUser("AM:" + getText("notPossible", player.getName()), userName, true);
            return;
        }
        StartForce.begin(player);
        campaign.toUser("PS|" + player.toClientText(), player.getName(), false);
        StartForce.send(player);
        player.sendSupportPoints();
        campaign.toUser("AM:" + getText("reset", player.getName()), userName, true);
        campaign.toUser("AM:" + getText("resetPlayer", userName), player.getName(), true);
        campaign.doSendModMail("NOTE", getText("reset", player.getName()) + " (" + userName + ")");
    }

    private static String getText(String key, Object... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), arguments);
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
        return "Player Name";
    }
}
