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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.annotation.Nullable;
import mekhq.campaign.universe.Faction;
import mekhq.campaign.universe.Factions;
import mekhq.campaign.universe.PlanetarySystem;
import mekwars.common.Planet;
import mekwars.common.Unit;

/**
 * Puts factories into {@code planets.xml}, at the places where MegaMek's unit files say that the units are made.
 * <p>
 * A factory of MekWars makes one type of unit in one weight class. So each manufacturer gets one factory on a world for
 * each type and weight class that it makes there, for example "Defiance Industries (Heavy Mek)". The faction that
 * controls the world on the first day of the year is the founder, whose build tables the factory uses.
 * <p>
 * The unit files name no world for infantry. {@link InfantryWorlds} chooses the worlds for it.
 */
final class FactoryCreator {
    private static final Pattern PLANET = Pattern.compile("[ \t]*<PLANET>.*?</PLANET>", Pattern.DOTALL);
    private static final Pattern FACTORY =
          Pattern.compile("[ \t]*<UNITFACTORY>.*?</UNITFACTORY>[ \t]*\n?", Pattern.DOTALL);
    private static final Pattern NAME = Pattern.compile("<NAME>([^<]*)</NAME>");
    private static final Pattern X = Pattern.compile("<XCOOD>([^<]*)</XCOOD>");
    private static final Pattern Y = Pattern.compile("<YCOOD>([^<]*)</YCOOD>");
    private static final Pattern ORIGINAL_OWNER = Pattern.compile("<ORIGINALOWNER>([^<]*)</ORIGINALOWNER>");
    private static final Pattern FACTORY_NAME = Pattern.compile("<FACTORYNAME>([^<]*)</FACTORYNAME>");
    private static final Pattern INFLUENCE =
          Pattern.compile("<FACTION>([^<]*)</FACTION>\\s*<AMOUNT>\\s*(\\d+)\\s*</AMOUNT>");
    /** The names that this class gives to factories, so that the next run can replace them. */
    private static final Pattern GENERATED_NAME =
          Pattern.compile(".* \\((Light|Medium|Heavy|Assault) (Mek|Vehicle|Infantry|ProtoMek|BattleArmor|Aero)\\)");
    private static final Pattern CONNECTOR =
          Pattern.compile("<OPKEY>\\s*" + Pattern.quote(Planet.CONNECTOR_FLAG) + "\\s*</OPKEY>");
    /** Factories stand before the first of these elements. */
    private static final Pattern INSERT_POSITION = Pattern.compile("[ \t]*(<CONTINENT>|</PLANET>)");

    /** Texts that mean that MegaMek does not name a world or a manufacturer. */
    private static final Set<String> NOT_NAMED = Set.of("", "unknown", "various", "undisclosed", "custom", "none");
    /** Positions in {@code planets.xml} are rounded to hundredths of a light year. */
    private static final double SAME_POSITION = 0.05;

    private final Collection<PlanetarySystem> systems;
    private final Map<String, String> factionNames = new TreeMap<>();
    private final int year;
    private final FactoryTables tables;
    private final FactoryReport report;

    /**
     * A new factory.
     *
     * @param manufacturer the name of the company
     * @param unitType     the type of the units, for example {@link Unit#MEK}
     * @param weightClass  the weight class of the units, for example {@link Unit#LIGHT}
     * <p>
     * Companies whose names differ only in capital letters are the same.
     */
    record Factory(String manufacturer, int unitType, int weightClass) implements Comparable<Factory> {
        /** @return the name, which no other factory on the same world has */
        String name() {
            return "%s (%s %s)".formatted(manufacturer, Unit.getWeightClassDesc(weightClass),
                  Unit.getTypeClassDesc(unitType));
        }

        @Override
        public int compareTo(Factory other) {
            return Comparator.comparing(Factory::manufacturer, String.CASE_INSENSITIVE_ORDER)
                         .thenComparingInt(Factory::unitType)
                         .thenComparingInt(Factory::weightClass)
                         .compare(this, other);
        }
    }

    /**
     * A planet of the file.
     *
     * @param name          the name
     * @param x             the position in light years
     * @param y             the position in light years
     * @param originalOwner the faction that the file gives it to
     * @param isConnector   {@code true} for a system that players do not see and nobody owns
     * @param influence     the influence by the name of the faction
     */
    private record MapPlanet(String name, double x, double y, String originalOwner, boolean isConnector,
          Map<String, Integer> influence) {}

    /**
     * @param systems  MegaMek's star systems
     * @param factions the factions of the campaign
     * @param year     the game year; the controllers of the worlds are those of its first day
     * @param tables   the build tables of the campaign; factories whose founder has no units are left out
     * @param report   receives what happened
     */
    FactoryCreator(Collection<PlanetarySystem> systems, List<BuildTableGenerator.CampaignFaction> factions, int year,
          FactoryTables tables, FactoryReport report) {
        this.systems = systems;
        this.year = year;
        this.tables = tables;
        this.report = report;
        factions.forEach(faction -> factionNames.put(faction.key(), faction.name()));
    }

    /**
     * Adds the factories to a map. Those of an earlier run are replaced.
     *
     * @param planets      the text of {@code planets.xml}
     * @param units        the units to make factories for
     * @param infantry     where to put factories for infantry
     * @param removeOthers {@code true} to remove all other factories from the map
     *
     * @return the new text
     */
    String addFactories(String planets, List<UnitFile> units, InfantryWorlds.Choice infantry,
          boolean removeOthers) {
        String text = planets.replace("\r\n", "\n");
        Map<String, Set<Factory>> factoriesBySystem = findFactories(units);

        List<MapPlanet> mapPlanets = readPlanets(text);
        Map<String, String> planetsBySystem = findPlanets(factoriesBySystem.keySet(), mapPlanets, report);
        Map<String, List<String>> elementsByPlanet = new TreeMap<>();
        Map<String, MapPlanet> planetsByName = new TreeMap<>();
        mapPlanets.forEach(planet -> planetsByName.put(planet.name(), planet));
        CanonSystemReader reader = new CanonSystemReader(year, new MapReport());
        for (PlanetarySystem system : systems) {
            String planetName = planetsBySystem.get(system.getId());
            if (planetName == null) {
                continue;
            }
            String founder = findFounder(reader.readOwners(system), planetsByName.get(planetName));
            if (founder == null) {
                report.addSkippedWorld(planetName, FactoryReport.Reason.NO_OWNER);
                continue;
            }
            List<String> elements = elementsByPlanet.computeIfAbsent(planetName, key -> new ArrayList<>());
            for (Factory factory : factoriesBySystem.get(system.getId())) {
                if (tables.hasType(factory.unitType())
                          && !tables.hasUnits(founder, factory.unitType(), factory.weightClass())) {
                    report.addFactoryWithoutUnits(planetName, founder, factory);
                    continue;
                }
                elements.add(toXml(factory, founder));
                report.addFactory(planetName, founder, factory);
            }
        }
        addInfantryFactories(infantry, mapPlanets, elementsByPlanet);

        String result = PLANET.matcher(text).replaceAll(planet -> Matcher.quoteReplacement(
              replaceFactories(planet.group(), elementsByPlanet, removeOthers)));
        return planets.contains("\r\n") ? result.replace("\n", "\r\n") : result;
    }

    private void addInfantryFactories(InfantryWorlds.Choice choice, List<MapPlanet> mapPlanets,
          Map<String, List<String>> elementsByPlanet) {
        if (choice == InfantryWorlds.Choice.NONE) {
            return;
        }
        InfantryWorlds infantryWorlds = readInfantryWorlds(mapPlanets);
        Collection<String> factions = new TreeSet<>(factionNames.values());
        boolean isOnePerFaction = choice == InfantryWorlds.Choice.CAPITALS;
        List<InfantryWorlds.Site> sites =
              isOnePerFaction ? infantryWorlds.findCapitals(factions) : infantryWorlds.findAll(factions);
        // infantry has no other weight class
        Factory factory =
              new Factory(FactionGeneratorMessages.get("factories.infantry.name"), Unit.INFANTRY, Unit.LIGHT);
        for (InfantryWorlds.Site site : sites) {
            if (tables.hasType(Unit.INFANTRY) && !tables.hasUnits(site.faction(), Unit.INFANTRY, Unit.LIGHT)) {
                report.addFactoryWithoutUnits(site.world(), site.faction(), factory);
                continue;
            }
            elementsByPlanet.computeIfAbsent(site.world(), key -> new ArrayList<>())
                  .add(toXml(factory, site.faction()));
            report.addInfantryFactory(site, factory);
        }
        if (isOnePerFaction) {
            sites.forEach(site -> factions.remove(site.faction()));
            factions.forEach(report::addFactionWithoutInfantry);
        }
    }

    /** Finds the capitals of the factions, and the number of people on each world. */
    private InfantryWorlds readInfantryWorlds(List<MapPlanet> mapPlanets) {
        LocalDate date = LocalDate.of(year, 1, 1);
        Map<String, Long> populations = new TreeMap<>();
        Set<String> systemIds = new TreeSet<>();
        systems.forEach(system -> systemIds.add(system.getId()));
        // most of these systems have no factory, so what is missing is of no interest in the report
        Map<String, String> planetsBySystem = findPlanets(systemIds, mapPlanets, new FactoryReport());
        for (PlanetarySystem system : systems) {
            String planetName = planetsBySystem.get(system.getId());
            if (planetName != null) {
                populations.put(planetName, system.getPrimaryPlanet().getPopulation(date));
            }
        }

        Map<String, String> capitals = new TreeMap<>();
        factionNames.forEach((key, name) -> {
            Faction faction = Factions.getInstance().getFaction(key);
            // MekHQ has a substitute for factions that it does not know, whose capital is Terra
            String capital = key.equals(faction.getShortName())
                  ? planetsBySystem.get(faction.getStartingPlanet(date)) : null;
            if (capital != null) {
                capitals.put(name, capital);
            }
        });
        List<InfantryWorlds.World> worlds =
              mapPlanets.stream()
                    .filter(planet -> !planet.isConnector()
                                            && !planet.name().equalsIgnoreCase(CanonSystemReader.TRAINING_WORLD))
                    .map(planet -> new InfantryWorlds.World(planet.name(),
                          populations.getOrDefault(planet.name(), 0L), planet.influence()))
                    .toList();
        return new InfantryWorlds(worlds, capitals);
    }

    /** @return the factories by the ID of their system */
    private Map<String, Set<Factory>> findFactories(List<UnitFile> units) {
        FactoryWorldFinder finder = new FactoryWorldFinder(systems, year);
        Map<String, Set<Factory>> result = new TreeMap<>();
        for (UnitFile unit : units) {
            for (UnitFile.Site site : unit.sites()) {
                if (isNotNamed(site.world())) {
                    continue;
                }
                if (unit.unitType() == UnitFile.NO_TYPE) {
                    report.addUnsupportedUnit(unit.typeName());
                    break;
                }
                FactoryWorldFinder.Result found = finder.find(site.world(), unit.isClan());
                found.unknown().forEach(report::addUnknownWorld);
                found.ambiguous().forEach(report::addAmbiguousWorld);
                Factory factory = new Factory(toFactoryName(site.manufacturer()), unit.unitType(), unit.weightClass());
                found.systemIds().forEach(
                      system -> result.computeIfAbsent(system, key -> new TreeSet<>()).add(factory));
            }
        }
        return result;
    }

    private static boolean isNotNamed(String text) {
        return NOT_NAMED.contains(text.toLowerCase(Locale.ROOT));
    }

    /** The name must not have characters that the server uses as separators, or that break an exported map. */
    private static String toFactoryName(String manufacturer) {
        String name = FactionGenerator.toSafePlanetName(manufacturer.replace("&", " and ")).replaceAll("\\s+", " ");
        return isNotNamed(name) ? FactionGeneratorMessages.get("factories.unknownManufacturer") : name;
    }

    /** @return the names of the planets by the ID of their system; without those that cannot have factories */
    private Map<String, String> findPlanets(Set<String> systemIds, List<MapPlanet> planets,
          FactoryReport skippedWorlds) {
        Map<String, MapPlanet> planetsByName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        planets.forEach(planet -> planetsByName.put(planet.name(), planet));
        Map<String, MapWorld> worlds = new CanonSystemReader(year, new MapReport()).readBySystem(systems,
              FactionGeneratorMain.DEFAULT_MAX_DISTANCE);
        Map<String, String> result = new LinkedHashMap<>();
        for (String systemId : systemIds) {
            MapWorld world = worlds.get(systemId);
            MapPlanet planet;
            if (systemId.equals(CanonSystemReader.TRAINING_SYSTEM_ID)) {
                planet = planetsByName.get(CanonSystemReader.TRAINING_WORLD);
            } else if (world == null) {
                skippedWorlds.addSkippedWorld(systemId, FactoryReport.Reason.ABANDONED);
                continue;
            } else {
                planet = planetsByName.get(world.name());
                if (planet == null) {
                    // the map can be of a year in which the world had another name
                    planet = findPlanetAt(planets, world.x(), world.y());
                }
            }
            if (planet == null) {
                skippedWorlds.addSkippedWorld(systemId, FactoryReport.Reason.NOT_ON_MAP);
            } else if (planet.isConnector()) {
                skippedWorlds.addSkippedWorld(planet.name(), FactoryReport.Reason.HIDDEN);
            } else {
                result.put(systemId, planet.name());
            }
        }
        return result;
    }

    private static @Nullable MapPlanet findPlanetAt(List<MapPlanet> planets, double x, double y) {
        for (MapPlanet planet : planets) {
            if (Math.hypot(planet.x() - x, planet.y() - y) < SAME_POSITION) {
                return planet;
            }
        }
        return null;
    }

    private static List<MapPlanet> readPlanets(String text) {
        return PLANET.matcher(text).results().map(match -> {
            String planet = match.group();
            return new MapPlanet(find(NAME, planet), parseNumber(find(X, planet)), parseNumber(find(Y, planet)),
                  find(ORIGINAL_OWNER, planet), CONNECTOR.matcher(planet).find(), readInfluence(planet));
        }).toList();
    }

    private static Map<String, Integer> readInfluence(String planet) {
        Map<String, Integer> influence = new TreeMap<>();
        INFLUENCE.matcher(planet).results()
              .forEach(match -> influence.merge(match.group(1).trim().replace("&amp;", "&"),
                    Integer.parseInt(match.group(2)), Integer::sum));
        return influence;
    }

    private static double parseNumber(String text) {
        return text.isEmpty() ? Double.NaN : Double.parseDouble(text);
    }

    private static String find(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1).trim().replace("&amp;", "&") : "";
    }

    /**
     * Finds the faction of the campaign that controls a world.
     *
     * @param controllers MegaMek's codes of the factions on the first day of the year
     * @param planet      the planet; its owner in the file decides if several factions share it
     *
     * @return the name, or {@code null} if the campaign has no such faction
     */
    private @Nullable String findFounder(List<String> controllers, MapPlanet planet) {
        List<String> names = controllers.stream()
                                   .filter(factionNames::containsKey)
                                   .map(factionNames::get)
                                   .toList();
        String owner = planet.originalOwner();
        String founder;
        if (names.contains(owner)) {
            founder = owner;
        } else if (!names.isEmpty()) {
            founder = names.getFirst();
        } else if (factionNames.containsKey(MapGenerator.COLLECTIVE_ABBREVIATION)) {
            // the map generator does the same with the worlds of factions that the campaign does not have
            founder = factionNames.get(MapGenerator.COLLECTIVE_ABBREVIATION);
        } else {
            founder = factionNames.containsValue(owner) ? owner : null;
        }
        boolean isTrainingWorld = planet.name().equalsIgnoreCase(CanonSystemReader.TRAINING_WORLD);
        if ((founder != null) && !founder.equals(owner) && !isTrainingWorld) {
            report.addOtherOwner(planet.name(), founder, owner);
        }
        return founder;
    }

    private static String toXml(Factory factory, String founder) {
        StringBuilder text = new StringBuilder("\t\t\t<UNITFACTORY>\n");
        XmlText.append(text, 4, "FACTORYNAME", factory.name());
        XmlText.append(text, 4, "SIZE", Unit.getWeightClassDesc(factory.weightClass()));
        XmlText.append(text, 4, "FOUNDER", founder);
        XmlText.append(text, 4, "TYPE", Unit.getTypeClassDesc(factory.unitType()));
        return text.append("\t\t\t</UNITFACTORY>\n").toString();
    }

    private String replaceFactories(String planet, Map<String, List<String>> elementsByPlanet, boolean removeOthers) {
        String name = find(NAME, planet);
        String text = FACTORY.matcher(planet).replaceAll(factory -> {
            boolean isGenerated = GENERATED_NAME.matcher(find(FACTORY_NAME, factory.group())).matches();
            if (!isGenerated) {
                report.countOtherFactory();
            }
            return (isGenerated || removeOthers) ? "" : Matcher.quoteReplacement(factory.group());
        });
        List<String> elements = elementsByPlanet.getOrDefault(name, List.of());
        Matcher position = INSERT_POSITION.matcher(text);
        if (elements.isEmpty() || !position.find()) {
            return text;
        }
        return text.substring(0, position.start()) + String.join("", elements) + text.substring(position.start());
    }
}
