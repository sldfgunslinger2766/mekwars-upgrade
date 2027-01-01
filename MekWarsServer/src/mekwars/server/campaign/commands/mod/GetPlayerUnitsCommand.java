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
 * Original Author - Nathan Morris (urgru@users.sourceforge.net)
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

package mekwars.server.campaign.commands.mod;

import megamek.common.units.Infantry;
import mekwars.common.Unit;
import mekwars.server.campaign.CampaignMain;

/**
 * Sends the client a list of a player's units, from which a moderator chooses one for another command.
 */
public class GetPlayerUnitsCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "";

    @Override
    public String getSyntax() {return syntax;}

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        /*
         * NOTE: This command is unlogged, as its a GUI precursor to
         * other commands (admintransfer, etc) which players should
         * have access to. A moderators who does not have access to the
         * adminplayersstatus command could conceivably use this to
         * spoof a view of another player's hangar, but if we're letting
         * shady people be mods ....
         */

        try {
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
            String username = command.nextToken();
            String commandName = command.nextToken();
            String extraCommands = null;

            if (command.hasMoreTokens()) {extraCommands = command.nextToken();}

            mekwars.server.campaign.commands.Command commandMethod = CampaignMain.campaignMain.getServerCommands()
                                                                   .get(commandName.toUpperCase());

            if (commandMethod == null) {
                CampaignMain.campaignMain.toUser("AM:Unknown command " + commandName + ".", Username, true);
                return;
            }

            if (commandMethod.getExecutionLevel() > userLevel) {
                CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                       userLevel +
                                                       ". Required: " +
                                                       commandMethod.getExecutionLevel() +
                                                       ".", Username, true);
                return;
            }

            mekwars.server.campaign.SPlayer target = CampaignMain.campaignMain.getPlayer(username);

            if (target == null) {
                CampaignMain.campaignMain.toUser("AM:Unknown user " + username + ".", Username, true);
                return;
            }

            String result = commandName + "|" + username + "|";

            for (mekwars.server.campaign.SUnit unit : target.getUnits()) {
                if (unit.getType() == Unit.MEK || unit.getType() == Unit.VEHICLE || unit.getType() == Unit.AERO) {
                    result += unit.getId() +
                                    " " +
                                    unit.getModelName() +
                                    " (" +
                                    unit.getPilot().getGunnery() +
                                    "/" +
                                    unit.getPilot().getPiloting() +
                                    ")#";
                } else if (unit.getType() == Unit.INFANTRY || unit.getType() == Unit.BATTLEARMOR) {
                    if (((Infantry) unit.getEntity()).canMakeAntiMekAttacks()) {
                        result += unit.getId() +
                                        " " +
                                        unit.getModelName() +
                                        " (" +
                                        unit.getPilot().getGunnery() +
                                        "/" +
                                        unit.getPilot().getPiloting() +
                                        ")#";
                    } else {
                        result += unit.getId() + " " + unit.getModelName() + " (" + unit.getPilot().getGunnery() + ")#";
                    }
                } else {
                    result += unit.getId() + " " + unit.getModelName() + " (" + unit.getPilot().getGunnery() + ")#";
                }
            }

            if (extraCommands != null) {result += "|" + extraCommands;}

            CampaignMain.campaignMain.toUser("LPU|" + result, Username, false);
        } catch (Exception ex) {

        }
    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

}//end GetPlayerUnitsCommand
