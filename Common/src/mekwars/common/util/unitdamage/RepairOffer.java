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

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Predicate;

import jakarta.annotation.Nullable;
import megamek.common.SimpleTechLevel;
import megamek.common.equipment.AmmoMounted;
import megamek.common.equipment.AmmoType;
import megamek.common.units.Entity;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.PriceRules;
import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.chaos.RepairRules;
import mekwars.common.chaos.RepairRules.AmmoLevel;
import mekwars.common.chaos.RepairRules.Condition;
import mekwars.common.chaos.RepairRules.DamagedUnit;
import mekwars.common.chaos.RepairTime;

/**
 * What the Repair Shop can do for a unit, and its prices in support points (SP). The client shows the offer, and the server
 * calculates it again before it takes the points.
 *
 * @param repair everything that is damaged; empty if nothing is
 * @param armor  only the armor; empty if that is not possible, or no different from repairing everything
 * @param rearm  all ammunition bins that can be filled; empty if there are none
 * @param isWaitingAfterRepair {@code true} if the unit misses the next battle after the repair of everything
 * @param isWaitingAfterArmor  {@code true} if it does so after the repair of only its armor
 */
public record RepairOffer(OptionalInt repair, OptionalInt armor, OptionalInt rearm, boolean isWaitingAfterRepair,
                          boolean isWaitingAfterArmor) {
    /**
     * @param unit        a unit
     * @param rules       the rules of the campaign
     * @param isAvailable decides for each kind of ammunition whether the player can get it
     * @param time        the time for repairs between two battles of the same month, or {@code null} at any other time
     *
     * @return the offer, or empty if the campaign has no Repair Shop
     */
    public static Optional<RepairOffer> find(Entity unit, ChaosRules rules, Predicate<AmmoType> isAvailable,
          @Nullable RepairTime time) {
        DamagedUnit damage = UnitAssessment.assess(unit);
        boolean isRepairPossible = (time == null) || time.isCompleteRepairPossible(damage);
        return rules.getRepairs().map(repairs -> new RepairOffer(
              isRepairPossible ? getRepairPrice(unit, repairs, rules.getTrooperPrices().orElseThrow())
                    : OptionalInt.empty(),
              getArmorPrice(unit, repairs), getRearmPrice(unit, repairs, isAvailable),
              rules.isWaitNeededFor(damage, unit.isOmni(), time),
              rules.isWaitNeededFor(UnitAssessment.assessArmor(unit), unit.isOmni(), time)));
    }

    /** @return {@code true} if the unit needs nothing */
    public boolean isEmpty() {
        return repair.isEmpty() && armor.isEmpty() && rearm.isEmpty();
    }

    private static OptionalInt getRepairPrice(Entity unit, RepairRules repairs, PriceRules prices) {
        if (!UnitAssessment.isDamaged(unit)) {
            return OptionalInt.empty();
        }
        int troopers = UnitAssessment.countMissingTroopers(unit);
        // all kinds of infantry have the same price
        int trooperPrice = prices.getHealingPrice(Crew.FOOT_INFANTRY, troopers, UnitAssessment.hasClanTechnology(unit));
        return OptionalInt.of(repairs.getRepairPrice(UnitAssessment.assess(unit)) + trooperPrice);
    }

    private static OptionalInt getArmorPrice(Entity unit, RepairRules repairs) {
        DamagedUnit armor = UnitAssessment.assessArmor(unit);
        boolean isOnlyArmor = UnitAssessment.assess(unit).condition() == Condition.INTACT;
        if (!repairs.isArmorFirstAllowed() || !armor.isArmorDamaged() || isOnlyArmor) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(repairs.getRepairPrice(armor));
    }

    private static OptionalInt getRearmPrice(Entity unit, RepairRules repairs, Predicate<AmmoType> isAvailable) {
        Map<AmmoLevel, Integer> tons = new EnumMap<>(AmmoLevel.class);
        for (AmmoMounted bin : unit.getAmmo()) {
            if (UnitAssessment.isFillable(bin) && isAvailable.test(bin.getType())) {
                tons.merge(getLevel(bin.getType()), countTons(bin), Integer::sum);
            }
        }
        return tons.isEmpty() ? OptionalInt.empty() : OptionalInt.of(repairs.getRearmPrice(tons));
    }

    /** Large units have bins of many tons. Each ton that is not full counts. */
    private static int countTons(AmmoMounted bin) {
        int shotsPerTon = Math.max(bin.getType().getShots(), 1);
        int missingShots = UnitRestorer.getFullShots(bin) - bin.getUsableShotsLeft();
        return (int) Math.ceil((double) missingShots / shotsPerTon);
    }

    private static AmmoLevel getLevel(AmmoType ammo) {
        SimpleTechLevel level = ammo.getStaticTechLevel();
        if (level == SimpleTechLevel.INTRO) {
            return AmmoLevel.INTRODUCTORY;
        }
        return (level == SimpleTechLevel.STANDARD) ? AmmoLevel.STANDARD : AmmoLevel.ADVANCED;
    }
}
