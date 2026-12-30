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
 * MekWars - Copyright (C) 2006
 *
 * Original author - coelocanth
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

import mekwars.common.House;
import mekwars.common.Planet;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.util.HouseRankingHelpContainer;
import mekwars.server.campaign.util.Statistics;

/**
 * Calculates the ranking of the factions again, by comparing their present influence with the original owners of the
 * planets.
 */
public class AdminCalculateHouseRankingsCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "";

    @Override
    public String getSyntax() {return syntax;}

    //calculate faction rankings by comparing with original owner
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

        //do the calculations...
        java.util.HashMap<Integer, Integer> original = new java.util.HashMap<Integer, Integer>();
        java.util.HashMap<Integer, Integer> current = new java.util.HashMap<Integer, Integer>();
        for (House h : CampaignMain.campaignMain.getData().getAllHouses()) {
            original.put(h.getId(), 0);
            current.put(h.getId(), 0);
        }
        java.util.Collection<Planet> planets = CampaignMain.campaignMain.getData().getAllPlanets();
        for (Planet planet : planets) {
            int originalHouseId = CampaignMain.campaignMain.getData()
                                        .getHouseByName(planet.getOriginalOwner())
                                        .getId();
            original.put(originalHouseId, original.get(originalHouseId) + 100);
            for (House h : planet.getInfluence().getHouses()) {
                current.put(h.getId(), current.get(h.getId()) + planet.getInfluence().getInfluence(h.getId()));
            }
        }

        java.util.TreeSet<HouseRankingHelpContainer> s = CampaignMain.campaignMain.getHouseRanking();
        for (HouseRankingHelpContainer h : s) {
            h.getHouse().setInitialHouseRanking(original.get(h.getHouse().getId()));
            h.setAmount(current.get(h.getHouse().getId()));
        }

        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has recalculated the faction rankings");
        CampaignMain.campaignMain.toUser("You have recalculated the faction rankings", Username, true);

        String result = "SM|" + Statistics.getReadableHouseRanking(true);
        CampaignMain.campaignMain.toUser(result, Username, false);
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
