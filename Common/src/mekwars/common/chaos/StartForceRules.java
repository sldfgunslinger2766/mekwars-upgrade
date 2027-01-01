/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

import megamek.common.battleValue.BVCalculator;
import megamek.common.units.Entity;
import mekwars.common.Unit;
import mekwars.common.chaos.CrewRules.Skills;

/**
 * The limits for the force with which a player begins the Chaos Campaign. The player chooses its units from the build tables
 * and pays nothing for them. All numbers are for one side: the Clans have their own. A limit of {@link #NONE} does not count.
 *
 * @param size         how large the force and each of its units can be
 * @param choice       how often players can take the same, and how much from tables of others
 * @param mostByWeight how many units of each weight class are possible, in the order of {@link Unit#LIGHT}
 * @param leastByWeight how many units of each weight class are necessary, in the same order
 * @param mostByType   how many units of each type are possible, in the order of {@link Unit#MEK}
 * @param skills       the skills of all pilots and crews
 * @param isSkillCounted {@code true} if these skills change the BV of the units for the limits
 */
public record StartForceRules(Size size, Choice choice, List<Integer> mostByWeight, List<Integer> leastByWeight,
                              List<Integer> mostByType, Skills skills, boolean isSkillCounted) {
    /** Stands for a limit that does not count. */
    public static final int NONE = -1;

    /**
     * How large the force and each of its units can be.
     *
     * @param units           the number of units
     * @param battleValue     the BV of all units together
     * @param tonnage         the tons of all units together
     * @param unitBattleValue the BV of each unit
     * @param unitTonnage     the tons of each unit
     */
    public record Size(int units, int battleValue, int tonnage, int unitBattleValue, int unitTonnage) {}

    /**
     * What players can choose.
     *
     * @param sameVariant how many units can have the same chassis and model
     * @param sameChassis how many units can have the same chassis, whatever the model is
     * @param otherTables how many units can come from the build tables of other factions
     */
    public record Choice(int sameVariant, int sameChassis, int otherTables) {}

    /** What is limited. The names are keys in the texts. */
    public enum Limit {
        UNITS, BATTLE_VALUE, TONNAGE, UNIT_BATTLE_VALUE, UNIT_TONNAGE, SAME_VARIANT, SAME_CHASSIS, OTHER_TABLES,
        MOST_OF_WEIGHT, LEAST_OF_WEIGHT, MOST_OF_TYPE
    }

    /**
     * One limit and how much of it the force uses.
     *
     * @param limit   what is limited
     * @param index   the weight class or the type of the units, if the limit is for one of them, otherwise 0
     * @param used    the present number
     * @param allowed the highest possible number, or the lowest for {@link Limit#LEAST_OF_WEIGHT}
     */
    public record Line(Limit limit, int index, int used, int allowed) {
        /** @return {@code true} if it is a number that the force has to reach */
        public boolean isLeast() {
            return limit == Limit.LEAST_OF_WEIGHT;
        }

        /** @return {@code true} if the force keeps this limit */
        public boolean isKept() {
            return isLeast() ? (used >= allowed) : (used <= allowed);
        }
    }

    /**
     * What counts of a unit.
     *
     * @param type         the type, such as {@link Unit#MEK}
     * @param weightClass  the weight class, such as {@link Unit#LIGHT}
     * @param chassis      the chassis
     * @param model        the model of this chassis
     * @param tonnage      its tons
     * @param battleValue  its BV
     * @param isFromOthers {@code true} if it comes from the build tables of another faction
     */
    public record StartUnit(int type, int weightClass, String chassis, String model, double tonnage, int battleValue,
                            boolean isFromOthers) {
        private String getChassisKey() {
            return chassis.strip().toLowerCase(Locale.ROOT);
        }

        private String getVariantKey() {
            return getChassisKey() + "|" + model.strip().toLowerCase(Locale.ROOT);
        }
    }

    /** Copies the lists, and refuses incomplete ones. */
    public StartForceRules {
        mostByWeight = List.copyOf(mostByWeight);
        leastByWeight = List.copyOf(leastByWeight);
        mostByType = List.copyOf(mostByType);
        int weightClasses = Unit.ASSAULT + 1;
        boolean hasAllWeights = (mostByWeight.size() == weightClasses) && (leastByWeight.size() == weightClasses);
        if (!hasAllWeights || (mostByType.size() != Unit.MAX_BUILD)) {
            throw new IllegalArgumentException("A weight class or type is missing");
        }
    }

    /**
     * @param entity       a unit
     * @param isFromOthers {@code true} if it comes from the build tables of another faction
     *
     * @return what counts of it; C3 networks never count
     */
    public StartUnit assess(Entity entity, boolean isFromOthers) {
        double factor = isSkillCounted ? BVCalculator.bvSkillMultiplier(skills.gunnery(), skills.piloting()) : 1;
        int battleValue = (int) Math.round(entity.calculateBattleValue(true, true) * factor);
        return new StartUnit(Unit.getEntityType(entity), Unit.getEntityWeight(entity), entity.getChassis(),
              entity.getModel(), entity.getWeight(), battleValue, isFromOthers);
    }

    /**
     * Compares a force with all limits that count.
     *
     * @param force the units
     *
     * @return the limits in the order in which players should see them
     */
    public List<Line> getLines(Collection<StartUnit> force) {
        List<Line> lines = new ArrayList<>();
        addMost(lines, Limit.UNITS, 0, force.size(), size.units());
        addMost(lines, Limit.BATTLE_VALUE, 0, force.stream().mapToInt(StartUnit::battleValue).sum(), size.battleValue());
        addMost(lines, Limit.TONNAGE, 0, roundUp(force.stream().mapToDouble(StartUnit::tonnage).sum()), size.tonnage());
        addMost(lines, Limit.UNIT_BATTLE_VALUE, 0, force.stream().mapToInt(StartUnit::battleValue).max().orElse(0),
              size.unitBattleValue());
        addMost(lines, Limit.UNIT_TONNAGE, 0, roundUp(force.stream().mapToDouble(StartUnit::tonnage).max().orElse(0)),
              size.unitTonnage());
        addMost(lines, Limit.SAME_VARIANT, 0, countSame(force, StartUnit::getVariantKey), choice.sameVariant());
        addMost(lines, Limit.SAME_CHASSIS, 0, countSame(force, StartUnit::getChassisKey), choice.sameChassis());
        addMost(lines, Limit.OTHER_TABLES, 0, count(force, StartUnit::isFromOthers), choice.otherTables());
        for (int weight = Unit.LIGHT; weight <= Unit.ASSAULT; weight++) {
            int index = weight;
            int used = count(force, unit -> unit.weightClass() == index);
            addMost(lines, Limit.MOST_OF_WEIGHT, weight, used, mostByWeight.get(weight));
            if (leastByWeight.get(weight) > 0) {
                lines.add(new Line(Limit.LEAST_OF_WEIGHT, weight, used, leastByWeight.get(weight)));
            }
        }
        for (int type = Unit.MEK; type < Unit.MAX_BUILD; type++) {
            int index = type;
            addMost(lines, Limit.MOST_OF_TYPE, type, count(force, unit -> unit.type() == index), mostByType.get(type));
        }
        return lines;
    }

    /**
     * @param force the units, together with one that the player wants to add
     *
     * @return the limits that this force exceeds; what it still has to reach does not count
     */
    public List<Line> getExceeded(Collection<StartUnit> force) {
        return getLines(force).stream().filter(line -> !line.isLeast() && !line.isKept()).toList();
    }

    /**
     * @param force the units
     *
     * @return everything that prevents the player from beginning the campaign with this force
     */
    public List<Line> getBroken(Collection<StartUnit> force) {
        return getLines(force).stream().filter(line -> !line.isKept()).toList();
    }

    private static void addMost(List<Line> lines, Limit limit, int index, int used, int allowed) {
        if (allowed != NONE) {
            lines.add(new Line(limit, index, used, allowed));
        }
    }

    private static int count(Collection<StartUnit> force, Predicate<StartUnit> condition) {
        return (int) force.stream().filter(condition).count();
    }

    /** @return how many units share the most frequent key */
    private static int countSame(Collection<StartUnit> force, Function<StartUnit, String> key) {
        Map<String, Integer> counts = new HashMap<>();
        force.forEach(unit -> counts.merge(key.apply(unit), 1, Integer::sum));
        return counts.values().stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    private static int roundUp(double tons) {
        return (int) Math.ceil(tons);
    }
}
