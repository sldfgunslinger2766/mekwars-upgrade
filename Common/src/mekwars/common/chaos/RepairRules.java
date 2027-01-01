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

package mekwars.common.chaos;

import java.util.Map;

/**
 * What repairs and ammunition cost in support points (SP). Most prices depend on the tonnage and on the kind of damage, not
 * on its amount. The operator can change all numbers; those in percent are percent of the tonnage or of another price.
 *
 * @param armorPercent       the price for damaged armor
 * @param structurePercent   the price for damaged structure and components
 * @param crippledPercent    the price for a crippled unit
 * @param destroyedPercent   the price for a destroyed unit that can still be repaired
 * @param isArmorAdded       {@code true} if armor is paid in addition, {@code false} if only the highest price counts
 * @param clanPercent        the price for units with Clan or mixed technology, in percent of the normal one
 * @param vehiclePercent     the price for vehicles, in percent of that for a Mek
 * @param battleArmorPercent the price for battle armor, in percent of that for a Mek of its tonnage
 * @param suitPrice          the price for each damaged suit of battle armor; 0: by tonnage
 * @param protoMekPercent    the price for a ProtoMek with any damage; 0: like a Mek
 * @param largeCraftPercent  the price for DropShips and larger ships, in percent of that for a fighter of their tonnage
 * @param largeCraftMaximum  the highest price for such a ship; 0: no limit
 * @param repairWait              after which repairs a unit misses the next battle
 * @param isRearmedPerTon    {@code true} if each ton of ammunition costs something, {@code false} for one price for a unit
 * @param isArmorFirstAllowed {@code true} if players can repair only the armor of a unit that has other damage, too
 * @param introductoryAmmo   the price for introductory ammunition
 * @param standardAmmo       the price for standard ammunition
 * @param advancedAmmo       the price for advanced and experimental ammunition
 */
public record RepairRules(int armorPercent, int structurePercent, int crippledPercent, int destroyedPercent,
                          boolean isArmorAdded, int clanPercent, int vehiclePercent, int battleArmorPercent,
                          double suitPrice, int protoMekPercent, int largeCraftPercent,
                          int largeCraftMaximum, RepairWait repairWait, boolean isRearmedPerTon,
                          boolean isArmorFirstAllowed, int introductoryAmmo, int standardAmmo, int advancedAmmo) {
    /** The kinds of units with own prices. */
    public enum UnitKind {
        /** Meks and fighters. */
        MEK,
        /** DropShips, JumpShips, WarShips and space stations. Their tonnage would make them too expensive. */
        LARGE_CRAFT,
        /** Combat vehicles. */
        VEHICLE,
        /** Battle armor. */
        BATTLE_ARMOR,
        /** ProtoMeks. */
        PROTOMEK,
        /** Conventional infantry, which has nothing to repair: its troopers are healed. */
        INFANTRY
    }

    /** The damage of a unit apart from its armor. */
    public enum Condition {
        /** Structure and components are whole. */
        INTACT,
        /** Structure or components are damaged. */
        DAMAGED,
        /** The unit is crippled. */
        CRIPPLED,
        /** The unit was destroyed in the battle, but can be repaired. */
        DESTROYED
    }

    /** How advanced ammunition is. */
    public enum AmmoLevel {
        /** Introductory ammunition. */
        INTRODUCTORY,
        /** Standard ammunition. */
        STANDARD,
        /** Advanced and experimental ammunition. */
        ADVANCED
    }

    /**
     * A damaged unit.
     *
     * @param kind             the kind of unit
     * @param tonnage          its tonnage
     * @param damagedSuits     the number of damaged suits, for battle armor
     * @param isClan           {@code true} if it has Clan or mixed technology
     * @param isArmorDamaged   {@code true} if armor is missing
     * @param condition        its other damage
     */
    public record DamagedUnit(UnitKind kind, double tonnage, int damagedSuits, boolean isClan, boolean isArmorDamaged,
                              Condition condition) {}

    /**
     * @param unit the unit
     *
     * @return the SP for repairing everything; rounded up once, at the end
     */
    public int getRepairPrice(DamagedUnit unit) {
        if (!unit.isArmorDamaged() && (unit.condition() == Condition.INTACT)) {
            return 0;
        }
        double price = switch (unit.kind()) {
            case MEK -> getPriceByTonnage(unit);
            case LARGE_CRAFT -> (getPriceByTonnage(unit) * largeCraftPercent) / 100;
            case VEHICLE -> (getPriceByTonnage(unit) * vehiclePercent) / 100;
            case BATTLE_ARMOR -> (suitPrice > 0) ? (suitPrice * unit.damagedSuits())
                                       : ((getPriceByTonnage(unit) * battleArmorPercent) / 100);
            case PROTOMEK -> (protoMekPercent > 0) ? ((unit.tonnage() * protoMekPercent) / 100)
                                   : getPriceByTonnage(unit);
            case INFANTRY -> 0;
        };
        if (unit.isClan()) {
            price = (price * clanPercent) / 100;
        }
        if ((unit.kind() == UnitKind.LARGE_CRAFT) && (largeCraftMaximum > 0)) {
            price = Math.min(price, largeCraftMaximum);
        }
        // without the small number, the inexact result of a multiplication could cost a point more
        return Math.toIntExact((long) Math.ceil(price - 0.000001));
    }

    private double getPriceByTonnage(DamagedUnit unit) {
        int armor = unit.isArmorDamaged() ? armorPercent : 0;
        int other = switch (unit.condition()) {
            case INTACT -> 0;
            case DAMAGED -> structurePercent;
            case CRIPPLED -> crippledPercent;
            case DESTROYED -> destroyedPercent;
        };
        int percent = isArmorAdded ? (armor + other) : Math.max(armor, other);
        return (unit.tonnage() * percent) / 100;
    }

    /**
     * @param bins the number of tons that are not full, by the level of their ammunition
     *
     * @return the SP for filling all of them
     */
    public int getRearmPrice(Map<AmmoLevel, Integer> bins) {
        int sum = 0;
        int highest = 0;
        for (Map.Entry<AmmoLevel, Integer> entry : bins.entrySet()) {
            if (entry.getValue() > 0) {
                int price = switch (entry.getKey()) {
                    case INTRODUCTORY -> introductoryAmmo;
                    case STANDARD -> standardAmmo;
                    case ADVANCED -> advancedAmmo;
                };
                sum = Math.addExact(sum, Math.multiplyExact(price, entry.getValue()));
                highest = Math.max(highest, price);
            }
        }
        return isRearmedPerTon ? sum : highest;
    }
}
