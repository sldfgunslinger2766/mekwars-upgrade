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
 * Asks for a promotion to a subfaction. If the player qualifies, the leaders of the faction get a message with a link
 * that grants it.
 */
public class RequestSubFactionPromotionCommand implements Command {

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

        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);
        mekwars.server.campaign.SHouse faction = player.getMyHouse();
        String subFactionName;
        SubFaction subFaction = null;

        try {
            subFactionName = command.nextToken();
            subFaction = faction.getSubFactionList().get(subFactionName);
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("AM:Invalid Syntax: /RequestSubFactionPromotion subFactionname",
                  Username);
            return;
        }

        if (subFaction == null) {
            CampaignMain.campaignMain.toUser("AM:That SubFaction does not exist for faction " +
                                                   faction.getName() +
                                                   ".", Username);
            return;
        }

        int minELO = Integer.parseInt(subFaction.getConfig("MinELO"));
        int minEXP = Integer.parseInt(subFaction.getConfig("MinExp"));

        if (player.getExperience() < minEXP || player.getRating() < minELO) {
            CampaignMain.campaignMain.toUser("AM:Sorry but you are not skilled enough to join that SubFaction.",
                  Username);
            return;
        }

        if (player.getSubFactionAccess() > Integer.parseInt(subFaction.getConfig("AccessLevel"))) {
            CampaignMain.campaignMain.toUser("AM:Sorry but you cannot demote yourself", Username);
            return;
        }

        if (!player.canBePromoted()) {
            CampaignMain.campaignMain.toUser("AM:Sorry but you've already been premoted once within a " +
                                                   player.getMyHouse().getIntegerConfig("daysbetweenpromotions") +
                                                   " day period.", Username);
            return;
        }

        if (CampaignMain.campaignMain.getBooleanConfig("autoPromoteSubFaction")) {
            player.setSubFaction(subFactionName);
            CampaignMain.campaignMain.toUser("PL|SSN|" + subFactionName, Username, false);
            CampaignMain.campaignMain.toUser("HS|CA|0", player.getName(), false);//clear old data
            CampaignMain.campaignMain.toUser(player.getMyHouse().getCompleteStatus(), player.getName(), false);

            CampaignMain.campaignMain.toUser("AM:Congratulations you have been promoted to SubFaction " +
                                                   subFactionName +
                                                   ".", Username);
            CampaignMain.campaignMain.doSendHouseMail(player.getMyHouse(),
                  "NOTE",
                  player.getName() + " has been promoted to subfaction " + subFactionName + "!");
        } else {
            CampaignMain.campaignMain.toUser(
                  "AM:Your request for a promotion has been noted. Someone will be in touch.",
                  Username);
            String msg = Username +
                               " has requested for a promtion to subfaction " +
                               subFactionName +
                               " <a href=\"MEKWARS/c promoteplayer#" +
                               Username +
                               "#" +
                               subFactionName +
                               "\">Click here to promote.</a>";
            faction.sendMessageToHouseLeaders(msg);
            CampaignMain.campaignMain.doSendModMail("NOTE", msg);

        }

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}//end RequestSubFactionPromotionCommand class
