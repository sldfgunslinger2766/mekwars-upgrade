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

package mekwars.server.campaign.commands.admin;


import mekwars.server.campaign.CampaignMain;

/**
 * Sets the multiplier for reward points between two factions.
 */
public class SetFactionToFactionRewardPointMultiplierCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Faction Name#Faction Name#Multipler";

    @Override
    public String getSyntax() {return syntax;}

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        //access level check
        int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
        if (userLevel < getExecutionLevel()) {
            CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                   userLevel +
                                                   ". Required: " +
                                                   accessLevel +
                                                   ".", Username, true);
            return;
        }

        mekwars.server.campaign.SHouse faction1 = null;
        mekwars.server.campaign.SHouse faction2 = null;
        double multiplier = 0.0;
        try {
            faction1 = CampaignMain.campaignMain.getHouseFromPartialString(command.nextToken(), Username);
            faction2 = CampaignMain.campaignMain.getHouseFromPartialString(command.nextToken(), Username);
            multiplier = Double.parseDouble(command.nextToken());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("Improper command. Try: /c SetFactionToFactionRewardPointMultiplier#" +
                                                   syntax, Username, true);
            return;
        }

        if (faction1 == null || faction2 == null) {
            return;
        }

        String rewardMultiplier = faction1.getName() + "To" + faction2.getName() + "RewardPointMultiplier";

        CampaignMain.campaignMain.getConfig().setProperty(rewardMultiplier, Double.toString(multiplier));

        CampaignMain.campaignMain.toUser("You set the " +
                                               CampaignMain.campaignMain.getConfig("RPShortName") +
                                               " multipler for " +
                                               faction1.getName() +
                                               " to " +
                                               faction2.getName() +
                                               " to " +
                                               multiplier, Username, true);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username +
                    " has set " +
                    CampaignMain.campaignMain.getConfig("RPShortName") +
                    " multipler for " +
                    faction1.getName() +
                    " to " +
                    faction2.getName() +
                    " to " +
                    multiplier);

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
