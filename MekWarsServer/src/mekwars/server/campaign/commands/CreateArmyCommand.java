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


import mekwars.server.campaign.CampaignMain;

/**
 * Creates a new army without units.
 */
public class CreateArmyCommand implements Command {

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

        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
        int maxlances = CampaignMain.campaignMain.getIntegerConfig("MaxLancesPerPlayer");

        if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            CampaignMain.campaignMain.toUser("AM:You may not create new armies while on active duty.",
                  Username,
                  true);
            return;
        }

        if (p.getArmies().size() >= maxlances) {
            CampaignMain.campaignMain.toUser("AM:You have reached the max number of allowable armies (" +
                                                   maxlances +
                                                   ").", Username, true);
            return;
        }

        /*
         * Determine the lowest free army id by searching upwards until
         * no army with a matching ID is found in the player's list. This
         * involves hideous nested loops, but works well.
         */
        p.getArmies().trimToSize();
        int i = 0;
        boolean free = false;
        while (!free) {
            free = true;
            for (int j = 0; j < p.getArmies().size(); j++) {
                if (p.getArmies().elementAt(j).getID() == i) {
                    free = false;
                    i++;
                }
            }
        }

        //make the new army, and set misc. data
        mekwars.server.campaign.SArmy newArmy = new mekwars.server.campaign.SArmy(i, p.getName());

        //check for all standard illegal name chars
        if (command.hasMoreElements()) {

            String name = (String) command.nextElement();
            boolean illegalName = false;

            if (name.length() > 50) {name = name.substring(0, 50);}

            if (name.indexOf("%") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name (% forbidden).", Username, true);
                illegalName = true;
            } else if (name.indexOf("~") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name (~ forbidden).", Username, true);
                illegalName = true;
            } else if (name.indexOf("$") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name ($ forbidden).", Username, true);
                illegalName = true;
            } else if (name.indexOf("|") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name (| forbidden).", Username, true);
                illegalName = true;
            } else if (name.indexOf("!") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name (! forbidden).", Username, true);
                illegalName = true;
            } else if (name.indexOf("*") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name (* forbidden).", Username, true);
                illegalName = true;
            } else if (name.indexOf("#") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name (# forbidden).", Username, true);
                illegalName = true;
            } else if (name.indexOf(">") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name (> forbidden).", Username, true);
                illegalName = true;
            } else if (name.indexOf("<") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name (< forbidden).", Username, true);
                illegalName = true;
            } else if (name.indexOf("@") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name (@ forbidden).", Username, true);
                illegalName = true;
            } else if (name.indexOf("&") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name (& forbidden).", Username, true);
                illegalName = true;
            } else if (name.indexOf("^") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name (^ forbidden).", Username, true);
                illegalName = true;
            } else if (name.indexOf("+") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name (+ forbidden).", Username, true);
                illegalName = true;
            } else if (name.indexOf("=") != -1) {
                CampaignMain.campaignMain.toUser("AM:Illegal army name (= forbidden).", Username, true);
                illegalName = true;
            }

            if (!illegalName) {newArmy.setName(name);}
        }

        //player is making a new army. set the default limiters.
        newArmy.setUpperLimiter(CampaignMain.campaignMain.getIntegerConfig("DefaultUpperLimit"));
        newArmy.setLowerLimiter(CampaignMain.campaignMain.getIntegerConfig("DefaultLowerLimit"));

        //add the army to the player's list
        if (p.getArmies().size() < newArmy.getID()) {p.getArmies().add(newArmy);} else {
            p.getArmies().add(newArmy.getID(), newArmy);
        }


        p.setSave();
        //send relevant data to client
        CampaignMain.campaignMain.toUser("PL|SAD|" + p.getArmy(i).toClientText("%"), Username, false);
        CampaignMain.campaignMain.toUser("AM:Created a new Army (#" + p.getArmy(i).getID() + ").",
              Username,
              true);

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}//end CreateArmyCommand
