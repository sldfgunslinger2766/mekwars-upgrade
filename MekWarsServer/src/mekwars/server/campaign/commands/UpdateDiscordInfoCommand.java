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

import mekwars.common.util.StringUtils;
import mekwars.server.campaign.CampaignMain;

/**
 * Stores the player's Discord ID. It needs the setting {@code Enable_BotPlayerInfo}.
 */
public class UpdateDiscordInfoCommand implements Command {
    int accessLevel = 1;
    String syntax = "updatediscordinfo id";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {
        //access level checks
        int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);

        if (userLevel < getExecutionLevel()) {
            CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                   userLevel +
                                                   ". Required: " +
                                                   accessLevel +
                                                   ".", Username, true);
            return;
        }

        if (!Boolean.parseBoolean(CampaignMain.campaignMain.getConfig("Enable_BotPlayerInfo"))) {
            CampaignMain.campaignMain.toUser("AM:This command is disabled on this server.", Username, true);
            return;
        }

        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);

        player.toSelf("AM:Discord ID currently set to: " + player.getDiscordID());

        String discordName = command.hasMoreTokens() ? command.nextToken().trim() : "";
        // only old names have a number, and zeros at its beginning are part of it
        String number = command.hasMoreTokens() ? ("#" + command.nextToken().trim()) : "";
        if (!isAllowedName(discordName) || !number.matches("(#\\d{4})?")) {
            Answers.send(Username, "discord.syntax");
            return;
        }
        player.setDiscordID(discordName + number);
        player.toSelf("AM:Discord ID set to " + player.getDiscordID());
    }

    /** The name is saved between separators and shown in HTML. */
    private static boolean isAllowedName(String name) {
        boolean hasBrackets = (name.indexOf('<') != -1) || (name.indexOf('>') != -1);
        return !name.isEmpty() && !hasBrackets && StringUtils.hasBadChars(name).isEmpty();
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
