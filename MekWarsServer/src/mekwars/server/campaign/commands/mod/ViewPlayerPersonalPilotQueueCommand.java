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

package mekwars.server.campaign.commands.mod;

import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.server.campaign.CampaignMain;

/**
 * Return a human readable string that describes the pilots currently in a player's personal queues.
 */
public class ViewPlayerPersonalPilotQueueCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "Player name";

    @Override
    public String getSyntax() {return syntax;}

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

        //get the player you wish to use

        if (!command.hasMoreTokens()) {
            CampaignMain.campaignMain.toUser("Syntax: ViewPlayerPersonalPilotQueue#Name#", Username);
            return;
        }
        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(command.nextToken());

        /*
         * urgru 1/12/06 - factored string generation out of SPeronalPilotQueue
         * and into the command class, which was the only class to call the old
         * SPPQ.listDisposessedPilot() method.
         */
        boolean hasQueuedPilots = false;

        //set up a string buffer to contain the return info
        StringBuilder toReturn = new StringBuilder();

        //process MEK pilots first
        for (int weightClass = Unit.LIGHT; weightClass <= Unit.ASSAULT; weightClass++) {

            java.util.LinkedList<Pilot> currList = p.getPersonalPilotQueue().getPilotQueue(Unit.MEK, weightClass);
            if (currList.size() != 0) {

                //we have a pilot, so set the bool
                hasQueuedPilots = true;

                //add the weight class descrpition to table
                toReturn.append(Unit.getWeightClassDesc(weightClass) + ":<UL>");

                //add all pilots in the list to the table
                for (int i = 0; i < currList.size(); i++) {

                    //mek, so show gunnery AND piloting
                    Pilot currPil = currList.get(i);
                    toReturn.append("<LI>#" + currPil.getPilotId() + " "
                                          + currPil.getName() + " (" + currPil.getGunnery() + "/"
                                          + currPil.getPiloting());

                    //append skill descriptions
                    String skills = currPil.getSkillString(true);
                    if (skills != null && skills.trim().length() != 0) {
                        toReturn.append(", ");
                        toReturn.append(skills);
                    }

                    //close the description block.
                    toReturn.append(")");

                    //show hits, if tracking and > 0
                    if (currPil.getHits() > 0) {toReturn.append(" Hits: " + currPil.getHits());}

                    toReturn.append("</LI>");
                }

                //close the weight class table block
                toReturn.append("</UL>");
            }

        }

        if (hasQueuedPilots) {toReturn.insert(0, "<u>Mek Pilots</u>:<br>");}

        //now process the PROTOMEK pilots

        StringBuilder toReturnProtos = new StringBuilder();
        for (int weightClass = Unit.LIGHT; weightClass <= Unit.ASSAULT; weightClass++) {

            java.util.LinkedList<Pilot> currList = p.getPersonalPilotQueue().getPilotQueue(Unit.PROTOMEK, weightClass);
            if (currList.size() != 0) {

                //we have a pilot, so set the bool
                hasQueuedPilots = true;

                //add the weight class descrpition to table
                toReturnProtos.append(Unit.getWeightClassDesc(weightClass) + ":<UL>");

                //add all pilots in the list to the table
                for (int i = 0; i < currList.size(); i++) {

                    //protomek, so we only show the gunnery skill
                    Pilot currPil = currList.get(i);
                    toReturnProtos.append("<LI>#" + currPil.getPilotId() + " "
                                                + currPil.getName() + " (" + currPil.getGunnery());

                    //append skill descriptions
                    String skills = currPil.getSkillString(true);
                    if (skills != null && skills.trim().length() != 0) {
                        toReturnProtos.append(", ");
                        toReturnProtos.append(skills);
                    }

                    //close the description block.
                    toReturnProtos.append(")");

                    //show hits, if tracking and > 0
                    if (currPil.getHits() > 0) {toReturnProtos.append(" Hits: " + currPil.getHits());}

                    toReturnProtos.append("</LI>");
                }

                //close the weight class table block
                toReturnProtos.append("</UL>");
            }

        }

        if (toReturnProtos.length() > 1) {
            toReturnProtos.insert(0, "<u>ProtoMek Pilots</u>:<br>");
            toReturn.append(toReturnProtos);
        }

        //process Aero pilots
        StringBuilder toReturnAero = new StringBuilder();
        for (int weightClass = Unit.LIGHT; weightClass <= Unit.ASSAULT; weightClass++) {

            java.util.LinkedList<Pilot> currList = p.getPersonalPilotQueue().getPilotQueue(Unit.AERO, weightClass);
            if (currList.size() != 0) {

                //we have a pilot, so set the bool
                hasQueuedPilots = true;

                //add the weight class descrpition to table
                toReturnAero.append(Unit.getWeightClassDesc(weightClass) + ":<UL>");

                //add all pilots in the list to the table
                for (int i = 0; i < currList.size(); i++) {

                    //mek, so show gunnery AND piloting
                    Pilot currPil = currList.get(i);
                    toReturnAero.append("<LI>#" + currPil.getPilotId() + " "
                                              + currPil.getName() + " (" + currPil.getGunnery() + "/"
                                              + currPil.getPiloting());

                    //append skill descriptions
                    String skills = currPil.getSkillString(true);
                    if (skills != null && skills.trim().length() != 0) {
                        toReturnAero.append(", ");
                        toReturnAero.append(skills);
                    }

                    //close the description block.
                    toReturnAero.append(")");

                    //show hits, if tracking and > 0
                    if (currPil.getHits() > 0) {toReturnAero.append(" Hits: " + currPil.getHits());}

                    toReturnAero.append("</LI>");
                }

                //close the weight class table block
                toReturnAero.append("</UL>");
            }

        }

        if (hasQueuedPilots) {
            toReturnAero.insert(0, "<u>Aero Pilots</u>:<br>");
            toReturn.append(toReturnAero);
        }

        if (hasQueuedPilots) {
            CampaignMain.campaignMain.toUser("SM|" + toReturn.toString(), Username, false);
        } else {
            CampaignMain.campaignMain.toUser("SM|" +
                                                   p.getName() +
                                                   " doesn't have any reserve pilots at the moment.",
                  Username,
                  false);
        }

        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " has viewed " + p.getName() + "'s pilot queue");
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
