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

package mekwars.server.campaign.commands;

import mekwars.common.SubFaction;
import mekwars.server.campaign.CampaignMain;

/**
 * Lets players choose a subfaction for themselves, once. It needs the setting {@code Self_Promote_Subfaction}.
 */
public class SelfPromoteCommand implements Command {

    int accessLevel = 2;
    String syntax = "/selfpromote SubFactionName";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {
        if (!CampaignMain.campaignMain.getBooleanConfig("Self_Promote_Subfaction")) {
            CampaignMain.campaignMain.toUser("AM: Self Promotion is Disabled " + ".", Username, true);
            return;
        }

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
            //should make it so you can only use this once... i hope (unless you are a mod)
            if (userLevel > getExecutionLevel() && userLevel < 100) {
                CampaignMain.campaignMain.toUser("AM:Access level is too high for this command. Level: " +
                                                       userLevel +
                                                       ". Required: " +
                                                       accessLevel +
                                                       ".", Username, true);
                return;
            }
        }

        mekwars.server.campaign.SPlayer user = CampaignMain.campaignMain.getPlayer(Username);
        String subFactionName;
        SubFaction subFaction = null;

        if (user.getSubFactionAccess() > 0) {
            CampaignMain.campaignMain.toUser("AM:You have already chosen a subfaction.", Username, true);
            return;
        }

        try {
            subFactionName = command.nextToken();
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("AM:Invalid Syntax: /selfpromote SubFactionName", Username);
            return;
        }

        subFaction = user.getMyHouse().getSubFactionList().get(subFactionName);

        if (subFaction == null) {
            CampaignMain.campaignMain.toUser("AM:That SubFaction does not exist for faction " +
                                                   user.getMyHouse().getName() +
                                                   ".", Username);
            return;
        }

        int minELO = Integer.parseInt(subFaction.getConfig("MinELO"));
        int minEXP = Integer.parseInt(subFaction.getConfig("MinExp"));


        if (user.getExperience() < minEXP || user.getRating() < minELO) {
            CampaignMain.campaignMain.toUser("AM:Sorry but " +
                                                   user.getName() +
                                                   " is not skilled enough to join that SubFaction.", Username);
            return;
        }

        user.setSubFaction(subFactionName);
        CampaignMain.campaignMain.toUser("PL|SSN|" + subFactionName, user.getName(), false);
        CampaignMain.campaignMain.doSendToAllOnlinePlayers("PI|FT|" + user.getName() + "|" + user.getFluffText(),
              false);
        CampaignMain.campaignMain.doSendToAllOnlinePlayers("PI|SSN|" + user.getName() + "|" + subFactionName,
              false);
        CampaignMain.campaignMain.toUser("HS|CA|0", user.getName(), false);// clear old data
        CampaignMain.campaignMain.toUser(user.getMyHouse().getCompleteStatus(), user.getName(), false);
        for (mekwars.server.campaign.SArmy army : user.getArmies()) {
            CampaignMain.campaignMain.getOpsManager().checkOperations(army, true);
        }
        CampaignMain.campaignMain.toUser("AM:Congratulations you have been promoted to SubFaction " +
                                               subFactionName +
                                               ".", user.getName());
        CampaignMain.campaignMain.doSendHouseMail(user.getMyHouse(),
              "NOTE",
              user.getName() + " has been promoted to subfaction " + subFactionName + "!");

        CampaignMain.campaignMain.toUser("AM:You've promoted " +
                                               user.getName() +
                                               " to SubFaction " +
                                               subFactionName +
                                               ".", Username);

        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " promoted " + user.getName() + " to SubFaction " + subFactionName + ".");

    }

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
}// end RequestSubFactionPromotionCommand class
