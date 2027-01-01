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

/*
 * Created on 18.04.2004
 *
 */
package mekwars.server.campaign.pilot.skills;

import megamek.common.battleValue.BVCalculator;
import megamek.common.equipment.Mounted;
import megamek.common.equipment.WeaponType;
import megamek.common.units.Entity;
import mekwars.common.MegaMekPilotOption;
import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.server.campaign.CampaignMain;

/**
 * NOTE: This is a unofficial rule. Pilot gets a -1 to-hit bonus on all ballistic weapons (MGs, all ACs, Gaussrifles).
 *
 * @@author Torren (Jason Tighe)
 */
public class GunneryBallisticSkill extends SPilotSkill {

    public GunneryBallisticSkill(int id) {
        super(id, "Gunnery/Ballistic", "GB");
        setDescription(
              "NOTE: This is a unofficial rule. Pilot gets a -1 to-hit bonus on all ballistic weapons (MGs, all ACs, Gaussrifles).");
    }

    public GunneryBallisticSkill() {
        // TODO: replace with ReflectionProvider
    }

    @Override
    public void modifyPilot(Pilot pilot) {
        pilot.addMegaMekOption(new MegaMekPilotOption(GUNNERY_BALLISTIC_OPTION, true));
        // pilot.setBvMod(pilot.getBVMod() + 0.02);
    }

    @Override
    public int getChance(int unitType, Pilot pilot) {
        if (pilot.getSkills().has(this)) {
            return 0;
        }

        String chance = "chancefor" + getAbbreviation() + "for" + Unit.getTypeClassDesc(unitType);

        mekwars.server.campaign.SHouse house = CampaignMain.campaignMain.getHouseFromPartialString(pilot.getCurrentFaction());

        if (house == null) {
            return CampaignMain.campaignMain.getIntegerConfig(chance);
        }

        return house.getIntegerConfig(chance);
    }

    @Override
    public int getBVMod(Entity unit) {
        if (CampaignMain.campaignMain.getBooleanConfig("USEFLATGUNNERYBALLISTICMODIFIER")) {
            return getBVModFlat(unit);
        }
        //new bv cost for GunneryX and Weapon Specialist skills,
        //also known as "if it gets a 1 better gunnery with all its weapons then it should pay for the full level of gunnery"
        //the formula applies the "PilotBVSkillMultiplier" delta to (bv% of effected weapons verse all weapons)
        //parallel code is used in GunneryLaserSkill.java, GunneryMissileSkill.java, GunneryBallisticsSkill.java, and WeaponSpecialistSkill.java
        double sumWeaponBV = 0;
        double effectedWeaponBV = 0;
        double bvSkillDelta =
              BVCalculator.bvSkillMultiplier(unit.getCrew().getGunnery() - 1, unit.getCrew().getPiloting())
                    / BVCalculator.bvSkillMultiplier(unit.getCrew().getGunnery(), unit.getCrew().getPiloting());
        for (Mounted weapon : unit.getWeaponList()) {
            sumWeaponBV += weapon.getType().getBV(unit);
            if (weapon.getType().hasFlag(WeaponType.F_BALLISTIC) && !weapon.getType().hasFlag(WeaponType.F_AMS)) {
                effectedWeaponBV += weapon.getType().getBV(unit);
            }
        }
        //MWLogger.debugLog("bvSkillDelta=" + bvSkillDelta + " effectedWeaponBV=" + effectedWeaponBV +
        //		" sumWeaponBV=" + sumWeaponBV);
        return (int) (unit.calculateBattleValue(false, true) * (effectedWeaponBV / sumWeaponBV) * (bvSkillDelta - 1));
    }

    @Override
    public int getBVMod(Entity unit, mekwars.server.campaign.pilot.SPilot p) {
        return getBVMod(unit);
    }

    public int getBVModFlat(Entity unit) {
        int numberOfGuns = 0;
        int gunneryBallisticBVBaseMod = CampaignMain.campaignMain.getIntegerConfig("GunneryBallisticBaseBVMod");

        for (Mounted weapon : unit.getWeaponList()) {
            if (weapon.getType().hasFlag(WeaponType.F_BALLISTIC) && !weapon.getType().hasFlag(WeaponType.F_AMS)) {
                numberOfGuns++;
            }
        }
        return numberOfGuns * gunneryBallisticBVBaseMod;
    }
}
