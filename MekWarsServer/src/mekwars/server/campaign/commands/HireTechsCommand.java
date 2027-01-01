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
 * Original Author - Nathan Morris (urgru)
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


import mekwars.common.util.StringUtils;
import mekwars.common.util.UnitUtils;
import mekwars.server.campaign.CampaignMain;

/**
 * Hires technicians, who maintain units or, on servers with advanced repairs, repair them.
 */
public class HireTechsCommand implements Command {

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

        if (CampaignMain.campaignMain.isUsingAdvanceRepair()) {
            hireAdvanceTechs(command, Username);
            return;
        }


        //use /c hiretech#numbertohire
        int numtohire = 1;//default to 1 if no number present
        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);

        int techCost = 0;//default cost

        //don't let SOL players hire techs
        if (p.getMyHouse().isNewbieHouse()) {
            CampaignMain.campaignMain.toUser(
                  "AM:You are in a training faction, and may not hire techs until you join a normal faction.",
                  Username,
                  true);
            return;
        }

        try {
            numtohire = Integer.parseInt(command.nextToken());
        } catch (NumberFormatException ex) {
            CampaignMain.campaignMain.toUser(
                  "AM:Hire command failed. Check your input. It should be something like this: /c hiretechs#3",
                  Username,
                  true);
            return;
        }//end catch

        if (numtohire < 1) {
            CampaignMain.campaignMain.toUser("AM:The number of technicians must be positive.", Username, true);
            return;
        }

        //get cost per tech, after XP adjustment
        techCost = p.getTechHiringFee();

        //get the total cost to hire these techs (cost for each * number to hire)
        techCost = Math.clamp((long) techCost * numtohire, 0, Integer.MAX_VALUE);

        //send a message is the techs
        if (techCost > p.getMoney()) {
            CampaignMain.campaignMain.toUser("AM:Hiring " +
                                                   numtohire +
                                                   " techs will cost you " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         false,
                                                         techCost) +
                                                   ". You only have " +
                                                   p.getMoney() +
                                                   " " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         false,
                                                         p.getMoney()) +
                                                   ".", Username, true);
            return;
        }//end if(player doenst have enough money)


        int maxTechs = Integer.parseInt(p.getMyHouse().getConfig("MaxTechsToHire"));
        if (maxTechs != -1 && (numtohire > maxTechs - p.getTechnicians())) {
            CampaignMain.campaignMain.toUser("AM:Sorry but the max number of technicians you can hire is " +
                                                   maxTechs +
                                                   ".", Username, true);
            return;
        }


        //passed all of the return scenarios, so add the technicians
        p.addTechnicians(numtohire);
        // had to do it grammer bad! Torren
        if (numtohire == 1) {
            CampaignMain.campaignMain.toUser("AM:You've hired a technician! (-" +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         false,
                                                         techCost) +
                                                   ")", Username, true);
        } else {
            CampaignMain.campaignMain.toUser("AM:You've hired " +
                                                   numtohire +
                                                   " technicians! (-" +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         false,
                                                         techCost) +
                                                   ")", Username, true);
        }
        p.addMoney(-techCost); //Forgot to deduct the cost of Techs Torren.
    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}

    private void hireAdvanceTechs(java.util.StringTokenizer command, String Username) {

        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);
        mekwars.server.campaign.SHouse house = player.getMyHouse();

        int numberToHire = Integer.parseInt(command.nextToken());
        int techType = UnitUtils.TECH_GREEN;

        int maxLevelTechHire = UnitUtils.TECH_REG;

        if (!Boolean.parseBoolean(house.getConfig("AllowRegTechsToBeHired"))) {maxLevelTechHire = UnitUtils.TECH_GREEN;}

        if (command.hasMoreElements()) {techType = Integer.parseInt(command.nextToken());}

        if (numberToHire < 1) {
            CampaignMain.campaignMain.toUser("AM:The number of technicians must be positive.", Username, true);
            return;
        }

        if ((techType < UnitUtils.TECH_GREEN) || (techType > maxLevelTechHire)) {
            CampaignMain.campaignMain.toUser("AM:Sorry there are no techs of that skill level on the market.",
                  Username,
                  true);
            return;
        }

        int hireCost = Integer.parseInt(house.getConfig(UnitUtils.techConfigName(techType) + "TechHireCost"));

        hireCost = Math.clamp((long) hireCost * numberToHire, 0, Integer.MAX_VALUE);

        if (player.getMoney() < hireCost) {
            CampaignMain.campaignMain.toUser("AM:Hiring " +
                                                   numberToHire +
                                                   " " +
                                                   UnitUtils.techDescription(techType) +
                                                   " techs will cost you " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         false,
                                                         hireCost) +
                                                   ". You only have " +
                                                   player.getMoney() +
                                                   " " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         false,
                                                         player.getMoney()) +
                                                   ".", Username, true);
            return;
        }

        //passed all of the return scenarios, so add the technicians
        player.addTotalTechs(techType, numberToHire);
        player.addAvailableTechs(techType, numberToHire);
        player.addMoney(-hireCost);

        if (numberToHire == 1) {
            CampaignMain.campaignMain.toUser("AM:You've hired " +
                                                   StringUtils.aOrAn(UnitUtils.techDescription(techType), true) +
                                                   " technician! (-" +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         false,
                                                         hireCost) +
                                                   ")", Username, true);
        } else {
            CampaignMain.campaignMain.toUser("AM:You've hired " +
                                                   numberToHire +
                                                   " " +
                                                   UnitUtils.techDescription(techType) +
                                                   " technicians! (-" +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         false,
                                                         hireCost) +
                                                   ")", Username, true);
        }


    }//end hireAdvanceTech

}//end HireTechsCommand()
