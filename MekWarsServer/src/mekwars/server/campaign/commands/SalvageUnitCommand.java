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
 * MekWars - Copyright (C) 2007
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
 * Created on 03.28.2007
 *
 */
package mekwars.server.campaign.commands;

import megamek.common.CriticalSlot;
import megamek.common.equipment.Mounted;
import megamek.common.units.Entity;
import megamek.common.units.Mek;
import megamek.common.units.Tank;
import megamek.logging.MMLogger;
import mekwars.common.Unit;
import mekwars.common.util.UnitUtils;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.util.RepairTrackingThread;

/**
 * @author Torren (Jason Tighe)
 * @author Kestrel this parses out what the User wants salvaged on thier unit and sends that data to the repair thread
 */
public class SalvageUnitCommand implements Command {
    private static final MMLogger LOGGER = MMLogger.create(SalvageUnitCommand.class);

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
            int techType = Integer.parseInt(command.nextToken());
            boolean sendDialogUpdate = Boolean.parseBoolean(command.nextToken());

            mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);
            mekwars.server.campaign.SUnit unit = player.getUnit(unitID);
            Entity entity = unit.getEntity();
            String salvageMessage = "";
            int tabLocation = location;
            int cost = CampaignMain.campaignMain.getRepairCost(entity, location, slot, techType, armor, 0, true);

            if ((unit.getType() != Unit.MEK) && (unit.getType() != Unit.VEHICLE)) {
                CampaignMain.campaignMain.toUser(
                      "AM:Sorry you can only salvage components from meks and vehicles.",
                      Username);
                return;
            }

            if (player.isUnitInLockedArmy(unitID)) {
                CampaignMain.campaignMain.toUser(
                      "FSM|Sorry but that unit is currently in combat and may not be worked on.",
                      Username,
                      false);
                return;
            }

            if (cost > player.getMoney()) {
                CampaignMain.campaignMain.toUser("FSM|You do not have enough " +
                                                       CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                             false,
                                                             -cost) +
                                                       " to salvage this location.", Username, false);
                return;
            }

            if ((player.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_ACTIVE) &&
                      (player.getAmountOfTimesUnitExistsInArmies(unitID) > 0)) {
                CampaignMain.campaignMain.toUser(
                      "FSM|You may not work on that unit while it is in an active army.",
                      Username,
                      false);
                return;
            }

            /*
             * by Kestrel Do not allow users to salvage fresh units if the
             * option is enabled.
             */
            if (CampaignMain.campaignMain.getBooleanConfig("DisallowFreshUnitSalvage") &&
                      !(UnitUtils.hasArmorDamage(entity)) &&
                      !UnitUtils.hasCriticalDamage(entity)) {
                CampaignMain.campaignMain.toUser("FSM|You may not salvage undamaged units.", Username, false);
                return;
            }

            int numberOfTechs = 1;

            if (techType < UnitUtils.TECH_PILOT) {
                numberOfTechs = player.getAvailableTechs().elementAt(techType);
            }

            if ((techType == UnitUtils.TECH_PILOT) &&
                      (unit.getPilot() != null) &&
                      (unit.getLastCombatPilot() != unit.getPilot().getPilotId())) {
                CampaignMain.campaignMain.toUser("FSM|" +
                                                       unit.getPilot().getName() +
                                                       " refuses to work on a unit he does not remember damaging himself!",
                      Username,
                      false);
                return;
            }

            if (numberOfTechs <= 0) {
                CampaignMain.campaignMain.toUser("FSM|You do not have any " +
                                                       UnitUtils.techDescription(techType) +
                                                       " techs to do this salvage job!", Username, false);
                return;
            }

            salvageMessage = UnitUtils.getSalvageMessage(entity, tabLocation, slot, armor);
            if (salvageMessage.length() > 0) {
                CampaignMain.campaignMain.toUser("FSM|" + salvageMessage, Username, false);
                return;
            }

            if (armor) {
                boolean rear = false;

                // External armor
                if (slot < UnitUtils.LOC_INTERNAL_ARMOR) {

                    if (entity instanceof Tank) {
                        rear = false;
                    } else {
                        switch (location) {
                            case UnitUtils.LOC_CENTER_TORSOR:
                                tabLocation = UnitUtils.LOC_CENTER_TORSO;
                                rear = true;
                                break;
                            case UnitUtils.LOC_LTR:
                                tabLocation = UnitUtils.LOC_LT;
                                rear = true;
                                break;
                            case UnitUtils.LOC_RTR:
                                tabLocation = UnitUtils.LOC_RT;
                                rear = true;
                                break;
                            default:
                                if (slot == UnitUtils.LOC_REAR_ARMOR) {
                                    rear = true;
                                } else {
                                    rear = false;
                                }
                                break;
                        }
                    }

                    if (rear) {
                        salvageMessage = "Work has begun on the external armor(" +
                                               entity.getLocationAbbr(tabLocation) +
                                               "r) of your " +
                                               entity.getShortNameRaw() +
                                               ".  <b>At a Cost of " +
                                               CampaignMain.campaignMain.moneyOrFluMessage(true, true, cost) +
                                               "</b>";
                    } else {
                        salvageMessage = "Work has begun on the external armor(" +
                                               entity.getLocationAbbr(tabLocation) +
                                               ") of your " +
                                               entity.getShortNameRaw() +
                                               ".  <b>At a Cost of " +
                                               CampaignMain.campaignMain.moneyOrFluMessage(true, true, cost) +
                                               "</b>";
                    }
                }// Internal armor
                else {
                    salvageMessage = "Work has begun on the internal structure(" +
                                           entity.getLocationAbbr(location) +
                                           ") of your " +
                                           entity.getShortNameRaw() +
                                           ".  <b>At a Cost of " +
                                           CampaignMain.campaignMain.moneyOrFluMessage(true, true, cost) +
                                           "</b>";
                }

            } else {
                CriticalSlot cs = entity.getCritical(location, slot);

                if (cs.getType() == CriticalSlot.TYPE_EQUIPMENT) {
                    Mounted mounted = cs.getMount();
                    salvageMessage = "Work has begun on the " +
                                           mounted.getName() +
                                           "(" +
                                           entity.getLocationAbbr(location) +
                                           ") for your " +
                                           entity.getShortNameRaw() +
                                           ".  <b>At a Cost of " +
                                           CampaignMain.campaignMain.moneyOrFluMessage(true, true, cost) +
                                           "</b>";
                }// end CS type if
                else {
                    if (UnitUtils.isEngineCrit(cs)) {
                        salvageMessage = "Work on your " +
                                               entity.getShortNameRaw() +
                                               "'s engine has begun.  <b>At a Cost of " +
                                               CampaignMain.campaignMain.moneyOrFluMessage(true, true, cost) +
                                               "</b>";
                    } else {
                        if (entity instanceof Mek) {
                            salvageMessage = "Work has begun on the " +
                                                   ((Mek) entity).getSystemName(cs.getIndex()) +
                                                   "(" +
                                                   entity.getLocationAbbr(location) +
                                                   ") for your " +
                                                   entity.getShortName() +
                                                   ".  <b>At a Cost of " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true, true, cost) +
                                                   "</b>";
                        }
                    }
                }// end CS type else

            }

            if (CampaignMain.campaignMain.getRTT().isBeingRepaired(unitID, location, slot, armor)) {
                CampaignMain.campaignMain.toUser(
                      "FSM|That section is already being worked on wait for the work to finish before starting again.",
                      Username,
                      false);
                return;
            }

            if (CampaignMain.campaignMain.getRTT().getState() == java.lang.Thread.State.TERMINATED) {
                CampaignMain.campaignMain.toUser(
                      "FSM|Sorry your repair order could not be processed, and the repair thread terminated. Staff was notified.",
                      Username,
                      false);
                LOGGER.error("NOTE: Repair Thread terminated! Use the restartrepairthread command to restart. If all else fails, reboot.");
                return;
            }
            if (techType == UnitUtils.TECH_PILOT) {
                unit.setPilotIsRepairing(true);
            }
            // charge them for the repair now.
            player.addMoney(-cost);
            player.setSave();
            CampaignMain.campaignMain.getRTT()
                  .getRepairList()
                  .add(RepairTrackingThread.Repair(player, unitID, armor, location, slot, techType, 0, 0, true));
            CampaignMain.campaignMain.toUser("FSM|" + salvageMessage, Username, false);
            CampaignMain.campaignMain.toUser("PL|UU|" + unitID + "|" + unit.toString(true), Username, false);

            // call the repair dialog again witht he new unit info set.
            if (sendDialogUpdate) {
                CampaignMain.campaignMain.toUser("ARD|" + unitID + "|true", Username, false);
            }
        } catch (Exception ex) {
            LOGGER.error("Unable to Process Salvage Unit Command!");
            LOGGER.error(ex, "");
        }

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

}// end SalvageUnitCommand
