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

/**
 * Lists the planets on which a faction has influence. With {@code own}, these are only the planets that it owns; with a
 * second faction, only those on which that faction has influence too.
 */
public class ISStatusCommand implements Command {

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

        if (command.hasMoreElements()) {
            String HouseString = (String) command.nextElement();
            //Check if the factionname was only partial and complete it..
            mekwars.server.campaign.SHouse theone = CampaignMain.campaignMain.getHouseFromPartialString(HouseString,
                  Username);
            if (theone == null) {return;}
            if (command.hasMoreElements()) {
                String next = command.nextToken();
                boolean owner = false;
                if (next.equalsIgnoreCase("own")) {
                    owner = true;
                    if (command.hasMoreElements()) {next = command.nextToken();}
                }

                doShowISStatus(Username, theone.getName(), next, owner);
            } else {doShowISStatus(Username, theone.getName(), "null", false);}
        }
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}

    public void doShowISStatus(String User, String h, String h2, boolean onlyOwner) {
        String result = "<h2>Universe Status";
        java.util.TreeSet<mekwars.server.campaign.SPlanet> Sorted = new java.util.TreeSet<mekwars.server.campaign.SPlanet>(new PlanetNameComparator());
        int hID = CampaignMain.campaignMain.getData().getHouseByName(h).getId();
        int hID2 = -1;
        if (CampaignMain.campaignMain.getData().getHouseByName(h2) != null) {
            hID2 = CampaignMain.campaignMain.getData().getHouseByName(h2).getId();
        }

        if (h != null) {
            result += " for Faction " + h;
            if (onlyOwner) {result += " (only planets owned are shown)";}
            if (hID2 != -1) {result += " and Faction " + h2;}
        }
        result += ":</h2>";
        java.util.Iterator<Planet> e = CampaignMain.campaignMain.getData().getAllPlanets().iterator();
        while (e.hasNext()) {
            mekwars.server.campaign.SPlanet p = (mekwars.server.campaign.SPlanet) e.next();
            if (p.isConnector()) {
                continue;
            }
            boolean show = false;
            if (h != null) {
                if (onlyOwner) {
                    if (p.getOwner() != null) {
                        if (hID2 != -1
                                  && p.getOwner().getName().equals(h)
                                  && p.getInfluence().getInfluence(hID2) > 0) {show = true;} else if (p.getOwner()
                                                                                                            .getName()
                                                                                                            .equals(h)) {
                            show = true;
                        }
                    }
                } else if (hID2 != -1) {
                    if (p.getInfluence().getInfluence(hID2) > 0
                              && p.getInfluence().getInfluence(hID) > 0) {show = true;}
                } else {
                    if (p.getInfluence().getInfluence(hID) > 0) {show = true;}
                }
            } else {show = true;}

            if (show) {Sorted.add(p);}
        }

        java.util.Iterator<mekwars.server.campaign.SPlanet> it = Sorted.iterator();
        while (it.hasNext()) {
            result += it.next().getSmallStatus(true);
        }
        CampaignMain.campaignMain.toUser("SM|" + result, User, false);
    }

}
