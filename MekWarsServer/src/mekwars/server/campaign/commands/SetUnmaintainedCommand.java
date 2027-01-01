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


import mekwars.common.Unit;
import mekwars.server.campaign.CampaignMain;

/**
 * Releases the technicians of a unit, which is no longer maintained then.
 */
public class SetUnmaintainedCommand implements Command {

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
        int numtoset = 0;//ID# of the mek which is to get set as unmaintained

        try {
            numtoset = Integer.parseInt(command.nextToken());
        }//end try
        catch (NumberFormatException ex) {
            CampaignMain.campaignMain.toUser(
                  "AM:SetUnmaintained command failed. Check your input. It should be something like this: /c setunmaintained#12",
                  Username,
                  true);
            return;
        }//end catch

        mekwars.server.campaign.SUnit unitToSet = p.getUnit(numtoset);
        if (unitToSet == null) {
            CampaignMain.campaignMain.toUser("AM:Invalid id number. Make sure you're using the right unit number.",
                  Username,
                  true);
            return;
        }

        if (unitToSet.getStatus() == Unit.STATUS_UNMAINTAINED) {
            CampaignMain.campaignMain.toUser("AM:This unit is already unmaintained.", Username, true);
            return;
        }

        if (unitToSet.getStatus() == Unit.STATUS_FOR_SALE) {
            CampaignMain.campaignMain.toUser(
                  "AM:You may not change the maintenance status of a unit which is being sold.",
                  Username,
                  true);
            return;
        }

        if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            CampaignMain.campaignMain.toUser("AM:You may not unmaintain a unit while active.", Username, true);
            return;
        }

        if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_FIGHTING) {
            CampaignMain.campaignMain.toUser("AM:You may not unmaintain a unit while engaged!.", Username, true);
            return;
        }

        //passes checks. now actually make the unit unmaintained.
        unitToSet.setUnmaintainedStatus();
        CampaignMain.campaignMain.toUser("PL|SUS|" + unitToSet.getId() + "#" + Unit.STATUS_UNMAINTAINED,
              Username,
              false);
        CampaignMain.campaignMain.toUser("PL|SB|" + p.getTotalMekBays(), Username, false);
        CampaignMain.campaignMain.toUser("PL|SF|" + p.getFreeBays(), Username, false);
        CampaignMain.campaignMain.toUser(unitToSet.getPilot().getName() +
                                               "'s " +
                                               unitToSet.getModelName() +
                                               " is no longer being maintained.", Username, true);
        p.setSave();

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}//end SetUnmaintainedCommand class
