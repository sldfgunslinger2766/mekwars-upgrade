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
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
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

package mekwars.server.campaign.commands;

import mekwars.common.Planet;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.util.PlanetNameComparator;

//import mekwars.server.campaign.operations.ShortOperation;

//BarukKahzad 20151129 with much copy and paste from HouseCommand.java
/**
 * Finds planets on which one faction has at least a certain share of the influence, and another faction has some too.
 */
public class FindContestedPlanetsCommand implements Command {

    int accessLevel = 0;
    String syntax = "";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        String sret = "";
        String Name1 = "";
        String Name2 = "";
        mekwars.server.campaign.SHouse h1 = null;
        mekwars.server.campaign.SHouse h2 = null;
        int PercentAmount = -1;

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

        try {
            sret = "AM:Could not find attacking faction.<br>...Try /FindCP#AttackingHouse#DefendingHouse#%Owned";
            Name1 = (String) command.nextToken();
            h1 = (mekwars.server.campaign.SHouse) CampaignMain.campaignMain.getData().getHouseByName(Name1);
            if (h1 == null || h1.getId() < 0) {
                CampaignMain.campaignMain.toUser(sret, Username, true);
                return;
            }
            sret = "AM:Could not find defending faction.<br>...Try /FindCP#AttackingHouse#DefendingHouse#%Owned";
            Name2 = (String) command.nextToken();
            h2 = (mekwars.server.campaign.SHouse) CampaignMain.campaignMain.getData().getHouseByName(Name2);
            if (h2 == null || h2.getId() < 0) {
                CampaignMain.campaignMain.toUser(sret, Username, true);
                return;
            }
            sret = "AM:Could not resolve %Owned to a postive integer.<br>...Try /FindCP#AttackingHouse#DefendingHouse#%Owned";
            PercentAmount = Integer.parseInt(command.nextToken());
            if (PercentAmount <= 0) {
                CampaignMain.campaignMain.toUser(sret, Username, true);
                return;
            }

            //cleared breaks. start assembling a status return.
            String s = "<br><b><u>Contested Planet list with minimum " +
                             PercentAmount +
                             "% owned for " +
                             h1.getColoredName() +
                             " attacking " +
                             h2.getColoredName() +
                             ":</u></b><br>";

            //sort out planets owned/fighting on, etc.
            java.util.Vector<mekwars.server.campaign.SPlanet> contestedWorlds = new java.util.Vector<mekwars.server.campaign.SPlanet>(1,
                  1);

            java.util.Iterator<Planet> it = CampaignMain.campaignMain.getData().getAllPlanets().iterator();
            while (it.hasNext()) {
                mekwars.server.campaign.SPlanet p = (mekwars.server.campaign.SPlanet) it.next();
                if (p.getInfluence().getInfluence(h1.getId()) >= 0.01 * PercentAmount * p.getConquestPoints() &&
                          p.getInfluence().getInfluence(h2.getId()) > 0) {
                    //update lists
                    contestedWorlds.add(p);
                }
            }
            //sort planets by alpha, instead of ID
            java.util.Collections.sort(contestedWorlds, new PlanetNameComparator());
            java.util.Iterator<mekwars.server.campaign.SPlanet> i = contestedWorlds.iterator();
            if (!i.hasNext()) {s += " none<br>";}

            while (i.hasNext()) {
                mekwars.server.campaign.SPlanet currPlanet = (mekwars.server.campaign.SPlanet) i.next();
                s += currPlanet.getNameAsColoredLink();
                if (currPlanet.getFactoryCount() > 0) {s += "*";}
                s += "(";
                //show Max cp
                s += currPlanet.getConquestPoints() + ", ";
                //show Attacker and Defender % owned
                s += h1.getColoredAbbreviation(false) +
                           " " +
                           currPlanet.getInfluence().getInfluence(h1.getId()) +
                           "cp, " +
                           h2.getColoredAbbreviation(false) +
                           " " +
                           currPlanet.getInfluence().getInfluence(h2.getId()) +
                           "cp)";
                s += "<br>";
            }
            CampaignMain.campaignMain.toUser("SM|" + s, Username, false);
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser(sret, Username, true);
            return;
        }
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
