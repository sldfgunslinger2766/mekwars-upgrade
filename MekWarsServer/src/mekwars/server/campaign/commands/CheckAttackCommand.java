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

import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.bot.BotBattleGuests;

/**
 * Shows which attacks the armies of a player could make against possible opponents.
 */
public class CheckAttackCommand implements Command {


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

        //break if player isnt active
        boolean canProbeFromReserve = CampaignMain.campaignMain.getBooleanConfig("ProbeInReserve");
        if (!canProbeFromReserve && p.getDutyStatus() < mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            CampaignMain.campaignMain.toUser(
                  "AM:You are not on the frontline. You can't probe enemy forces from reserve!",
                  Username,
                  true);
            return;
        }

        //don't allow fighting players to /c ca spot for their comrades
        if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_FIGHTING) {
            CampaignMain.campaignMain.toUser("AM:You should focus on playing your game!", Username, true);
            return;
        }

        //if not fighting, check to make sure minactivetime is met
        boolean minActiveMet = System.currentTimeMillis() - p.getActiveSince() >=
                                     Long.parseLong(CampaignMain.campaignMain.getConfig("MinActiveTime")) * 1000;
        if (!canProbeFromReserve && !minActiveMet) {
            CampaignMain.campaignMain.toUser(
                  "AM:You're still on your way to the frontline. Contact an intelligence officer once you arrive at your post.",
                  Username,
                  true);
            return;
        }

        //don't allow uncontracted mercs to /c ca spot for their friends
        if (p.getMyHouse().isMercHouse() && p.getHouseFightingFor() == p.getMyHouse()) {
            CampaignMain.campaignMain.toUser("AM:You are not under contract!", Username, true);
            return;
        }

        //All the tosses are passed, so check to see if the return should use normal or Operations BVs.
        boolean usingOpRules = CampaignMain.campaignMain.getBooleanConfig("UseOperationsRule");

        String Desc = "<br>";//output

        //if command has more elements, spit out checkattack for specific armies. no real reason for
        //a user to do this through the CLI, but it is called by right clicking armies in HQ
        if (command.hasMoreElements()) {
            Desc = "<br><table><tr><td>Army ";

            int armyID = -1;
            try {
                armyID = Integer.parseInt(command.nextToken());
            } catch (Exception e) {
                CampaignMain.campaignMain.toUser(
                      "AM:Improper format. Try: /c checkattack or /c checkattack#armyid",
                      Username,
                      true);
                return;
            }

            mekwars.server.campaign.SArmy arm = p.getArmy(armyID);
            if (arm == null) {
                CampaignMain.campaignMain.toUser("AM:Army #" + armyID + " doesn't exist.", Username, true);
                return;
            }

            if (arm.isDisabled()) {
                CampaignMain.campaignMain.toUser("AM: Army #" + armyID + " is disabled.", Username, true);
                return;
            }

            Desc += arm.getID() + " (" + arm.getBV() + " BV) ";
            Desc += " may attack: </td><td>&nbsp;</td><td>&nbsp;</td></tr>";

            java.util.Enumeration<mekwars.server.campaign.SArmy> targets = java.util.Collections.enumeration(
                  BotBattleGuests.getOpponents(arm, p));
            while (targets.hasMoreElements()) {
                mekwars.server.campaign.SArmy currTarget = targets.nextElement();
                mekwars.server.campaign.SPlayer currTargetP = CampaignMain.campaignMain.getPlayer(currTarget.getPlayerName());
                String coloredHouseName = currTargetP.getMyHouse().getHouseFightingFor(currTargetP).getColoredName();
                String defendableOps = listDefendableOperations(arm, currTargetP, currTarget, p.getHouseFightingFor());

                if (defendableOps.equals("[]")) {continue;}

                Desc += "<tr><td>&nbsp;</td><td>";

                //adjust return for infantry settings
                if (CampaignMain.campaignMain.getBooleanConfig("ShowInfInCheckAttack")) {
                    Desc += coloredHouseName + "(" + currTarget.getAmountOfUnits() + ")";
                } else {Desc += coloredHouseName + "(" + currTarget.getAmountOfUnitsWithoutInfantry() + ")";}

                if (usingOpRules && arm.getAmountOfUnits() > currTarget.getAmountOfUnits()) {
                    Desc += "(BV Against: " + arm.getOperationsBV(currTarget) + ")";
                }

                Desc += "</td><td>" + defendableOps;

                Desc += "</td></tr>";
            }//end while(more targets)
            Desc += "</table>";
        }//end (if for a specific army)

        //otherwise, loop out *all* the armies
        else {
            Desc = "Intelligence reports the following attack options:<br>";
            java.util.Enumeration<mekwars.server.campaign.SArmy> e = p.getArmies().elements();
            while (e.hasMoreElements()) {
                mekwars.server.campaign.SArmy arm = e.nextElement();
                Desc += "<table><tr><td>";
                if (arm != null && !arm.isDisabled()) {
                    Desc += "Army " + arm.getID();
                    if (usingOpRules) {Desc += " (" + arm.getBV() + " BV)";}
                    Desc += ": </td>";

                    java.util.Enumeration<mekwars.server.campaign.SArmy> targets = java.util.Collections.enumeration(
                          BotBattleGuests.getOpponents(arm, p));
                    while (targets.hasMoreElements()) {
                        mekwars.server.campaign.SArmy currTarget = targets.nextElement();
                        mekwars.server.campaign.SPlayer currTargetP = CampaignMain.campaignMain.getPlayer(currTarget.getPlayerName());
                        if (currTargetP == null) {continue;}
                        String defendableOps = listDefendableOperations(arm,
                              currTargetP,
                              currTarget,
                              p.getHouseFightingFor());
                        if (defendableOps.equals("[]")) {continue;}
                        String coloredHouseName = currTargetP.getMyHouse()
                                                        .getHouseFightingFor(currTargetP)
                                                        .getColoredName();
                        Desc += "<td>";
                        //adjust return for infantry settings
                        if (CampaignMain.campaignMain.getBooleanConfig("ShowInfInCheckAttack")) {
                            Desc += coloredHouseName + "(" + currTarget.getAmountOfUnits() + ")";
                        } else {Desc += coloredHouseName + "(" + currTarget.getAmountOfUnitsWithoutInfantry() + ")";}

                        if (usingOpRules && arm.getAmountOfUnits() > currTarget.getAmountOfUnits()) {
                            Desc += "(BV Against: " + arm.getOperationsBV(currTarget) + ")";
                        }

                        Desc += "</td><td>" + defendableOps;

                        Desc += "</td></tr>";
                        if (targets.hasMoreElements()) {Desc += "<tr><td>&nbsp;</td>";}
                    }//end while(more targets)
                    Desc += "</table>";
                }
            }
        }

        CampaignMain.campaignMain.toUser(Desc + "<br>", Username, true);

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}

    private String listDefendableOperations(mekwars.server.campaign.SArmy aa, mekwars.server.campaign.SPlayer dp,
          mekwars.server.campaign.SArmy da, mekwars.server.campaign.SHouse ah) {
        StringBuffer report = new StringBuffer(" [");
        mekwars.server.campaign.operations.newopmanager.I_OperationManager manager = CampaignMain.campaignMain.getOpsManager();
        for (String attack : aa.getLegalOperations().keySet()) {
            Operation o = manager.getOperation(attack);
            // Don't show AFR-only attacks
            if (o.getBooleanValue("OnlyAllowedFromReserve")) {
                continue;
            }

            if (!aa.matches(da, o)) {continue;}

            if (dp.getHouseFightingFor().equals(ah) && !o.getBooleanValue("AllowInFaction")) {continue;}

            if (manager.validateShortDefense(dp, da, o, null) == null) {
                report.append(attack);
                report.append(", ");
            }

        }
        report.trimToSize();
        if (report.length() <= 2) {return "[]";}
        report.delete(report.length() - 2, report.length());
        report.append("]");
        return report.toString();
    }
}//end CheckAttackCommand
