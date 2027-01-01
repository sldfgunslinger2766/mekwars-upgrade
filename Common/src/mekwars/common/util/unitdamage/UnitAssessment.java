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

import jakarta.annotation.Nullable;
import megamek.common.CriticalSlot;
import megamek.common.SimpleTechLevel;
import megamek.common.battleArmor.BattleArmor;
import megamek.common.equipment.AmmoMounted;
import megamek.common.equipment.Mounted;
import megamek.common.units.Aero;
import megamek.common.units.Entity;
import megamek.common.units.EntityMovementMode;
import megamek.common.units.Infantry;
import megamek.common.units.Mek;
import megamek.common.units.ProtoMek;
import megamek.common.units.Tank;
import megamek.common.units.VTOL;
import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.chaos.PriceRules.Ware;
import mekwars.common.chaos.RepairRules.Condition;
import mekwars.common.chaos.RepairRules.DamagedUnit;
import mekwars.common.chaos.RepairRules.UnitKind;
import mekwars.common.util.UnitUtils;

/** Finds out how badly a unit of any type is damaged, so that the Repair Shop can give it a price. */
public final class UnitAssessment {
    private UnitAssessment() {}

    /**
     * @param unit a unit
     *
     * @return its damage, as the rules for prices need it
     */
    public static DamagedUnit assess(Entity unit) {
        return new DamagedUnit(getKind(unit), unit.getWeight(), countDamagedSuits(unit, false), hasClanTechnology(unit),
              isArmorDamaged(unit), getCondition(unit));
    }

    /**
     * @param unit a unit
     *
     * @return the part of its damage that a repair of only the armor removes
     */
    static DamagedUnit assessArmor(Entity unit) {
        boolean isRepairable = false;
        for (int location = 0; location < unit.locations(); location++) {
            isRepairable |= isArmorRepairable(unit, location);
        }
        return new DamagedUnit(getKind(unit), unit.getWeight(), countDamagedSuits(unit, true), hasClanTechnology(unit),
              isRepairable, Condition.INTACT);
    }

    /**
     * @param unit a unit, or {@code null} if MegaMek does not have it
     *
     * @return {@code true} if anything of it must be repaired; used ammunition is no damage
     */
    public static boolean isDamaged(@Nullable Entity unit) {
        if (unit == null) {
            return false;
        }
        // the first two also count a unit whose repair by technicians is not finished
        return UnitUtils.hasArmorDamage(unit) || UnitUtils.hasCriticalDamage(unit) || isArmorDamaged(unit)
                     || isStructureDamaged(unit);
    }

    /**
     * @param unit a unit, or {@code null} if MegaMek does not have it
     *
     * @return {@code true} if it cannot fight before it is repaired
     */
    public static boolean isInoperable(@Nullable Entity unit) {
        return switch (unit) {
            case null -> false;
            case Mek mek -> !UnitUtils.canStartUp(mek) || (mek.getInternal(Mek.LOC_CENTER_TORSO) <= 0);
            case Tank tank -> isHullDestroyed(tank);
            case Aero aero -> (aero.getSI() <= 0) || (aero.getEngineHits() >= aero.getMaxEngineHits());
            case ProtoMek protoMek -> (protoMek.getInternal(ProtoMek.LOC_TORSO) <= 0)
                                            || (protoMek.getInternal(ProtoMek.LOC_HEAD) <= 0);
            case BattleArmor battleArmor -> battleArmor.getNumberActiveTroopers() == 0;
            case Infantry infantry -> infantry.getInternal(0) <= 0;
            default -> false;
        };
    }

    /** A vehicle can lose its turrets or its rotor without being destroyed. */
    private static boolean isHullDestroyed(Tank tank) {
        for (int location = 0; location < tank.locations(); location++) {
            boolean isTurret = (location == tank.getLocTurret()) || (location == tank.getLocTurret2());
            boolean isRotor = (tank instanceof VTOL) && (location == VTOL.LOC_ROTOR);
            if (!isTurret && !isRotor && isInternalDamaged(tank, location) && (tank.getInternal(location) <= 0)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param unit a unit
     *
     * @return the number of missing troopers of conventional infantry, which are replaced and not repaired; otherwise 0
     */
    static int countMissingTroopers(Entity unit) {
        if (getKind(unit) != UnitKind.INFANTRY) {
            return 0;
        }
        return Math.max(unit.getTotalOInternal() - unit.getTotalInternal(), 0);
    }

    private static UnitKind getKind(Entity unit) {
        return switch (unit) {
            case Tank ignored -> UnitKind.VEHICLE;
            case BattleArmor ignored -> UnitKind.BATTLE_ARMOR;
            case ProtoMek ignored -> UnitKind.PROTOMEK;
            case Infantry ignored -> UnitKind.INFANTRY;
            case Aero aero when aero.isLargeCraft() -> UnitKind.LARGE_CRAFT;
            default -> UnitKind.MEK;
        };
    }

    /**
     * Describes a unit for the prices of buying and selling.
     *
     * @param unit the unit; its BV counts as it is now, so give an undamaged one if damage must not matter
     *
     * @return what decides its price
     */
    public static Ware getWare(Entity unit) {
        return new Ware(getKind(unit), unit.getWeight(), countTroopers(unit), unit.calculateBattleValue(true, true),
              hasClanTechnology(unit), unit.getStaticTechLevel() == SimpleTechLevel.INTRO);
    }

    /**
     * @param unit a unit
     *
     * @return the number of suits of battle armor, otherwise 0
     */
    public static int countTroopers(Entity unit) {
        return (unit instanceof BattleArmor armor) ? armor.getSquadSize() : 0;
    }

    /**
     * @param unit a unit
     *
     * @return the kind of personnel that it needs
     */
    public static Crew getCrew(Entity unit) {
        return switch (getKind(unit)) {
            case MEK -> (unit instanceof Aero) ? Crew.FIGHTER_PILOT : Crew.MEK_PILOT;
            case LARGE_CRAFT -> Crew.FIGHTER_PILOT;
            case VEHICLE -> Crew.VEHICLE_CREW;
            case BATTLE_ARMOR -> Crew.BATTLE_ARMOR;
            case PROTOMEK -> Crew.PROTOMEK_PILOT;
            case INFANTRY -> getInfantryCrew(unit.getMovementMode());
        };
    }

    private static Crew getInfantryCrew(EntityMovementMode mode) {
        if (mode.isLegInfantry()) {
            return Crew.FOOT_INFANTRY;
        }
        return mode.isJumpInfantry() ? Crew.JUMP_INFANTRY : Crew.MOTORIZED_INFANTRY;
    }

    static boolean hasClanTechnology(Entity unit) {
        return unit.isClan() || unit.isMixedTech();
    }

    private static Condition getCondition(Entity unit) {
        if (isInoperable(unit)) {
            return Condition.DESTROYED;
        }
        boolean isStructureDamaged = isStructureDamaged(unit);
        // Without this, used ammunition would make a unit with a scratch in its armor crippled.
        boolean canBeCrippled = isStructureDamaged || ((unit instanceof Tank) && isArmorDamaged(unit)
                                                             && isArmorGone(unit));
        if (canBeCrippled && isCrippled(unit)) {
            return Condition.CRIPPLED;
        }
        return isStructureDamaged ? Condition.DAMAGED : Condition.INTACT;
    }

    private static boolean isCrippled(Entity unit) {
        if (unit instanceof ProtoMek) {
            // MegaMek counts weapons without ammunition, too
            return !unit.getWeaponList().isEmpty() && unit.getWeaponList().stream().allMatch(SystemDamage::isDestroyed);
        }
        // the crew is healed, not repaired
        return unit.isCrippled(false);
    }

    private static boolean isArmorGone(Entity unit) {
        for (int location = 0; location < unit.locations(); location++) {
            if (isArmorDamaged(unit, location, false) && (unit.getArmor(location) <= 0)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isArmorDamaged(Entity unit) {
        for (int location = 0; location < unit.locations(); location++) {
            if (isAnyArmorDamaged(unit, location)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isAnyArmorDamaged(Entity unit, int location) {
        return isArmorDamaged(unit, location, false)
                     || (unit.hasRearArmor(location) && isArmorDamaged(unit, location, true));
    }

    /**
     * @param unit     a unit
     * @param location one of its locations
     * @param isRear   {@code true} for the armor of the back
     *
     * @return {@code true} if armor is missing there
     */
    static boolean isArmorDamaged(Entity unit, int location, boolean isRear) {
        int original = unit.getOArmor(location, isRear);
        return (original > 0) && (unit.getArmor(location, isRear) < original);
    }

    /**
     * @param unit     a unit
     * @param location one of its locations
     *
     * @return {@code true} if internal structure is missing there
     */
    static boolean isInternalDamaged(Entity unit, int location) {
        int original = unit.getOInternal(location);
        return (original > 0) && (unit.getInternal(location) < original);
    }

    /**
     * @param unit     a unit
     * @param location one of its locations
     *
     * @return {@code true} if armor is missing there and the structure below it is whole enough to hold new armor
     */
    static boolean isArmorRepairable(Entity unit, int location) {
        return isAnyArmorDamaged(unit, location) && !isInternalDamaged(unit, location);
    }

    /**
     * @param unit a unit
     *
     * @return {@code true} if its structure, a component or a system is damaged
     */
    public static boolean isStructureDamaged(Entity unit) {
        for (int location = 0; location < unit.locations(); location++) {
            if (isInternalDamaged(unit, location)) {
                return true;
            }
            for (int index = 0; index < unit.getNumberOfCriticalSlots(location); index++) {
                CriticalSlot slot = unit.getCritical(location, index);
                if ((slot != null) && (slot.isDamaged() || slot.isBreached())) {
                    return true;
                }
            }
        }
        return !SystemDamage.get(unit).isEmpty();
    }

    private static int countDamagedSuits(Entity unit, boolean isOnlyArmor) {
        if (!(unit instanceof BattleArmor)) {
            return 0;
        }
        int count = 0;
        for (int suit = BattleArmor.LOC_TROOPER_1; suit < unit.locations(); suit++) {
            boolean isDamaged = isOnlyArmor ? isArmorRepairable(unit, suit)
                                      : (isAnyArmorDamaged(unit, suit) || isInternalDamaged(unit, suit));
            count += isDamaged ? 1 : 0;
        }
        // equipment of the whole squad belongs to no suit
        return ((count == 0) && !isOnlyArmor && isStructureDamaged(unit)) ? 1 : count;
    }

    /**
     * @param bin an ammunition bin
     *
     * @return {@code true} if it can be filled; a destroyed bin must be repaired first
     */
    static boolean isFillable(AmmoMounted bin) {
        Mounted<?> mounted = bin;
        return !mounted.isInoperable() && (bin.getUsableShotsLeft() < UnitRestorer.getFullShots(bin));
    }
}
