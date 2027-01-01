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
 * This program is free software; you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
 * A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 */

package mekwars.server.campaign.commands;

import java.util.Optional;

import megamek.common.units.Mek;
import megamek.logging.MMLogger;
import mekwars.common.Unit;
import mekwars.common.campaign.operations.Operation;
import mekwars.common.util.UnitUtils;
import mekwars.common.util.unitdamage.UnitAssessment;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.RepairShop;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.util.scheduler.MWScheduler;
import mekwars.server.util.SPlayerToJSON;
import mekwars.server.util.StringUtil;

/**
 * Puts a player on active duty, so that they can attack and be attacked. It first checks the lock of the campaign, the
 * version of the client, and the armies and units of the player.
 */
public class ActivateCommand implements Command {
    private static final MMLogger LOGGER = MMLogger.create(ActivateCommand.class);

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
        if (Boolean.parseBoolean(CampaignMain.campaignMain.getConfig("CampaignLock")) == true) {
            CampaignMain.campaignMain.toUser(
                  "AM:The campaign is currently locked. Player activation is disabled until the campaign is unlocked. NOTE: Running games will resolve normally.",
                  Username,
                  true);
            return;
        }

        if (command.hasMoreTokens()) {
            p.setPlayerClientVersion(command.nextToken());
        }

        // Put it into a try block. One user was causing FormatExceptions
        try {
            if (!(mekwars.server.MWServ.SERVER_VERSION).substring(0, mekwars.server.MWServ.SERVER_VERSION.lastIndexOf("."))
                       .equals(p.getPlayerClientVersion().substring(0, p.getPlayerClientVersion().lastIndexOf(".")))) {
                // server.MWLogger.modLog(Username + " failed to activate. Was using version " + p.getPlayerClientVersion()+" Server Version: "+
                // MWServ.SERVER_VERSION);
                CampaignMain.campaignMain.doSendModMail("NOTE",
                      Username +
                            " failed to activate. Was using version " +
                            p.getPlayerClientVersion() +
                            " Server Version: " +
                            mekwars.server.MWServ.SERVER_VERSION);
                CampaignMain.campaignMain.toUser(
                      "AM:You may not go active with an incompatible client version! Please switch to version " +
                            mekwars.server.MWServ.SERVER_VERSION +
                            "!",
                      Username,
                      true);
                return;
            }
        } catch (Exception ex) {
            LOGGER.error("Error activating player. User reported client verson: " +
                                  p.getPlayerClientVersion() +
                                  " --- Stack Trace Follows.");
            // MWLogger.errLog(ex);
            CampaignMain.campaignMain.toUser(
                  "AM:Your clients version was not reported to the server. <a href=\"MEKWARS/c setclientversion#" +
                        Username +
                        "#" +
                        mekwars.server.MWServ.SERVER_VERSION +
                        "\">Click here to update the server.</a> then try to activate again.",
                  Username);
            return;
        }

        int currentStatus = p.getDutyStatus();
        if (currentStatus == mekwars.server.campaign.SPlayer.STATUS_FIGHTING) {
            CampaignMain.campaignMain.toUser("AM:You are already fighting!", Username, true);
            return;
        }

        if (currentStatus == mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            CampaignMain.campaignMain.toUser("AM:You are already on active duty!", Username, true);
            return;
        }
        // for those sleepy mods who activate and attack while invis
        if (p.isInvisible()) {
            CampaignMain.campaignMain.toUser("AM:You are invisible... tsk tsk.", Username, true);
            return;
        }

        // this should never come up, but better safe than sorry
        if (currentStatus == mekwars.server.campaign.SPlayer.STATUS_LOGGED_OUT) {
            CampaignMain.campaignMain.toUser("AM:You are logged out and may not activate.", Username, true);
            return;
        }

        boolean MULOnlyOps = CampaignMain.campaignMain.getOpsManager().hasMULOnlyOps();
        // if player has no armies, break out
        if (p.getArmies().size() == 0 && !MULOnlyOps) {
            CampaignMain.campaignMain.toUser("AM:You must have armies constructed in order to activate.",
                  Username,
                  true);
            return;
        }

        // if player has no enabled armies, break out
        int enabledArmies = 0;
        for (mekwars.server.campaign.SArmy a : p.getArmies()) {
            if (!a.isDisabled()) {
                enabledArmies++;
                // All we need is one enabled army
                break;
            }
        }

        if (enabledArmies == 0 && !MULOnlyOps) {
            CampaignMain.campaignMain.toUser("AM:You must have at least 1 enabled army to activate.",
                  Username,
                  true);
            return;
        }

        // check for empty armies, pilotless units
        for (mekwars.server.campaign.SArmy currA : p.getArmies()) {

            if (currA.getAmountOfUnits() == 0 && !MULOnlyOps) {
                CampaignMain.campaignMain.toUser("AM:You may not activate with empty armies.", Username, true);
                return;
            }

            if (currA.hasPilotWithTooManySkills()) {
                CampaignMain.campaignMain.toUser("AM:Army #" +
                                                       currA.getID() +
                                                       " has a pilot with too many pilot skills, you may not go active.",
                      Username,
                      true);
                return;
            }

            for (Unit currU : currA.getUnits()) {

                if (currU.hasVacantPilot()) {
                    CampaignMain.campaignMain.toUser("AM:You may not activate with pilotless units!",
                          Username,
                          true);
                    return;
                }
            }

        }

        if (!CampaignMain.campaignMain.getBooleanConfig("allowGoingActiveWithoutUnitCommanders") &&
                  hasCommanderlessUnits(p.getArmies())) {
            CampaignMain.campaignMain.toUser("AM:You may not activate with armies lacking unit commanders!",
                  Username,
                  true);
            return;
        }

        for (SArmy army : p.getArmies()) {
            Optional<String> refusal = RepairShop.getRefusal(army);
            if (refusal.isPresent()) {
                CampaignMain.campaignMain.toUser("AM:" + refusal.get(), Username, true);
                return;
            }
        }

        // only units that keep their damage can be in a bad condition
        if (CampaignMain.campaignMain.isKeepingDamage()) {

            if (armiesContainEnginedUnit(p.getArmies())) {
                CampaignMain.campaignMain.toUser(
                      "AM:You may not activate with a cored or engine-disabled unit in an army.",
                      Username,
                      true);
                return;
            }

            if (armiesContainLeggedUnit(p.getArmies())) {
                CampaignMain.campaignMain.toUser("AM:You may not activate with a legless unit in an army.",
                      Username,
                      true);
                return;
            }

            if (p.hasRepairingUnits()) {
                CampaignMain.campaignMain.toUser(
                      "AM:You may not activate while units in your armies are undergoing repairs.",
                      Username,
                      true);
                return;
            }

            if (CampaignMain.campaignMain.isUsingAdvanceRepair() &&
                      CampaignMain.campaignMain.getBooleanConfig("UseSimpleRepair") &&
                      armiesDamagedUnits(p.getArmies())) {
                CampaignMain.campaignMain.toUser("AM:You may not activate while units in your armies have damage.",
                      Username,
                      true);
                return;
            }

            if (!CampaignMain.campaignMain.getBooleanConfig("AllowUnitsToActivateWithPartialBins") &&
                      armiesPartialAmmoBinUnits(p.getArmies())) {
                CampaignMain.campaignMain.toUser(
                      "AM:You may not activate while units in your armies have partial ammo bins.",
                      Username,
                      true);
                return;
            }

            if ((!CampaignMain.campaignMain.getBooleanConfig("AllowActivationWithDamagedUnits")) &&
                      this.armiesDamagedUnits(p.getArmies())) {
                CampaignMain.campaignMain.toUser("AM:You may not activate while units in your armies have damage.",
                      Username,
                      true);
                return;
            }
        }

        /*
         * We can now be sure that the player sending the command is not
         * active. Check him for unmaintained units and bar him from the
         * front if an unmaint is in an army.
         *
         * Might be cleaner to put this in Army as hasUnmaintainedUnits()
         * and call as needed, but this should be the only place this check
         * is currently done.
         */
        for (mekwars.server.campaign.SArmy currA : p.getArmies()) {
            for (Unit currUnit : currA.getUnits()) {
                if (currUnit.getStatus() == Unit.STATUS_UNMAINTAINED) {
                    CampaignMain.campaignMain.toUser(
                          "AM:You may not send armies containing unmaintained units to the front lines!",
                          Username,
                          true);
                    return;
                }
            }
        }

        if (p.getFreeBays() < 0 &&
                  CampaignMain.campaignMain.getIntegerConfig("MaxNegativeBaysForActivation") > -1 &&
                  ((p.getFreeBays() +
                          CampaignMain.campaignMain.getIntegerConfig("MaxNegativeBaysForActivation")) < 0)) {
            if (CampaignMain.campaignMain.isUsingAdvanceRepair()) {
                CampaignMain.campaignMain.toUser("AM:You may not activate with more than " +
                                                       CampaignMain.campaignMain.getIntegerConfig(
                                                             "MaxNegativeBaysForActivation") +
                                                       " negative bays!", Username, true);
            } else {
                CampaignMain.campaignMain.toUser("AM:You may not activate with more than " +
                                                       CampaignMain.campaignMain.getIntegerConfig(
                                                             "MaxNegativeBaysForActivation") +
                                                       " negative techs!", Username, true);
            }
            return;
        }

        int armyID = hasIllegalOpArmies(p, p.getArmies());

        if (armyID > -1) {
            CampaignMain.campaignMain.toUser("AM:Army #" +
                                                   armyID +
                                                   " is currently unable to launch or defend any ops!  You may not go active.",
                  Username,
                  true);
            return;
        }

        armyID = hasNoAttackOptions(p, p.getArmies());

        if (armyID > -1) {
            CampaignMain.campaignMain.toUser("AM:Army #" +
                                                   armyID +
                                                   " is currently unable to launch any attacks!  You may not go active.",
                  Username,
                  true);
            return;
        }

        // Check if the SOs have disabled activation while over unit limits
        if (CampaignMain.campaignMain.getBooleanConfig("DisableActivationIfOverHangarLimits") &&
                  p.isOverAnyUnitLimits()) {
            CampaignMain.campaignMain.toUser(
                  "AM: You have exceeded one or more hangar limits.  Activation is disabled until you get under those limits.",
                  Username,
                  true);
            return;
        }

        // @salient
        // Check if the SOs have disabled going active with unused mektokens
        if (CampaignMain.campaignMain.getBooleanConfig("FreeBuild_LimitGoActive") && p.hasUnusedMekTokens()) {
            CampaignMain.campaignMain.toUser("AM: To go active you must first finish creating your free meks.",
                  Username,
                  true);
            return;
        }

        // @salient
        // Check mini campaign settings
        // seperated out locked unit check so it can be used without mini campaigns.
        if (CampaignMain.campaignMain.getBooleanConfig("LockUnits")) {
            if (hasLockedUnitsInArmies(p.getArmies())) {
                p.toSelf("AM: To go active you must first remove locked units from your armies.");
                return;
            }
        }

        if (CampaignMain.campaignMain.getBooleanConfig("Enable_MiniCampaign")) {
            //handles all checks, resets currency, and msgs to player
            if (p.canActivateForMiniCampaign() == false) {
                return;
            }
        }

        if (CampaignMain.campaignMain.getBooleanConfig("Enable_BotPlayerInfo")) {
            //update json file for this player (used with discord bot)
            SPlayerToJSON.writeToFile(p);
        }

        if (CampaignMain.campaignMain.getBooleanConfig("Activate_Subfaction_Only")) {
            if (StringUtil.isNullOrEmpty(p.getSubFactionName())) {
                p.toSelf("AM: You must first join a subfaction before you can activate!");
                return;
            }
        }


        for (mekwars.server.campaign.SArmy army : p.getArmies()) {
            CampaignMain.campaignMain.getOpsManager().checkOperations(army, false);
        }

        // p.resetWeightedArmyNumber();
        p.getWeightedArmyNumber();

        // Start the Activity Jobs in Quartz to generate flu and components
        MWScheduler.getInstance()
              .activateUser(p.getName(), p.getWeightedArmyNumber(), p.getHouseFightingFor().getName());

        p.setActive(true);

        CampaignMain.campaignMain.toUser("AM:[!] You're on your way to the front lines.", Username, true);
        CampaignMain.campaignMain.sendPlayerStatusUpdate(p,
              !Boolean.parseBoolean(CampaignMain.campaignMain.getConfig("HideActiveStatus")));


        // set up a thread which will do an auto /c ca once the minactivetime expires
        int threadLenth = CampaignMain.campaignMain.getIntegerConfig("MinActiveTime") * 1000;
        mekwars.server.campaign.commands.CheckAttackThread caThread = new mekwars.server.campaign.commands.CheckAttackThread(
              p,
              threadLenth);
        caThread.start();

    }// end process()

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }

    @Override
    public String getSyntax() {
        return syntax;
    }

    private boolean hasCommanderlessUnits(java.util.Vector<mekwars.server.campaign.SArmy> armies) {
        // start Baruk Khazad!  20151108a
        boolean result = false;
        for (mekwars.server.campaign.SArmy army : armies) {
            if (army.getCommanders().size() == 0 && !army.isDisabled()) {
                result = true;
            }
        }
        return result;
        // end Baruk Khazad!  20151108a
    }

    /**
     * Method which returns a boolean indicating whether any unit in a set of armies has 3 engine crits.
     * <p>
     * Separate method, instead of inline in process(), so this can be moved into SPlayer easily if other code needs to
     * do engine checks.
     */
    private boolean armiesContainEnginedUnit(java.util.Vector<mekwars.server.campaign.SArmy> armies) {

        // loop though all units in all armies
        for (mekwars.server.campaign.SArmy army : armies) {
            java.util.Iterator<Unit> units = army.getUnits().iterator();
            while (units.hasNext()) {
                mekwars.server.campaign.SUnit unit = (mekwars.server.campaign.SUnit) units.next();
                if (UnitUtils.isCored(unit.getEntity()) || UnitAssessment.isInoperable(unit.getEntity())) {
                    return true;
                }
            }
        }

        // no 3-hit units found. return false.
        return false;
    }

    /**
     * Method which returns a boolean indicating whether any unit in a set of armies is missing a leg.
     * <p>
     * Separate method, instead of inline in process(), so this can be moved into SPlayer easily if other code needs to
     * do leglessness (sp?) checks.
     */
    private boolean armiesContainLeggedUnit(java.util.Vector<mekwars.server.campaign.SArmy> armies) {

        // loop though all units in all armies
        for (mekwars.server.campaign.SArmy army : armies) {
            java.util.Iterator<Unit> units = army.getUnits().iterator();
            while (units.hasNext()) {

                // check RL/LL on a standard mek
                mekwars.server.campaign.SUnit unit = (mekwars.server.campaign.SUnit) units.next();
                if (unit.getType() == Unit.MEK) {
                    if (unit.getEntity().getInternal(Mek.LOC_LEFT_LEG) <= 0) {
                        return true;
                    }
                    if (unit.getEntity().getInternal(Mek.LOC_RIGHT_LEG) <= 0) {
                        return true;
                    }
                }

                // check all 4 legs on a quad
                else if (unit.getType() == Unit.QUAD) {
                    if (unit.getEntity().getInternal(Mek.LOC_LEFT_LEG) <= 0) {
                        return true;
                    }
                    if (unit.getEntity().getInternal(Mek.LOC_RIGHT_LEG) <= 0) {
                        return true;
                    }
                    if (unit.getEntity().getInternal(Mek.LOC_LEFT_ARM) <= 0) {
                        return true;
                    }
                    if (unit.getEntity().getInternal(Mek.LOC_RIGHT_ARM) <= 0) {
                        return true;
                    }
                }
            }
        }

        // no 3-hit units found. return false.
        return false;
    }

    /**
     * Method which returns a boolean indicating whether any unit in a set of armies has any damage.
     * <p>
     * Separate method, instead of inline in process(), so this can be moved into SPlayer easily if other code needs to
     * do damaged unit checks.
     */
    private boolean armiesDamagedUnits(java.util.Vector<mekwars.server.campaign.SArmy> armies) {

        // loop though all units in all armies
        for (mekwars.server.campaign.SArmy army : armies) {
            java.util.Iterator<Unit> units = army.getUnits().iterator();
            while (units.hasNext()) {

                // check RL/LL on a standard mek
                mekwars.server.campaign.SUnit unit = (mekwars.server.campaign.SUnit) units.next();
                if (UnitAssessment.isDamaged(unit.getEntity())) {
                    return true;
                }
            }
        }

        // no 3-hit units found. return false.
        return false;
    }

    /**
     * This checks all the units in the army to see if they have partial ammo bins.
     *
     */
    private boolean armiesPartialAmmoBinUnits(java.util.Vector<mekwars.server.campaign.SArmy> armies) {

        // loop though all units in all armies
        for (mekwars.server.campaign.SArmy army : armies) {
            java.util.Iterator<Unit> units = army.getUnits().iterator();
            while (units.hasNext()) {

                mekwars.server.campaign.SUnit unit = (mekwars.server.campaign.SUnit) units.next();
                if (!UnitUtils.hasAllAmmo(unit.getEntity())) {
                    return true;
                }
            }
        }

        // no units with partial ammobins found. return false.
        return false;
    }

    private int hasIllegalOpArmies(mekwars.server.campaign.SPlayer player, java.util.Vector<mekwars.server.campaign.SArmy> armies) {

        for (mekwars.server.campaign.SArmy army : armies) {

            boolean canAttack = false;
            boolean canDefend = false;

            // check for legal attacks
            if (army.getLegalOperations().size() > 0) {
                canAttack = true;
            }

            // check for legal defense
            mekwars.server.campaign.operations.newopmanager.I_OperationManager manager = CampaignMain.campaignMain.getOpsManager();
            for (Operation op : manager.getOperations().values()) {
                if (manager.validateShortDefense(player, army, op, null) == null) {
                    canDefend = true;
                    break;
                }
            }

            if (!canAttack && !canDefend && !army.isDisabled()) {
                return army.getID();
            }
        }

        return -1;
    }

    private int hasNoAttackOptions(mekwars.server.campaign.SPlayer player, java.util.Vector<mekwars.server.campaign.SArmy> armies) {

        for (mekwars.server.campaign.SArmy army : armies) {

            boolean canAttack = false;
            boolean requireAttackCapable = CampaignMain.campaignMain.getBooleanConfig(
                  "RequireAttackCapableArmiesForActivation");

            // check for legal attacks
            if (army.getLegalOperations().size() > 0) {
                canAttack = true;
            }

            if (!canAttack && !army.isDisabled() && requireAttackCapable) {
                return army.getID();
            }
        }

        return -1;
    }

    /**
     * @author Salient see if any units in armies are locked, if so return true.
     *
     */
    private boolean hasLockedUnitsInArmies(java.util.Vector<mekwars.server.campaign.SArmy> armies) {
        for (mekwars.server.campaign.SArmy army : armies) {
            java.util.Iterator<Unit> units = army.getUnits().iterator();
            while (units.hasNext()) {
                mekwars.server.campaign.SUnit unit = (mekwars.server.campaign.SUnit) units.next();
                if (unit.isLocked()) {
                    return true;
                }
            }
        }
        return false;
    }

}// end activatecommand class
