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

import megamek.common.battleArmor.BattleArmor;
import megamek.common.equipment.AmmoMounted;
import megamek.common.equipment.AmmoType;
import megamek.common.equipment.Mounted;
import megamek.common.units.Entity;
import mekwars.common.util.MunitionUtils;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.RepairShop;

/**
 * Changes the kind and amount of ammunition of a unit, by the location of the ammunition.
 */
public class SetUnitAmmoCommand implements Command {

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

        int unitid = 0;// ID# of the mek which is to set ammo change
        int weaponType = 0;// Standard weapon
        String ammoName = ""; // Standard Ammo
        int weaponLocation = 0; // starting position for weapon
        int shots = 100; // more then 0 0 = dumpped ammo
        int shotsLeft = 0;
        boolean hotloaded = false;
        mekwars.server.campaign.SUnit unit = null;
        mekwars.server.campaign.SHouse faction = null;
        Entity en = null;
        boolean usingCrits = CampaignMain.campaignMain.getBooleanConfig("UsePartsRepair");

        try {
            unitid = Integer.parseInt(command.nextToken());
            weaponLocation = Integer.parseInt(command.nextToken());
            weaponType = Integer.parseInt(command.nextToken());
            ammoName = command.nextToken();
            shots = Integer.parseInt(command.nextToken());
            hotloaded = Boolean.parseBoolean(command.nextToken());
            unit = p.getUnit(unitid);
            faction = p.getMyHouse();
            en = unit.getEntity();
        } catch (NumberFormatException ex) {
            CampaignMain.campaignMain.toUser(
                  "AM:SetUnitAmmo command failed. Check your input. It should be something like this: /c setUnitAmmo#unitid#weaponlocation#weaponType#ammoname#rounds",
                  Username,
                  true);
            return;
        } catch (Exception e) {
            return;
        }

        int location = 0;
        AmmoMounted mWeapon = null;

        for (AmmoMounted Weapon : en.getAmmo()) {
            if (location == weaponLocation) {
                mWeapon = Weapon;
                break;
            }
            location++;
        }

        if (mWeapon == null) {
            return;
        }

        AmmoType currAmmo = mWeapon.getType();
        AmmoType at = unit.getEntityAmmo(AmmoType.AmmoTypeEnum.fromIndex(weaponType), ammoName);

        if (mWeapon.isHotLoaded() != hotloaded) {
            mWeapon.setHotLoad(hotloaded);
            unit.setEntity(en);
            p.setSave();
            String result = at.getName() + "(" + en.getLocationAbbr(mWeapon.getLocation()) + ")";
            if (hotloaded) {
                result += " hot-loaded.";
            } else {
                result += " safties engaged.";
            }
            CampaignMain.campaignMain.toUser(result, Username);
            CampaignMain.campaignMain.toUser("PL|UU|" + unit.getId() + "|" + unit.toClientText(),
                  Username,
                  false);
        }

        shotsLeft = mWeapon.getUsableShotsLeft();

        if (currAmmo.getInternalName().equalsIgnoreCase(at.getInternalName()) && (shots == shotsLeft)) {
            return;
        }

        if (shots == 0) {// dumping ammo

            if (usingCrits) {
                p.updatePartsCache(currAmmo.getInternalName(), mWeapon.getUsableShotsLeft());
            }

            mWeapon.changeAmmoType(at);
            mWeapon.setShotsLeft(0);

            unit.setEntity(en);
            p.setSave();

            // Don't have to set BV to 0 and recalculate in this class -
            // unit.toClientText() does it for us.
            CampaignMain.campaignMain.toUser("PL|UU|" + unit.getId() + "|" + unit.toClientText(),
                  Username,
                  false);
            p.checkAndUpdateArmies(unit);
            CampaignMain.campaignMain.toUser("AM:Ammo dumped. BV Recalculated", Username, true);
            return;
        }

        if (CampaignMain.campaignMain.isUsingRepairShop()) {
            RepairShop.changeLoad(p, unit, mWeapon, at);
            return;
        }

        // dont make players confirm the command on a server which doesnt charge
        // for ammo
        double ammoCharge = CampaignMain.campaignMain.getAmmoCost(at.getInternalName());

        if (MunitionUtils.isBanned(CampaignMain.campaignMain.getServerBannedAmmo(), at) ||
                  MunitionUtils.isBanned(faction.getBannedAmmo(), at) ||
                  ((ammoCharge < 0) && !usingCrits)) {
            CampaignMain.campaignMain.toUser(
                  "AM:<font color=green>Quartermaster Command regretfully informs you that " +
                        at.getName() +
                        " is out of stock.</font>",
                  Username,
                  true);
            return;
        }

        String strConfirm = "";
        if (command.hasMoreTokens()) {
            strConfirm = command.nextToken();
        }

        if ((ammoCharge > 0) || usingCrits) {

            int refillShots = at.getShots();

            if (MunitionUtils.hasOwnShotCount(mWeapon)) {
                refillShots = mWeapon.getOriginalShots();
            }

            if (unit.getEntity() instanceof BattleArmor) {
                refillShots = getWeaponRefillShots(unit, mWeapon);
            }

            if (!currAmmo.getInternalName().equalsIgnoreCase(at.getInternalName())) {
                shotsLeft = 0;
            }

            // nothing to refill so just return
            if (shotsLeft == refillShots) {
                return;
            }
            int fullMagazine = refillShots;
            // Single shot weapons should only cost 1 shot.
            if (mWeapon.getLocation() == Entity.LOC_NONE) {
                refillShots = 1;
            }// Partial Reloads
            else {
                refillShots -= shotsLeft;
                ammoCharge *= refillShots;
            }

            int loc = 0;
            if (mWeapon.getLocation() == Entity.LOC_NONE) {
                // oneshot weapons don't have a location of their own
                Mounted linkedBy = mWeapon.getLinkedBy();
                loc = linkedBy.getLocation();
            } else {
                loc = mWeapon.getLocation();
            }

            if (usingCrits) {
                ammoCharge = 0;
                // unload all of old ammo
                p.updatePartsCache(currAmmo.getInternalName(), mWeapon.getUsableShotsLeft());
                // The old rounds are in the store now, so the whole bin is filled from there.
                int neededRounds = (mWeapon.getLocation() == Entity.LOC_NONE) ? 1 : fullMagazine;
                int newAmmoAmount = p.getPartsAmount(at.getInternalName());

                if (p.getAutoReorder() && (newAmmoAmount < neededRounds)) {
                    String newCommand = at.getInternalName() + "#" + (neededRounds - newAmmoAmount);
                    CampaignMain.campaignMain.getServerCommands()
                          .get("BUYPARTS")
                          .process(new java.util.StringTokenizer(newCommand, "#"), Username);
                    newAmmoAmount = p.getPartsAmount(at.getInternalName());
                }

                if (newAmmoAmount == 0) {
                    String result = "After unloading " +
                                          currAmmo.getDesc() +
                                          "(" +
                                          en.getLocationAbbr(loc) +
                                          ") from unit #" +
                                          unit.getId() +
                                          " " +
                                          unit.getModelName() +
                                          " your techs realize you do not have any " +
                                          at.getDesc() +
                                          " to reload with!";
                    CampaignMain.campaignMain.toUser(result, Username);
                } else if (newAmmoAmount < neededRounds) {
                    String result = "After unloading " +
                                          currAmmo.getDesc() +
                                          "(" +
                                          en.getLocationAbbr(loc) +
                                          ") from unit #" +
                                          unit.getId() +
                                          " " +
                                          unit.getModelName() +
                                          " your techs realize you only had " +
                                          newAmmoAmount +
                                          " rounds of " +
                                          at.getDesc() +
                                          " to reload with!";
                    CampaignMain.campaignMain.toUser(result, Username);
                } else {
                    CampaignMain.campaignMain.toUser("AM:Ammo set for " +
                                                           unit.getModelName() +
                                                           " (#" +
                                                           unit.getId() +
                                                           ").", Username, true);
                    newAmmoAmount = neededRounds;
                }
                p.updatePartsCache(at.getInternalName(), -newAmmoAmount);
                mWeapon.changeAmmoType(at);
                mWeapon.setShotsLeft(newAmmoAmount);
                unit.setEntity(en);
                p.setSave();
                p.checkAndUpdateArmies(unit);
                CampaignMain.campaignMain.toUser("PL|UU|" + unit.getId() + "|" + unit.toClientText(),
                      Username,
                      false);

                CampaignMain.campaignMain.toUser("AM:Ammo set for " +
                                                       unit.getModelName() +
                                                       " (#" +
                                                       unit.getId() +
                                                       ").", Username, true);
                return;
            }
            int cost = (int) Math.ceil(ammoCharge);

            // check the confirmation
            if (!strConfirm.equals("CONFIRM")) {
                String result = "AM:Quartermaster command will charge you " +
                                      CampaignMain.campaignMain.moneyOrFluMessage(true, false, cost) +
                                      " to change the load out on #" +
                                      unit.getId() +
                                      " " +
                                      unit.getModelName() +
                                      "<br>from " +
                                      currAmmo.getDesc() +
                                      "(" +
                                      en.getLocationAbbr(loc) +
                                      " " +
                                      shotsLeft +
                                      "/" +
                                      fullMagazine +
                                      ") to " +
                                      at.getDesc() +
                                      "(" +
                                      refillShots +
                                      "/" +
                                      refillShots +
                                      ").";
                result += "<br><a href=\"MEKWARS/c setunitammo#" +
                                unitid +
                                "#" +
                                weaponLocation +
                                "#" +
                                weaponType +
                                "#" +
                                ammoName +
                                "#" +
                                fullMagazine +
                                "#" +
                                hotloaded +
                                "#CONFIRM";
                result += "\">Click here to change the ammo.</a>";
                CampaignMain.campaignMain.toUser(result, Username, true);
                return;
            }

            if (p.getMoney() < cost) {
                CampaignMain.campaignMain.toUser("AM:Changing ammo costs " +
                                                       CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                             false,
                                                             cost,
                                                             false) +
                                                       ", but you only have " +
                                                       p.getMoney() +
                                                       ".", Username, true);
                return;
            }

            p.addMoney(-cost);
        }// end else(check for confirmation)

        mWeapon.changeAmmoType(at);
        unit.setEntity(en);
        p.setSave();
        p.checkAndUpdateArmies(unit);
        CampaignMain.campaignMain.toUser("PL|UU|" + unit.getId() + "|" + unit.toClientText(), Username, false);

        CampaignMain.campaignMain.toUser("AM:Ammo set for " + unit.getModelName() + " (#" + unit.getId() + ").",
              Username,
              true);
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

    private int getWeaponRefillShots(mekwars.server.campaign.SUnit unit, Mounted weapon) {
        int shots = 0;

        if (weapon.getLocation() == Entity.LOC_NONE) {
            return 1;
        }

        Entity tempEnt = mekwars.server.campaign.SUnit.loadMech(unit.getUnitFilename());

        for (Mounted ammoWeapon : tempEnt.getWeaponList()) {
            if (ammoWeapon.equals(weapon)) {
                shots = ammoWeapon.getUsableShotsLeft();
                break;
            }
        }

        return shots;
    }
}// end SetMaintainedCommand class
