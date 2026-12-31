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
 * Adds a unit to an army, removes it, or exchanges it with another one.
 */
public class ExchangeUnitCommand implements Command {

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

        //get the player
        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
        if (p == null) {
            CampaignMain.campaignMain.toUser("AM:Null player. Report this immediately!", Username, true);
            return;
        }

        //allowing people to reorder in game could break reports
        if (CampaignMain.campaignMain.getOpsManager().getShortOpForPlayer(p) != null) {
            CampaignMain.campaignMain.toUser(
                  "AM:You may not change an army's composition while you are in a game.",
                  Username,
                  true);
            return;
        }


        //Do parsing. Struct is like: /c EXM#1,1#12
        if (command.hasMoreElements()) {
            String parse = (String) command.nextElement();
            java.util.StringTokenizer S = new java.util.StringTokenizer(parse, ",");
            int position = -1;
            int armyid = Integer.parseInt((String) S.nextElement());
            if (!S.hasMoreElements()) {return;}
            int mechid = Integer.parseInt((String) S.nextElement());
            int changeid = -1;
            if (command.hasMoreElements()) {changeid = Integer.parseInt((String) command.nextElement());}

            mekwars.server.campaign.SArmy a = p.getArmy(armyid);
            if (a == null) {
                CampaignMain.campaignMain.toUser("AM:You do not have an  Army #" + armyid, Username, true);
                return;
            }

            //Is the Lance in a fight atm?
            if (a.isLocked()) {
                CampaignMain.campaignMain.toUser("AM:This Army is currently in a game.", Username, true);
                return;
            }

            if (a.isPlayerLocked()) {
                CampaignMain.campaignMain.toUser("AM:You cannot modify a locked army.", Username, true);
                return;
            }

            mekwars.server.campaign.SUnit oldMech = (mekwars.server.campaign.SUnit) a.getUnit(mechid);
            mekwars.server.campaign.SUnit changeMech = p.getUnit(changeid);

            if (changeMech != null && changeMech.getModelName().startsWith("Error")) {
                CampaignMain.campaignMain.toUser("AM:Error units may not be added to armies.", Username, true);
                return;
            }

            if (changeMech != null && a.isUnitInArmy(changeMech)) {
                CampaignMain.campaignMain.toUser("AM:That unit already exits in Army #" + armyid + ".",
                      Username,
                      true);
                return;
            }

            if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
                CampaignMain.campaignMain.toUser("AM:You may not change your armies while on active duty.",
                      Username,
                      true);
                return;
            }

            if (changeMech != null && changeMech.getStatus() == Unit.STATUS_UNMAINTAINED) {
                CampaignMain.campaignMain.toUser("AM:You may not assign unmaintained units to combat formations!",
                      Username,
                      true);
                return;
            }

            if (changeMech != null) {
                int maxAmount = Integer.valueOf(CampaignMain.campaignMain.getConfig("UnitsInMultipleArmiesAmount"))
                                      .intValue();
                if (p.getAmountOfTimesUnitExistsInArmies(changeMech.getId()) >= maxAmount) {
                    if (maxAmount == 1) {
                        CampaignMain.campaignMain.toUser("AM:A unit may only be in one army at a time.",
                              Username,
                              true);
                    } else {
                        CampaignMain.campaignMain.toUser("AM:A unit may be in a maximum of " +
                                                               maxAmount +
                                                               " armies.", Username, true);
                    }
                    return;
                }

                if (changeMech.getStatus() == Unit.STATUS_FOR_SALE) {
                    CampaignMain.campaignMain.toUser(
                          "AM:This unit is being sold on the Market. It may not be added to an army.",
                          Username,
                          true);
                    return;
                }

                int oldID;
                if (oldMech != null) {
                    oldID = oldMech.getId();
                    position = a.getUnitPosition(oldID);
                    a.removeUnit(oldID);
                    CampaignMain.campaignMain.toUser("PL|RAU|" + a.getID() + "#" + oldID + "#" + a.getBV(),
                          Username,
                          false);
                    CampaignMain.campaignMain.toUser("PL|UU|" + oldMech.getId() + "|" + oldMech.toClientText(),
                          Username,
                          false);
                    a.checkLegalRatio(Username);
                } else {oldID = mechid;}
                //Exchange the old and the new mek
                //changeMech.setID(oldID);
                if (position > -1) {
                    a.addUnit(changeMech, position);
                    CampaignMain.campaignMain.toUser("PL|AAU|" +
                                                           a.getID() +
                                                           "#" +
                                                           changeMech.getId() +
                                                           "#" +
                                                           a.getBV() +
                                                           "#" +
                                                           position, Username, false);
                } else {
                    a.addUnit(changeMech);
                    CampaignMain.campaignMain.toUser("PL|AAU|" +
                                                           a.getID() +
                                                           "#" +
                                                           changeMech.getId() +
                                                           "#" +
                                                           a.getBV(), Username, false);
                }

                p.resetWeightedArmyNumber();//change made. clear the cached weightedArmyNumber.
                a.checkLegalRatio(Username);
            } else if (oldMech != null) {//changemech is known to be null from previous if statement
                a.removeUnit(oldMech.getId());
                CampaignMain.campaignMain.toUser("PL|RAU|" + a.getID() + "#" + oldMech.getId() + "#" + a.getBV(),
                      Username,
                      false);
                a.checkLegalRatio(Username);
                CampaignMain.campaignMain.toUser("PL|UU|" + oldMech.getId() + "|" + oldMech.toClientText(),
                      Username,
                      false);
            }

            p.setSave();
            //tell the player that his army was changed and inform him of any legal ops changes
            CampaignMain.campaignMain.toUser("AM:Army #" + a.getID() + " was changed. New BV: " + a.getBV(),
                  Username,
                  true);
            CampaignMain.campaignMain.getOpsManager().checkOperations(a, true);

        }
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
