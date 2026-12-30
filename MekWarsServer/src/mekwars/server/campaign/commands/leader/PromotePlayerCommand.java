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

import mekwars.common.SubFaction;
import mekwars.server.campaign.CampaignMain;

/**
 * Lets a leader move a player of the same faction to a higher subfaction.
 */
public class PromotePlayerCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = CampaignMain.campaignMain.getIntegerConfig("factionLeaderLevel");
    String syntax = "";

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

        // person doing the premoting
        mekwars.server.campaign.SPlayer leader = CampaignMain.campaignMain.getPlayer(Username);
        // Person being promoted
        mekwars.server.campaign.SPlayer grunt = null;
        String subFactionName;
        SubFaction subFaction = null;
        boolean isMod = CampaignMain.campaignMain.getServer().isModerator(Username);

        try {
            grunt = CampaignMain.campaignMain.getPlayer(command.nextToken());
            subFactionName = command.nextToken();
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("AM:Invalid Syntax: /promoteplayer Player#NewSubFactionName",
                  Username);
            return;
        }

        if (grunt == null) {
            CampaignMain.campaignMain.toUser("AM:Unknown Player", Username);
            return;
        }

        if (!grunt.canBePromoted() && !isMod) {
            CampaignMain.campaignMain.toUser("AM:" + grunt.getName() + " cannot be promoted at this time.",
                  Username);
            return;
        }

        if (!grunt.getMyHouse().getName().equalsIgnoreCase(leader.getMyHouse().getName()) &&
                  !CampaignMain.campaignMain.getServer().isModerator(Username)) {
            CampaignMain.campaignMain.toUser("AM:You can only promote players that within your same faction!",
                  Username);
            return;
        }
        subFaction = grunt.getMyHouse().getSubFactionList().get(subFactionName);

        if (subFaction == null) {
            CampaignMain.campaignMain.toUser("AM:That SubFaction does not exist for faction " +
                                                   grunt.getMyHouse().getName() +
                                                   ".", Username);
            return;
        }

        int minELO = Integer.parseInt(subFaction.getConfig("MinELO"));
        int minEXP = Integer.parseInt(subFaction.getConfig("MinExp"));

        if (grunt.getSubFactionAccess() > Integer.parseInt(subFaction.getConfig("AccessLevel"))) {
            CampaignMain.campaignMain.toUser("AM:You cannot promote " +
                                                   grunt.getName() +
                                                   " to a subfaction with a lower access level, try demoting.",
                  Username);
            return;
        }

        if (grunt.getExperience() < minEXP || grunt.getRating() < minELO) {
            CampaignMain.campaignMain.toUser("AM:Sorry but " +
                                                   grunt.getName() +
                                                   " is not skilled enough to join that SubFaction.", Username);
            return;
        }

        grunt.setSubFaction(subFactionName);
        CampaignMain.campaignMain.toUser("PL|SSN|" + subFactionName, grunt.getName(), false);
        CampaignMain.campaignMain.doSendToAllOnlinePlayers("PI|FT|" +
                                                                 grunt.getName() +
                                                                 "|" +
                                                                 grunt.getFluffText(), false);
        CampaignMain.campaignMain.doSendToAllOnlinePlayers("PI|SSN|" + grunt.getName() + "|" + subFactionName,
              false);
        CampaignMain.campaignMain.toUser("HS|CA|0", grunt.getName(), false);// clear old data
        CampaignMain.campaignMain.toUser(grunt.getMyHouse().getCompleteStatus(), grunt.getName(), false);
        for (mekwars.server.campaign.SArmy army : grunt.getArmies()) {
            CampaignMain.campaignMain.getOpsManager().checkOperations(army, true);
        }
        CampaignMain.campaignMain.toUser("AM:Congratulations you have been promoted to SubFaction " +
                                               subFactionName +
                                               ".", grunt.getName());
        CampaignMain.campaignMain.doSendHouseMail(grunt.getMyHouse(),
              "NOTE",
              grunt.getName() + " has been promoted to subfaction " + subFactionName + " by " + leader.getName() + "!");

        CampaignMain.campaignMain.toUser("AM:You've promoted " +
                                               grunt.getName() +
                                               " to SubFaction " +
                                               subFactionName +
                                               ".", Username);

        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " promoted " + grunt.getName() + " to SubFaction " + subFactionName + ".");

    }

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }
}// end RequestSubFactionPromotionCommand class
