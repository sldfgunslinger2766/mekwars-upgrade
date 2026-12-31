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
 * MekWars - Copyright (C) 2005
 *
 * Original author - Torren (torren@users.sourceforge.net)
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

/*
 * Created on 10.05.2005
 *
 */
package mekwars.server.campaign.commands;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;

/**
 * @author Torren (Jason Tighe) this parses out what the User wants reparied on thier unit and sends that data to the
 *       repair thread
 */
public class StopRepairJobCommand implements Command {
    private static final MMLogger LOGGER = MMLogger.create(StopRepairJobCommand.class);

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

        try {

            int unitID = Integer.parseInt(command.nextToken());
            int location = Integer.parseInt(command.nextToken());
            int slot = Integer.parseInt(command.nextToken());
            boolean armor = Boolean.parseBoolean(command.nextToken());

            mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);
            mekwars.server.campaign.SUnit unit = player.getUnit(unitID);

            if (unit == null) {
                CampaignMain.campaignMain.toUser("FSM|You do not have a unit with ID# " + unitID + ".",
                      Username,
                      false);
                return;
            }

            if (!CampaignMain.campaignMain.getRTT().isBeingRepaired(unitID, location, slot, armor)) {
                CampaignMain.campaignMain.toUser("FSM|There is no repair order for this section at the present.",
                      Username,
                      false);
                return;
            }

            if (CampaignMain.campaignMain.getRTT().getState() == java.lang.Thread.State.TERMINATED) {
                CampaignMain.campaignMain.toUser(
                      "FSM|Sorry your repair order could not be processed - the repair thread terminated. Staff was notified.",
                      Username,
                      false);
                LOGGER.error("NOTE: Repair Thread terminated! Use the restartrepairthread command to restart the thread. If all else fails reboot!");
                return;
            }

            CampaignMain.campaignMain.getRTT().stopRepair(unitID, location, slot, armor);

            CampaignMain.campaignMain.toUser("PL|UU|" + unitID + "|" + unit.toClientText(), Username, false);

        } catch (Exception ex) {
            LOGGER.error("AM:Unable to Process Repair Unit Command!");
            LOGGER.error(ex, "");
        }

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}


}//end RepairUnitCommand
