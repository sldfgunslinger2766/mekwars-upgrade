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

package mekwars.server.campaign;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import jakarta.annotation.Nullable;
import megamek.common.TechConstants;
import megamek.logging.MMLogger;
import mekwars.common.AdvancedTerrain;
import mekwars.common.CampaignData;
import mekwars.common.Continent;
import mekwars.common.Influences;
import mekwars.common.Planet;
import mekwars.common.Terrain;
import mekwars.common.UnitFactory;
import mekwars.common.util.Position;
import mekwars.common.util.SafeFileName;
import mekwars.server.campaign.mercenaries.ContractInfo;
import mekwars.server.campaign.mercenaries.MercHouse;
import mekwars.server.campaign.saves.PlayerFiles;
import mekwars.server.campaign.saves.SaveGroup;

/**
 * Founds and dissolves the factions that belong to one player. Such a faction has a mark in its file, see
 * {@link SHouse#isSinglePlayerFaction()}. Nobody can defect to it, but an administrator can put any player into it. It
 * is dissolved when its last player defects or leaves the campaign.
 */
public final class SinglePlayerFactions {
    private static final MMLogger LOGGER = MMLogger.create(SinglePlayerFactions.class);

    /** The build tables that all factions share */
    private static final String COMMON_TABLE = "Common";
    /** What the saves, the protocol and the names of files allow */
    private static final Pattern ALLOWED_NAME = Pattern.compile("[\\p{L}\\p{N} .,()-]+");
    private static final int NO_FACTION = -1;
    private static final int CONQUEST_POINTS = 1000;
    private static final int COMPONENT_PRODUCTION = 1000;

    /** A new planet has no neighbor that is nearer, in light-years. */
    private static final double MINIMUM_DISTANCE = 10;
    private static final int DIRECTIONS = 12;

    private static final String[] FACTORY_NAMES = { "Alpha", "Beta", "Gamma", "Delta", "Epsilon", "Zeta", "Eta",
                                                    "Theta", "Iota", "Kappa", "Lamda", "Mu", "Nu", "Xi", "Omikron",
                                                    "Pi", "Rho", "Sigma", "Tau", "Upsilon", "Phi", "Chi", "Psi",
                                                    "Omega" };

    private SinglePlayerFactions() {}

    /**
     * Tells whether this is a server for single player factions. Only there do new factions get a planet with factories.
     *
     * @return {@code true} if every player can have a faction with a planet
     */
    public static boolean isSinglePlayerServer() {
        return CampaignMain.campaignMain.getBooleanConfig("AllowSinglePlayerFactions");
    }

    /**
     * @param name a full or short name for a new faction
     *
     * @return {@code true} if it can be saved, sent and used for files
     */
    public static boolean isNameAllowed(String name) {
        return ALLOWED_NAME.matcher(name).matches() && !name.trim().equalsIgnoreCase(COMMON_TABLE);
    }

    /**
     * Creates a faction for one player. On a server for single player factions, it also gets a planet.
     *
     * @param name      the name; the end is cut off if it is longer than the server allows
     * @param shortName the short name, which is cut off in the same way
     *
     * @return the faction, or {@code null} if there is already one with this name
     */
    public static @Nullable SHouse found(String name, String shortName) {
        CampaignMain campaign = CampaignMain.campaignMain;
        String factionName = shorten(name, campaign.getIntegerConfig("MaxFactionName"));
        if (campaign.getData().getHouseByName(factionName) != null) {
            return null;
        }

        SHouse faction = new SHouse();
        faction.createNoneHouse();
        faction.setName(factionName);
        faction.setAbbreviation(shorten(shortName, campaign.getIntegerConfig("MaxFactionShortName")));
        faction.setBaseGunner(4);
        faction.setBasePilot(5);
        faction.setConquerable(true);
        faction.setTechLevel(TechConstants.T_INTRO_BOX_SET);
        faction.setSinglePlayerFaction(true);
        // the owner may leave, but nobody may join
        faction.setHouseDefectionFrom(true);
        faction.setHouseDefectionTo(false);
        campaign.addHouse(faction);
        // together with its owner, who would lose the faction if the server stopped before the next regular save
        SaveGroup.addFaction(faction);
        campaign.doSendToAllOnlinePlayers("PL|ANH|" + faction.addNewHouse(), false);

        int components = campaign.getIntegerConfig("BaseFactoryComponents");
        for (int type = 0; type < SUnit.MAX_BUILD; type++) {
            for (int weight = 0; weight <= SUnit.ASSAULT; weight++) {
                faction.addPP(weight, type, components, false);
            }
        }

        if (isSinglePlayerServer()) {
            assignPlanet(faction);
        }
        faction.updated();
        return faction;
    }

    private static String shorten(String name, int length) {
        // without the space that a cut can leave at the end
        return ((name.length() > length) ? name.substring(0, length) : name).trim();
    }

    /**
     * Gives a faction a planet with factories and build tables: one that belongs to nobody, or else a new one.
     *
     * @param faction the faction
     */
    public static void assignPlanet(SHouse faction) {
        CampaignMain campaign = CampaignMain.campaignMain;
        List<Planet> freePlanets = new ArrayList<>();
        for (Planet planet : campaign.getData().getAllPlanets()) {
            boolean isFree = planet.getInfluence().getInfluence(NO_FACTION) == planet.getConquestPoints();
            if (isFree && !planet.isConnector()) {
                freePlanets.add(planet);
            }
        }

        SPlanet planet = freePlanets.isEmpty()
                               ? createPlanet(faction.getName())
                               : (SPlanet) freePlanets.get(campaign.getRandomNumber(freePlanets.size()));

        SaveGroup.addPlanet(planet);
        planet.setConquestPoints(CONQUEST_POINTS);
        planet.setCompProduction(COMPONENT_PRODUCTION);
        for (int weight = 0; weight <= SUnit.ASSAULT; weight++) {
            for (int type = 0; type < SUnit.MAX_BUILD; type++) {
                addFactories(faction, planet, weight, type);
                writeBuildTables(faction, weight, type);
            }
        }
        planet.getInfluence().setInfluence(new HashMap<>(Map.of(faction.getId(), CONQUEST_POINTS)));
        planet.setBaysProvided(campaign.getIntegerConfig("StartingPlanetBays"));
        planet.setOwner(null, planet.checkOwner(), true);
        faction.setInitialHouseRanking(planet.getConquestPoints());
        planet.updated();
    }

    /** Adds a planet that belongs to nobody. Its terrain is that of a planet nearby. */
    private static SPlanet createPlanet(String factionName) {
        CampaignMain campaign = CampaignMain.campaignMain;
        CampaignData data = campaign.getData();
        List<Planet> worlds = data.getAllPlanets().stream().filter(planet -> !planet.isConnector()).toList();
        Planet neighbor = worlds.isEmpty() ? null : worlds.get(campaign.getRandomNumber(worlds.size()));
        Position center = (neighbor == null) ? new Position(0, 0) : neighbor.getPosition();
        Position position = findFreePosition(center, data.getAllPlanets());

        SPlanet planet = new SPlanet(data.getUnusedPlanetID(), findPlanetName(factionName, data),
              new Influences(new HashMap<>(Map.of(NO_FACTION, 100))), 0, 0, position.getX(), position.getY());
        planet.setOriginalOwner(campaign.getHouseById(NO_FACTION).getName());
        copyTerrain(neighbor, planet, data);
        campaign.addPlanet(planet);
        // otherwise the clients would only ask for changes of the planets that they know
        campaign.updateHousePlanetUpdate();
        LOGGER.info("Created the planet {} for a new faction, because no planet was free.", planet.getName());
        return planet;
    }

    private static String findPlanetName(String factionName, CampaignData data) {
        String firstName = factionName + " Prime";
        String name = firstName;
        for (int number = 2; data.getPlanetByName(name) != null; number++) {
            name = firstName + " " + number;
        }
        return name;
    }

    /** Looks for a place without near neighbors, in growing circles around another one. */
    private static Position findFreePosition(Position center, Collection<Planet> planets) {
        for (double radius = MINIMUM_DISTANCE; ; radius += MINIMUM_DISTANCE) {
            for (int direction = 0; direction < DIRECTIONS; direction++) {
                double angle = (2 * Math.PI * direction) / DIRECTIONS;
                Position position = new Position(roundPosition(center.getX() + (radius * Math.cos(angle))),
                      roundPosition(center.getY() + (radius * Math.sin(angle))));
                boolean isFree = planets.stream()
                                       .allMatch(planet -> isFarEnough(planet.getPosition(), position));
                if (isFree) {
                    return position;
                }
            }
        }
    }

    private static double roundPosition(double coordinate) {
        return Math.round(coordinate * 100) / 100.0;
    }

    private static boolean isFarEnough(Position first, Position second) {
        // a little less, because the positions are rounded
        double minimum = MINIMUM_DISTANCE - 0.1;
        return first.distanceSq(second) >= (minimum * minimum);
    }

    private static void copyTerrain(@Nullable Planet source, SPlanet target, CampaignData data) {
        if ((source != null) && (source.getEnvironments().size() > 0)) {
            for (Continent continent : source.getEnvironments().toArray()) {
                target.getEnvironments().add(new Continent(continent.getSize(), continent.getEnvironment(),
                      continent.getAdvancedTerrain()));
            }
            return;
        }
        Collection<Terrain> terrains = data.getAllTerrains();
        Collection<AdvancedTerrain> climates = data.getAllAdvancedTerrains();
        if (!terrains.isEmpty() && !climates.isEmpty()) {
            target.getEnvironments()
                  .add(new Continent(100, terrains.iterator().next(), climates.iterator().next()));
        }
    }

    private static void addFactories(SHouse faction, SPlanet planet, int weight, int type) {
        CampaignMain campaign = CampaignMain.campaignMain;
        String weightName = SUnit.getWeightClassDesc(weight);
        String typeName = SUnit.getTypeClassDesc(type);
        int factoryType = switch (type) {
            case SUnit.VEHICLE -> UnitFactory.BUILD_VEHICLES;
            case SUnit.INFANTRY -> UnitFactory.BUILD_INFANTRY;
            case SUnit.BATTLEARMOR -> UnitFactory.BUILD_BATTLEARMOR;
            case SUnit.AERO -> UnitFactory.BUILD_AERO;
            case SUnit.PROTOMEK -> UnitFactory.BUILD_PROTOMEKS;
            default -> UnitFactory.BUILD_MEK;
        };
        int wanted = campaign.getIntegerConfig("Starting" + weightName + typeName + "Factory");
        int count = Math.min(wanted, FACTORY_NAMES.length);
        for (int number = 0; number < count; number++) {
            planet.getUnitFactories().add(new SUnitFactory(
                  FACTORY_NAMES[number] + " " + weightName + " " + typeName + " Factory",
                  planet,
                  weightName,
                  faction.getName(),
                  0,
                  campaign.getIntegerConfig("BaseFactoryRefreshRate"),
                  factoryType,
                  BuildTable.STANDARD,
                  0));
        }
    }

    /** Writes tables that lead to the common ones. Tables that the operator made for a faction of this name stay. */
    private static void writeBuildTables(SHouse faction, int weight, int type) {
        String typeName = (type == SUnit.MEK) ? "" : SUnit.getTypeClassDesc(type);
        String fileName = SafeFileName.of(faction.getName() + "_" + SUnit.getWeightClassDesc(weight) + typeName + ".txt");
        ConcurrentHashMap<String, Integer> onlyCommon = new ConcurrentHashMap<>();
        onlyCommon.put(BuildTable.TABLE_MARK + COMMON_TABLE,
              CampaignMain.campaignMain.getIntegerConfig("BaseCommonBuildTableShares"));
        for (String folder : List.of(BuildTable.STANDARD, BuildTable.REWARD)) {
            File file = new File("./data/buildtables/" + folder + "/" + fileName);
            if (!file.exists()) {
                BuildTable.saveBuildTableFile(file, onlyCommon);
            }
        }
    }

    /**
     * Tells whether a faction will be dissolved when a player leaves it.
     *
     * @param faction the faction
     * @param leaver  the name of the player who leaves
     *
     * @return {@code true} if it is a single player faction without other players, online or not
     */
    public static boolean isLastPlayer(SHouse faction, String leaver) {
        if (!faction.isSinglePlayerFaction()) {
            return false;
        }
        boolean isOtherOnline = faction.getAllOnlinePlayers().values().stream()
                                      .anyMatch(player -> !player.getName().equalsIgnoreCase(leaver));
        return !isOtherOnline && !PlayerFiles.hasOtherMembers(faction.getName(), leaver);
    }

    /**
     * Removes a single player faction after its last player has left. Its planets then belong to nobody, and its
     * contracts with mercenaries end. Other factions, and those that still have a player, do not change.
     *
     * @param faction the faction that the player has left
     * @param leaver  the name of the player
     *
     * @return {@code true} if the faction was removed
     */
    public static boolean dissolveIfEmpty(SHouse faction, String leaver) {
        if (!isLastPlayer(faction, leaver)) {
            return false;
        }

        CampaignMain campaign = CampaignMain.campaignMain;
        for (MercHouse mercenaries : campaign.getMercHouses()) {
            for (ContractInfo contract : List.copyOf(mercenaries.getOutstandingContracts().values())) {
                if (faction.equals(contract.getEmployingHouse())) {
                    mercenaries.endContractOfEmployer(contract);
                }
            }
        }
        campaign.getUnresolvedContracts().removeIf(offer -> faction.equals(offer.getEmployingHouse()));

        for (Planet planet : campaign.getData().getAllPlanets()) {
            if (planet.getInfluence().getInfluence(faction.getId()) > 0) {
                releasePlanet((SPlanet) planet, faction);
            }
        }

        campaign.getData().removeHouse(faction.getId());
        // remembers that the number of the faction was used
        campaign.saveTopUnitID();
        campaign.updateHousePlanetUpdate();
        campaign.doSendToAllOnlinePlayers("PL|RPF|" + faction.getId(), false);
        return true;
    }

    private static void releasePlanet(SPlanet planet, SHouse faction) {
        SaveGroup.addPlanet(planet);
        Influences influences = planet.getInfluence();
        int released = influences.getInfluence(faction.getId());
        int unowned = influences.getInfluence(NO_FACTION);
        influences.removeHouse(faction);
        influences.updateHouse(NO_FACTION, unowned + released);

        SHouse oldOwner = planet.getOwner();
        planet.setOwner(oldOwner, planet.checkOwner(), true);
        planet.getUnitFactories().removeIf(factory -> factory.getFounder().equalsIgnoreCase(faction.getName()));
        if (faction.equals(oldOwner)) {
            planet.setBaysProvided(0);
        }
        planet.updateInfluences();
        planet.updated();
    }
}
