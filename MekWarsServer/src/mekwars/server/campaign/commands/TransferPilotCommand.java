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
import mekwars.server.campaign.pilot.SPilot;

/**
 * Gives a pilot from the player's personal queue to another player.
 */
public class TransferPilotCommand implements Command {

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

        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);
        mekwars.server.campaign.SHouse house = player.getMyHouse();

        //make sure PPQs are allowed
        if (!Boolean.parseBoolean(house.getConfig("AllowPersonalPilotQueues"))) {
            CampaignMain.campaignMain.toUser("AM:Pilot queues are not enabled on this server.", Username, true);
            return;
        }

        //Don't let pilots transfer while on welfare (no idea why though?)
        if (player.mayAcquireWelfareUnits()) {
            CampaignMain.campaignMain.toUser(
                  "AM:You may not transfer any of your pilots while you are on welfare.",
                  Username,
                  true);
            return;
        }

        //Newbie House may not send units!
        if (player.getMyHouse().isNewbieHouse()) {
            CampaignMain.campaignMain.toUser("AM:Players in " +
                                                   player.getMyHouse().getName() +
                                                   " may not transfer pilots.", Username, true);
            return;
        }

        //Acquire needed Data
        String targetPlayer = (String) command.nextElement();
        int pUnitType = Integer.parseInt((String) command.nextElement());
        int pWeightClass = Integer.parseInt((String) command.nextElement());
        int pPosition = Integer.parseInt((String) command.nextElement());

        //target exists
        mekwars.server.campaign.SPlayer targetplayer = CampaignMain.campaignMain.getPlayer(targetPlayer);
        if (targetplayer == null) {
            CampaignMain.campaignMain.toUser("AM:Unknown Target Player", Username, true);
            return;
        }

        //The receiving player must have enough room
        if (targetplayer.getPersonalPilotQueue().getPilotQueue(pUnitType, pWeightClass).size() + 1 >
                  Integer.parseInt(house.getConfig("MaxAllowedPilotsInQueueToBuyFromHouse"))) {
            CampaignMain.campaignMain.toUser("AM:" +
                                                   Username +
                                                   " tried to send you a pilot, but your faction allows only " +
                                                   Integer.parseInt(house.getConfig(
                                                         "MaxAllowedPilotsInQueueToBuyFromHouse")) +
                                                   " pilots of each type in your barracks.",
                  targetplayer.getName(),
                  true);
            CampaignMain.campaignMain.toUser("AM:" + targetplayer.getName() + "'s barracks are currently full!",
                  Username,
                  true);
            return;
        }

        //get the pilot, removing him from the PPQ
        SPilot pilot = (SPilot) player.getPersonalPilotQueue().getPilot(pUnitType, pWeightClass, pPosition);
        if (pilot == null) {
            CampaignMain.campaignMain.toUser("AM:Unable to find that Pilot. Try again", Username);
            return;
        }

        /*
         * Technically speaking, we should update the player's PPQ here; however,
         * doing so wastes a ton of bandwidth. If the player's attempt to transfer
         * the pilot fails, we have to add it back to the queue and re-send the
         * client update. Instead, remove it, insert it back in the queue if the
         * transfer fails, and only send an update after the attempt clears.
         */
        //CampaignMain.cm.toUser("PL|PPQ|"+player.getPlayerPersonalPilotQueue().toClientText(),Username,false);

        //Not the same faction?
        if (!targetplayer.getMyHouse().equals(player.getMyHouse()) &&
                  !targetplayer.getMyHouse().getHouseFightingFor(targetplayer).equals(player.getMyHouse())) {
            CampaignMain.campaignMain.toUser("AM:" +
                                                   targetplayer.getName() +
                                                   " is not in your faction. You cannot send him units.",
                  Username,
                  true);
            player.getPersonalPilotQueue().addPilot(pilot, pWeightClass);
            return;
            //Target has no room?
        } else if (!targetplayer.getMyHouse().isLoggedIntoFaction(targetplayer.getName())) {
            CampaignMain.campaignMain.toUser("AM:" +
                                                   targetplayer.getName() +
                                                   " is not logged in. You may only transfer to players who are online.",
                  Username,
                  true);
            player.getPersonalPilotQueue().addPilot(pilot, pWeightClass);
            return;
            //Same IP address?
        } else if (Boolean.parseBoolean(house.getConfig("IPCheck"))) {
            if (CampaignMain.campaignMain.getServer().getIP(player.getName()).toString().equals(
                  CampaignMain.campaignMain.getServer().getIP(targetplayer.getName()).toString())) {
                CampaignMain.campaignMain.toUser("AM:" +
                                                       targetplayer.getName() +
                                                       " has the same IP as you do. You can't send them pilots.",
                      Username,
                      true);
                player.getPersonalPilotQueue().addPilot(pilot, pWeightClass);
                return;
            }
        }

        /*
         * Nothing prevents it from happening, so send the unit and update
         * the players' client-side queue representations.
         */
        targetplayer.getPersonalPilotQueue().addPilot(pilot, pWeightClass);
        targetplayer.setSave();
        player.setSave();
        CampaignMain.campaignMain.toUser("PL|RPPPQ|" + pUnitType + "|" + pWeightClass + "|" + pPosition,
              Username,
              false);
        CampaignMain.campaignMain.toUser("PL|AP2PPQ|" +
                                               pUnitType +
                                               "|" +
                                               pWeightClass +
                                               "|" +
                                               pilot.toClientText("#"), targetPlayer, false);
        //NOTE: No need to do checkQueueAndWarn b/c transfers that overload barracks are forbidden above.

        /*
         * build a skill desctiption. This looks exactly like ShortResolver.getNewPilotDescription
         * and could probably be factored out. We use so many different pilot descritpion strings that
         * it's ridiculous.
         *
         * TODO: Rewrite and consolidate pilot description strings used in the GUI, mystatus, etc.
         */
        String description = "";
        if (pUnitType == Unit.MEK || pUnitType == Unit.VEHICLE) {
            description = "[" + pilot.getGunnery() + "/" + pilot.getPiloting();
        } else {description = "[" + pilot.getGunnery();}

        String skills = pilot.getSkillString(true);
        if (!skills.equals(" ")) {description += skills;}

        description = description.trim() + "]";

        //tell the players in main. include unit type and skills, per RFE 1535927
        CampaignMain.campaignMain.toUser("AM:You transferred a " +
                                               Unit.getTypeClassDesc(pUnitType) +
                                               " pilot, " +
                                               pilot.getName() +
                                               " " +
                                               description +
                                               ", to " +
                                               targetplayer.getName() +
                                               ".", Username, true);
        CampaignMain.campaignMain.toUser("AM:" +
                                               player.getName() +
                                               " transferred a " +
                                               Unit.getTypeClassDesc(pUnitType) +
                                               "pilot, " +
                                               pilot.getName() +
                                               " " +
                                               description +
                                               ", to your command.", targetPlayer, true);

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
