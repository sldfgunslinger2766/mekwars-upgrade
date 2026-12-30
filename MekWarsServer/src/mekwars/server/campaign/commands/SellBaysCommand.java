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


import mekwars.server.campaign.CampaignMain;

/**
 * Returns leased bays to the faction, which pays back a part of the deposit. It only exists on servers with advanced
 * repairs.
 */
public class SellBaysCommand implements Command {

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

        if (!CampaignMain.campaignMain.isUsingAdvanceRepair()) {
            return;
        }

        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
        mekwars.server.campaign.SHouse house = p.getMyHouse();

        //use /c firetech#numbertofire
        int numtosell = 1;//default to 1

        try {
            numtosell = Integer.parseInt(command.nextToken());
        }//end try
        catch (NumberFormatException ex) {
            CampaignMain.campaignMain.toUser(
                  "AM:Couldn't tell how many bays to sell. Check your input. It should be something like this: /c sellbays#3",
                  Username,
                  true);
            return;
        }//end catch

        if (numtosell < 1) {
            CampaignMain.campaignMain.toUser("AM:The number of bays must be positive.", Username, true);
            return;
        }

        //Check to see if the player is selling too many bays
        if (p.getBaysOwned() < numtosell) {
            CampaignMain.campaignMain.toUser("AM:You tried to return " +
                                                   numtosell +
                                                   " bays, but you only have " +
                                                   p.getBaysOwned() +
                                                   " bays " +
                                                   ". The rest were assigned to your force by your faction and can't be returned.",
                  Username,
                  true);
            return;
        }

        //Check to see if the player is fighting. Engaged players can't fire techs.
        if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_FIGHTING) {
            CampaignMain.campaignMain.toUser(
                  "AM:You may not return bays while you are engaged! Wait until your units are out of battle and fully repaired.",
                  Username,
                  true);
            return;
        }//end if(fighting)

        //dont want a unit being marked unmaintained while its in an active army, so only let reserve players fire techs
        if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            CampaignMain.campaignMain.toUser(
                  "AM:You may not return bays while you are active. Withdraw from the front lines " +
                        "before reducing your support levels.",
                  Username,
                  true);
            return;
        }//end if(active)

        if (p.getFreeBays() < numtosell) {
            CampaignMain.campaignMain.toUser(
                  "AM:You need to free up some bay space before you can return anymore!",
                  Username,
                  true);
            return;
        }

        p.addBays(-numtosell);

        int sellbackprice = Integer.parseInt(house.getConfig("BaySellBackPrice")) * numtosell;
        p.addMoney(sellbackprice);

        if (numtosell == 1) {
            CampaignMain.campaignMain.toUser("AM:You return a bay.  Your faction returns " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         true,
                                                         sellbackprice) +
                                                   " of your security deposit.", Username, true);
        } else {
            CampaignMain.campaignMain.toUser("AM:You return " +
                                                   numtosell +
                                                   " bays.  Your faction returns " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         true,
                                                         sellbackprice) +
                                                   " of your security deposit.", Username, true);
        }
        CampaignMain.campaignMain.toUser("PL|SF|" + p.getFreeBays(), Username, false);
        CampaignMain.campaignMain.toUser("PL|SB|" + p.getTotalMekBays(), Username, false);
        CampaignMain.campaignMain.toUser("PL|ST|" + p.getBaysOwned(), Username, false);

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}//end SellBaysCommand()
