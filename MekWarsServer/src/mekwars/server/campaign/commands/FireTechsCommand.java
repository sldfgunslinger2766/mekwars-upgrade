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
 * Original Author - Nathan Morris (urgru // nathan.morris@gmail.com)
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


import mekwars.common.util.UnitUtils;
import mekwars.server.campaign.CampaignMain;

/**
 * Dismisses technicians.
 */
public class FireTechsCommand implements Command {

    int accessLevel = 0;
    String syntax = "Syntax: /firetechs numberOfTech#techType";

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

        if (CampaignMain.campaignMain.isUsingAdvanceRepair()) {
            fireAdvanceTechs(command, Username);
            return;
        }

        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);

        //use /c firetech#numbertofire
        int numtofire = 1;//default to 1

        try {
            numtofire = Integer.parseInt(command.nextToken());
        }//end try
        catch (NumberFormatException ex) {
            CampaignMain.campaignMain.toUser(
                  "AM:Couldn't tell how many techs to fire. Check your input. It should be something like this: /c firetechs#3",
                  Username,
                  true);
            return;
        }//end catch

        if (numtofire < 1) {
            CampaignMain.campaignMain.toUser("AM:The number of technicians must be positive.", Username, true);
            return;
        }

        //Check to see if the player is firing too many technicians
        if (p.getTechnicians() < numtofire) {
            CampaignMain.campaignMain.toUser("AM:You tried to fire " +
                                                   numtofire +
                                                   " technicians, but you only have " +
                                                   p.getTechnicians() +
                                                   " independent techs " +
                                                   "on your payroll. The rest were assigned to your force by your faction and can't be dismissed.",
                  Username,
                  true);
            return;
        }

        //Check to see if the player is fighting. Engaged players can't fire techs.
        if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_FIGHTING) {
            CampaignMain.campaignMain.toUser(
                  "AM:You may not fire technicians while you are engaged! Wait until your units are out of battle and fully repaired!",
                  Username,
                  true);
            return;
        }//end if(fighting)

        //dont want a unit being marked unmaintained while its in an active army, so only let reserve players fire techs
        if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            CampaignMain.campaignMain.toUser(
                  "AM:You may not fire technicians while you are active! Withdraw from the front lines " +
                        "before reducing your support levels!",
                  Username,
                  true);
            return;
        }//end if(active)

        /*
         * Passed all the returns, so do the fire.
         *
         * Might need to add some kind of severance pay for people who are wealthy and
         * firing techs. I have visions of people using unmaintained units to get free
         * shadowhawk scraps. *ponder* Perhaps a fine applied to people who have techs
         * and just unmaintain units, so they have ot at least fire and rehire? (at which
         * point scrapping may very well be cheaper than re-hiring).
         */
        p.addTechnicians(-numtofire);

        if (numtofire == 1) {
            CampaignMain.campaignMain.toUser("AM:You fire 1 technician.", Username, true);
        } else {CampaignMain.campaignMain.toUser("AM:You fired " + numtofire + " technicians.", Username, true);}

        if (p.getFreeBays() < 0) {
            int numUnmaintained = p.setRandomUnmaintained();
            String toSend = "There are no longer enough technicians to maintain all of your equipment. ";
            if (numUnmaintained == 1) {toSend += " 1 unit was pulled from the active rotation (A unit is";} else {
                toSend += numUnmaintained +
                                " units were pulled from the active rotation (" +
                                numUnmaintained +
                                " units are ";
            }
            toSend += " now unmaintained! Check your status!)";

            CampaignMain.campaignMain.toUser(toSend, Username, true);
        }//end if(firing creates negative support)

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}

    private void fireAdvanceTechs(java.util.StringTokenizer command, String Username) {
        int numberOfTechs = 0;
        int techType = 0;
        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);

        if (command.hasMoreElements()) {
            numberOfTechs = Integer.parseInt(command.nextToken());
        } else {
            CampaignMain.campaignMain.toUser("AM: " + getSyntax(), Username, true);
            return;
        }
        if (command.hasMoreElements()) {
            techType = UnitUtils.TECH_GREEN;
        } else {
            CampaignMain.campaignMain.toUser("AM: " + getSyntax(), Username, true);
            return;
        }

        techType = Integer.parseInt(command.nextToken());

        if (numberOfTechs < 1) {
            CampaignMain.campaignMain.toUser("AM:The number of technicians must be positive.", Username, true);
            return;
        }

        if ((techType < UnitUtils.TECH_GREEN) || (techType > UnitUtils.TECH_ELITE)) {
            CampaignMain.campaignMain.toUser("AM: " + getSyntax(), Username, true);
            return;
        }

        int totalTechsToFire = player.getTotalTechs().elementAt(techType);
        int availableTechsToFire = player.getAvailableTechs().elementAt(techType);

        if (totalTechsToFire < numberOfTechs) {
            CampaignMain.campaignMain.toUser("AM:You do not have enough " +
                                                   UnitUtils.techDescription(techType) +
                                                   " techs to fire! You only have " +
                                                   totalTechsToFire +
                                                   ".", Username, true);
            return;
        }

        if (availableTechsToFire < numberOfTechs) {
            CampaignMain.campaignMain.toUser(
                  "AM:While you do have enough techs to fire some of them are currently working and you must wait for them to finish before you can fire them.",
                  Username,
                  true);
            return;
        }

        player.addAvailableTechs(techType, -numberOfTechs);
        player.addTotalTechs(techType, -numberOfTechs);

        if (numberOfTechs == 1) {
            CampaignMain.campaignMain.toUser("AM:You have fired a " +
                                                   UnitUtils.techDescription(techType) +
                                                   " tech.", Username, true);
        } else {
            CampaignMain.campaignMain.toUser("AM:You have fired " +
                                                   numberOfTechs +
                                                   " " +
                                                   UnitUtils.techDescription(techType) +
                                                   " techs.", Username, true);
        }

    }//end fireAdvanceTechs

}//end FireTechsCommand()
