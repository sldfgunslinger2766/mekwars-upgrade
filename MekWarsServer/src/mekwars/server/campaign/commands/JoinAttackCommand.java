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
import mekwars.server.campaign.SinglePlayerFactions;
import mekwars.server.campaign.chaos.BattlePoints;

/**
 * JoinAttackCommand is used to join a faction ShortOperations. Checks the validity of the attacking force. syntax
 * JoinAttack attackingPlayerName#JoiningPlayersArmyId
 */
public class JoinAttackCommand implements Command {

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

        mekwars.server.campaign.operations.newopmanager.I_OperationManager manager = CampaignMain.campaignMain.getOpsManager();
        mekwars.server.campaign.SPlayer jp = CampaignMain.campaignMain.getPlayer(Username);

        if (jp == null) {
            CampaignMain.campaignMain.toUser(
                  "AM:Null player. Contact an administrator to report this, immediately!",
                  Username,
                  true);
            return;
        }

        //throw up if the player is not active or fighting
        if (jp.getDutyStatus() < mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            CampaignMain.campaignMain.toUser(
                  "AM:You aren't on the front lines! (You are currently in Reserve. Activate in order to attack.)",
                  Username,
                  true);
            return;
        }

        //can't attack while in a game
        if (jp.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_FIGHTING) {
            CampaignMain.campaignMain.toUser("AM:You are already fighting!", Username, true);
            return;
        }

        //can only attack once
        int altID = CampaignMain.campaignMain.getOpsManager().playerIsAnAttacker(jp);
        if (altID >= 0) {
            CampaignMain.campaignMain.toUser("AM:You're only allowed to attack once, and are already in Attack #" +
                                                   altID +
                                                   ".", Username, true);
            return;
        }

        //cant only defend once
        altID = CampaignMain.campaignMain.getOpsManager().playerIsADefender(jp);
        if (altID >= 0) {
            CampaignMain.campaignMain.toUser("AM:You're already defending against Attack #" + altID + ".",
                  Username,
                  true);
            return;
        }

        //narc if the player hasn't been active long enough to attack
        boolean minActiveMet = (System.currentTimeMillis() - jp.getActiveSince()) >=
                                     (Long.parseLong(CampaignMain.campaignMain.getConfig("MinActiveTime")) *
                                            1000);
        if (!minActiveMet) {
            CampaignMain.campaignMain.toUser(
                  "AM:You're still on your way to the frontline. You cannot attack until you arrive.",
                  Username,
                  true);
            return;
        }

        mekwars.server.campaign.SPlayer ap;

        try {
            ap = CampaignMain.campaignMain.getPlayer(command.nextToken());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Attacking Player not found.", Username, true);
            return;
        }


        mekwars.server.campaign.operations.ShortOperation o = manager.getShortOpForPlayer(ap);

        if (o == null) {
            CampaignMain.campaignMain.toUser("AM:Short Operation not found for " + ap.getName() + ".", Username);
            return;
        }

        //get the army being used to attack
        int armyID = -1;
        try {
            armyID = Integer.parseInt(command.nextToken());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Non-number given for Army ID. Try again.", Username, true);
            return;
        }

        mekwars.server.campaign.SArmy aa = jp.getArmy(armyID);
        if (aa == null) {
            CampaignMain.campaignMain.toUser(
                  "AM:An error occured while creating your Army (The Army was null. This usually means " +
                        "the army doesn't exist. Example: you tried to use Army 1, but you only have Armies 0 and 2.)",
                  Username,
                  true);
            return;
        } else if (aa.getBV() == 0) {
            CampaignMain.campaignMain.toUser("AM:Army #" +
                                                   armyID +
                                                   " has a BV of 0 and may not be used to attack.",
                  Username,
                  true);
            return;
        }

        Operation operation = manager.getOperation(o.getName());
        if (!BattlePoints.canAttack(jp, operation)) {
            CampaignMain.campaignMain.toUser("AM:" + BattlePoints.getRefusal("cannotJoin"), Username, true);
            return;
        }

        CampaignMain.campaignMain.toUser("AM:" + o.checkTeam(ap.getTeamNumber(), aa.getBV(), true), Username);
        /*
         * Breaks passed. lets validate the attack =)
         *
         * The validator and manager will handle
         * everything from this point on, assuming
         * that no failure reasons are returned.
         */

        o.addAttacker(jp, aa, "");
        SinglePlayerFactions.onAttack(jp.getHouseFightingFor(), o.getTargetWorld());
        BattlePoints.pay(jp, o, operation, true);

        CampaignMain.campaignMain.toUser("PL|STN|" + ap.getTeamNumber(), Username, false);
        CampaignMain.campaignMain.toUser("AM:You have been assigned to team #" + ap.getTeamNumber(), Username);
        jp.setTeamNumber(ap.getTeamNumber());
    }//end process

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}

}//end AttackCommand
