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

package mekwars.common.util.unitdamage;

import java.util.function.Predicate;

import megamek.common.CriticalSlot;
import megamek.common.equipment.AmmoMounted;
import megamek.common.equipment.AmmoType;
import megamek.common.equipment.Mounted;
import megamek.common.units.Entity;
import mekwars.common.util.MunitionUtils;

/**
 * Repairs units of any type. The unit stays the same object and keeps what its player has chosen, such as the kind of
 * ammunition in each bin. Loading the unit from its file again would lose that.
 */
public final class UnitRestorer {
    private UnitRestorer() {}

    /**
     * Repairs everything. Ammunition bins that were destroyed are empty afterwards.
     *
     * @param unit the unit
     */
    public static void repairAll(Entity unit) {
        for (Mounted<?> mounted : unit.getEquipment()) {
            if ((mounted instanceof AmmoMounted) && mounted.isInoperable()) {
                mounted.setShotsLeft(0);
            }
            mounted.setHit(false);
            mounted.setDestroyed(false);
            mounted.setMissing(false);
            mounted.setBreached(false);
        }
        for (int location = 0; location < unit.locations(); location++) {
            for (int index = 0; index < unit.getNumberOfCriticalSlots(location); index++) {
                CriticalSlot slot = unit.getCritical(location, index);
                if (slot != null) {
                    slot.setHit(false);
                    slot.setDestroyed(false);
                    slot.setMissing(false);
                    slot.setBreached(false);
                }
            }
            if (UnitAssessment.isInternalDamaged(unit, location)) {
                unit.setInternal(unit.getOInternal(location), location);
            }
            repairArmor(unit, location);
        }
        SystemDamage.repair(unit);
        unit.setHasDamagedRHS(false);
        // counts the troopers that can shoot
        unit.applyDamage();
    }

    /**
     * Repairs only the armor. Locations with damaged structure cannot hold new armor and stay as they are.
     *
     * @param unit the unit
     */
    public static void repairArmor(Entity unit) {
        for (int location = 0; location < unit.locations(); location++) {
            if (UnitAssessment.isArmorRepairable(unit, location)) {
                repairArmor(unit, location);
            }
        }
    }

    private static void repairArmor(Entity unit, int location) {
        if (UnitAssessment.isArmorDamaged(unit, location, false)) {
            unit.setArmor(unit.getOArmor(location), location);
        }
        if (unit.hasRearArmor(location) && UnitAssessment.isArmorDamaged(unit, location, true)) {
            unit.setArmor(unit.getOArmor(location, true), location, true);
        }
    }

    /**
     * Fills the ammunition bins, except for destroyed ones.
     *
     * @param unit        the unit
     * @param isAvailable decides for each kind of ammunition whether the player can get it
     */
    public static void rearm(Entity unit, Predicate<AmmoType> isAvailable) {
        for (AmmoMounted bin : unit.getAmmo()) {
            if (UnitAssessment.isFillable(bin) && isAvailable.test(bin.getType())) {
                bin.setShotsLeft(getFullShots(bin));
            }
        }
    }

    /**
     * @param bin an ammunition bin
     *
     * @return the number of shots in it when it is full
     */
    public static int getFullShots(AmmoMounted bin) {
        // launchers with a single shot have no bin of their own, and this must be asked first
        if (bin.getLocation() == Entity.LOC_NONE) {
            return 1;
        }
        return MunitionUtils.hasOwnShotCount(bin) ? bin.getOriginalShots() : bin.getType().getShots();
    }
}
