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
package mekwars.server.tools;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import mekwars.common.Unit;

/**
 * Collects what an operator should know about the new factories, and writes it as a Markdown file.
 */
final class FactoryReport {
    /** Why a world has no new factories. The name of the constant is part of the key of the title. */
    enum Reason {
        /** People have left the world, or have not come yet. */
        ABANDONED,
        /** The map has no such world. */
        NOT_ON_MAP,
        /** The world is on the map as a system that players do not see. */
        HIDDEN,
        /** No faction of the campaign controls the world. */
        NO_OWNER
    }

    private final Map<String, Set<String>> factoriesByWorld = new TreeMap<>();
    private final Map<Integer, Integer> factoriesByType = new TreeMap<>();
    private final Map<String, Integer> factoriesByFaction = new TreeMap<>();
    private final Map<Reason, Set<String>> skippedWorlds = new EnumMap<>(Reason.class);
    private final Map<String, Integer> unknownWorlds = new TreeMap<>();
    private final Map<String, Integer> ambiguousWorlds = new TreeMap<>();
    private final Map<String, Integer> unsupportedUnits = new TreeMap<>();
    private final Set<String> factoriesWithoutUnits = new TreeSet<>();
    private final Set<String> otherOwners = new TreeSet<>();
    private final Set<String> infantryWorlds = new TreeSet<>();
    private final Set<String> factionsWithoutInfantry = new TreeSet<>();
    private int infantryFactoryCount;
    private int factoryCount;
    private int otherFactoryCount;

    /**
     * @param world   the name of the planet
     * @param founder the name of the faction
     * @param factory the new factory
     */
    void addFactory(String world, String founder, FactoryCreator.Factory factory) {
        factoryCount++;
        factoriesByWorld.computeIfAbsent("%s, %s".formatted(world, founder), key -> new TreeSet<>())
              .add(factory.name());
        factoriesByType.merge(factory.unitType(), 1, Integer::sum);
        factoriesByFaction.merge(founder, 1, Integer::sum);
    }

    /**
     * @param site    where the factory is, and why
     * @param factory the new factory
     */
    void addInfantryFactory(InfantryWorlds.Site site, FactoryCreator.Factory factory) {
        addFactory(site.world(), site.faction(), factory);
        infantryFactoryCount++;
        infantryWorlds.add("%s: %s (%s)".formatted(site.faction(), site.world(),
              FactionGeneratorMessages.get("factories.infantry.reason." + site.reason())));
    }

    /** @param faction a faction that has no world for a factory for infantry */
    void addFactionWithoutInfantry(String faction) {
        factionsWithoutInfantry.add(faction);
    }

    /**
     * @param world   the name of the planet
     * @param founder the faction, which has no build table for the factory
     * @param factory the factory that was left out
     */
    void addFactoryWithoutUnits(String world, String founder, FactoryCreator.Factory factory) {
        factoriesWithoutUnits.add("%s, %s: %s".formatted(world, founder, factory.name()));
    }

    void addSkippedWorld(String world, Reason reason) {
        skippedWorlds.computeIfAbsent(reason, key -> new TreeSet<>()).add(world);
    }

    void addUnknownWorld(String name) {
        unknownWorlds.merge(name, 1, Integer::sum);
    }

    void addAmbiguousWorld(String name) {
        ambiguousWorlds.merge(name, 1, Integer::sum);
    }

    void addUnsupportedUnit(String typeName) {
        unsupportedUnits.merge(typeName, 1, Integer::sum);
    }

    /**
     * @param world      a world whose controller is not its owner on the map
     * @param controller the controller on the first day of the year, who gets the factories
     * @param owner      the owner in {@code planets.xml}
     */
    void addOtherOwner(String world, String controller, String owner) {
        otherOwners.add("%s: %s, %s".formatted(world, controller, owner));
    }

    /** Counts a factory that was on the map before and is not from an earlier run. */
    void countOtherFactory() {
        otherFactoryCount++;
    }

    int getFactoryCount() {
        return factoryCount;
    }

    /** @return the number of new factories for infantry, which do not come from unit files */
    int getInfantryFactoryCount() {
        return infantryFactoryCount;
    }

    /** @return the factions that have no factory for infantry, because they have no world for it */
    Set<String> getFactionsWithoutInfantry() {
        return factionsWithoutInfantry;
    }

    int getWorldCount() {
        return factoriesByWorld.size();
    }

    int getOtherFactoryCount() {
        return otherFactoryCount;
    }

    int getOtherOwnerCount() {
        return otherOwners.size();
    }

    /** @return the number of new factories by the type of their units */
    Map<Integer, Integer> getFactoriesByType() {
        return factoriesByType;
    }

    /** @return the factories that were left out because their founder has no units for them */
    Set<String> getFactoriesWithoutUnits() {
        return factoriesWithoutUnits;
    }

    /**
     * @param reason why worlds have no factories
     *
     * @return these worlds
     */
    Set<String> getSkippedWorlds(Reason reason) {
        return skippedWorlds.getOrDefault(reason, Set.of());
    }

    /** @return the names that are not worlds of MegaMek, with the number of units */
    Map<String, Integer> getUnknownWorlds() {
        return unknownWorlds;
    }

    /** @return the names that several worlds have, with the number of units */
    Map<String, Integer> getAmbiguousWorlds() {
        return ambiguousWorlds;
    }

    /** @return the types that no factory can make, with the number of units */
    Map<String, Integer> getUnsupportedUnits() {
        return unsupportedUnits;
    }

    /**
     * @param year the game year
     *
     * @return the text of the report
     */
    String write(int year) {
        StringBuilder text = new StringBuilder();
        text.append("# ").append(FactionGeneratorMessages.get("factories.title", String.valueOf(year))).append("\n\n")
              .append(FactionGeneratorMessages.get("factories.summary", factoryCount, factoriesByWorld.size()))
              .append('\n');
        Map<String, Integer> types = new TreeMap<>();
        factoriesByType.forEach((type, count) -> types.put(Unit.getTypeClassDesc(type), count));
        appendCounts(text, "factories.types", types);
        appendCounts(text, "factories.factions", factoriesByFaction);
        appendList(text, "factories.infantry.worlds", infantryWorlds);
        appendList(text, "factories.infantry.withoutWorld", factionsWithoutInfantry);
        appendList(text, "factories.withoutUnits", factoriesWithoutUnits);
        appendList(text, "factories.otherOwners", otherOwners);
        appendCounts(text, "factories.unknownWorlds", unknownWorlds);
        appendCounts(text, "factories.ambiguousWorlds", ambiguousWorlds);
        skippedWorlds.forEach((reason, worlds) -> appendList(text, "factories.skipped." + reason, worlds));
        appendCounts(text, "factories.unsupported", unsupportedUnits);
        factoriesByWorld.forEach((world, factories) -> appendLines(text, world, factories));
        return text.toString();
    }

    private static void appendCounts(StringBuilder text, String titleKey, Map<String, Integer> counts) {
        appendList(text, titleKey, counts.entrySet().stream()
              .map(entry -> "%s: %d".formatted(entry.getKey(), entry.getValue()))
              .toList());
    }

    private static void appendList(StringBuilder text, String titleKey, Collection<String> lines) {
        if (!lines.isEmpty()) {
            appendLines(text, FactionGeneratorMessages.get(titleKey), lines);
        }
    }

    private static void appendLines(StringBuilder text, String title, Collection<String> lines) {
        text.append("\n## ").append(title).append("\n\n");
        lines.forEach(line -> text.append("- ").append(line).append('\n'));
    }
}
