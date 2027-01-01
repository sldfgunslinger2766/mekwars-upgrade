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


import megamek.common.equipment.AmmoType;
import megamek.common.equipment.Mounted;
import megamek.common.units.Entity;
import mekwars.common.util.MunitionUtils;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.RepairShop;

/**
 * Reloads all ammunition of a unit. The player pays with money or, on servers that use them, with spare parts.
 */
public class ReloadAllAmmoCommand implements Command {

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

        int unitid = 0;//ID# of the mek which is to set ammo change

        try {
            unitid = Integer.parseInt(command.nextToken());
        } catch (NumberFormatException ex) {
            CampaignMain.campaignMain.toUser(
                  "AM:ReloadAllAmmo command failed. Check your input. It should be something like this: /c reloadAllAmmo#unitid",
                  Username,
                  true);
            return;
        }

        mekwars.server.campaign.SUnit unit = Answers.findUnit(p, unitid, Username);
        if (unit == null) {
            return;
        }
        if (CampaignMain.campaignMain.isUsingRepairShop()) {
            RepairShop.order(p, unit, RepairShop.Service.REARM, -1);
            return;
        }
        Entity en = unit.getEntity();
        int cost = 0;
        int refillShots = 0;
        double ammoCharge = 0;

        if (!CampaignMain.campaignMain.getBooleanConfig("UsePartsRepair")) {

            for (Mounted ammo : en.getAmmo()) {

                AmmoType baseAmmo = (AmmoType) ammo.getType();

                refillShots = baseAmmo.getShots();
                if (MunitionUtils.hasOwnShotCount(ammo)) {
                    // Capital Weapon
                    refillShots = ammo.getOriginalShots();
                }
                ammoCharge = CampaignMain.campaignMain.getAmmoCost(baseAmmo.getInternalName());
                if (ammoCharge < 0) {
                    continue;
                }
                //Single shot weapons should only cost 1 shot
                if (ammo.getLocation() == Entity.LOC_NONE) {
                    refillShots = 1;
                }//Partial Reloads
                else if (refillShots != ammo.getUsableShotsLeft()) {
                    refillShots -= ammo.getUsableShotsLeft();

                } else {
                    continue;
                }
                ammoCharge *= refillShots;
                cost = (int) (cost + ammoCharge);
            }

            if (cost > p.getMoney()) {
                CampaignMain.campaignMain.toUser("AM:You do not have enough to fully reload Unit #" +
                                                       unit.getId() +
                                                       ". It would cost " +
                                                       CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                             false,
                                                             cost), Username);
                return;
            }

            for (Mounted ammo : en.getAmmo()) {

                AmmoType baseAmmo = (AmmoType) ammo.getType();

                //Do not refill banned ammo
                ammoCharge = CampaignMain.campaignMain.getAmmoCost(baseAmmo.getInternalName());
                if (ammoCharge < 0) {
                    continue;
                }

                refillShots = baseAmmo.getShots();
                if (MunitionUtils.hasOwnShotCount(ammo)) {
                    refillShots = ammo.getOriginalShots();
                }

                //Single shot weapons should only cost 1 short i.e. total shots = 10 then price is 1/10th minium 1.
                if (ammo.getLocation() == Entity.LOC_NONE) {
                    refillShots = 1;
                } else if (baseAmmo.getAmmoType() == AmmoType.AmmoTypeEnum.ROCKET_LAUNCHER) {
                    refillShots = 1;
                }
                ammo.setShotsLeft(refillShots);
            }
        } else {
            for (Mounted ammo : en.getAmmo()) {
                AmmoType baseAmmo = (AmmoType) ammo.getType();
                //ammo.changeAmmoType(baseAmmo);
                refillShots = baseAmmo.getShots();
                if (MunitionUtils.hasOwnShotCount(ammo)) {
                    refillShots = ammo.getOriginalShots();
                }
                int ammoAmount = 0;

                if (((ammo.getLocation() == Entity.LOC_NONE) ||
                           (baseAmmo.getAmmoType() == AmmoType.AmmoTypeEnum.ROCKET_LAUNCHER))
                          && (ammo.getUsableShotsLeft() != 1)) {
                    ammoAmount = 1;
                    refillShots = 1;
                } else if (refillShots != ammo.getUsableShotsLeft()) {
                    ammoAmount = (refillShots - ammo.getUsableShotsLeft());
                    if (p.getPartsAmount(baseAmmo.getInternalName()) < ammoAmount) {

                        if (p.getAutoReorder()) {
                            String newCommand = baseAmmo.getInternalName() + "#" + ammoAmount;
                            CampaignMain.campaignMain.getServerCommands()
                                  .get("BUYPARTS")
                                  .process(new java.util.StringTokenizer(newCommand, "#"), Username);
                        }
                        ammoAmount = p.getPartsAmount(baseAmmo.getInternalName());
                    }
                    refillShots = ammoAmount + ammo.getUsableShotsLeft();
                } else {
                    continue;
                }
                p.updatePartsCache(baseAmmo.getInternalName(), -ammoAmount);
                ammo.setShotsLeft(refillShots);
            }


        }
        //unit.toString() sent's BV to zero and recalculates, so we don't need to do it in this Command class.
        CampaignMain.campaignMain.toUser("PL|UU|" + unit.getId() + "|" + unit.toClientText(), Username, false);

        p.addMoney(-cost);
        CampaignMain.campaignMain.toUser("AM:Ammo set for " +
                                               unit.getModelName() +
                                               " (#" +
                                               unit.getId() +
                                               ") at a cost of " +
                                               CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                     false,
                                                     cost), Username, true);

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}//end SetMaintainedCommand class
