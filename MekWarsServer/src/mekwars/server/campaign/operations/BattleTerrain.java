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

package mekwars.server.campaign.operations;

import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.Predicate;

import megamek.common.board.BoardDimensions;
import megamek.common.loaders.MapSettings;
import megamek.logging.MMLogger;
import mekwars.common.AdvancedTerrain;
import mekwars.common.CampaignData;
import mekwars.common.Continent;
import mekwars.common.PlanetEnvironment;
import mekwars.common.PlanetEnvironments;
import mekwars.common.StaticMap;
import mekwars.common.Terrain;
import mekwars.common.campaign.operations.Operation;

/**
 * Where a battle takes place.
 * <p>
 * Continents with finished boards only take part if the server setting {@code UseStaticMaps} is on, the battle is on
 * the ground, and the operation does not need buildings, which only a generated map has. If a planet has nothing else,
 * MegaMek generates a map there.
 * <p>
 * An operation with {@code UseOperationMap} brings its own map, whatever the server setting is. The planet then only
 * decides the climate, and the terrain if the map is generated.
 *
 * @param continent   the continent, which has the climate
 * @param environment the terrain and the map
 */
record BattleTerrain(Continent continent, PlanetEnvironment environment) {
    private static final MMLogger LOGGER = MMLogger.create(BattleTerrain.class);

    /**
     * Chooses where to fight.
     *
     * @param planet        the continents of the planet; larger ones are chosen more often
     * @param operation     the kind of the battle
     * @param useStaticMaps whether the server plays on the finished boards of planets
     * @param random        the source of random numbers
     *
     * @return the place of the battle
     */
    static BattleTerrain choose(PlanetEnvironments planet, Operation operation, boolean useStaticMaps, Random random) {
        boolean hasOwnMap = operation.getBooleanValue("UseOperationMap");
        boolean canUseBoards = useStaticMaps
              && !hasOwnMap
              && (operation.getIntValue("TotalBuildings") <= 0)
              && (operation.getIntValue("MapMedium") == MapSettings.MEDIUM_GROUND);
        Predicate<PlanetEnvironment> isAllowed = environment -> canUseBoards || !StaticMap.isBoard(environment);

        Continent continent = planet.getRandomContinent(random, isAllowed);
        if (continent == null) {
            // only boards, which are not allowed here
            continent = planet.getRandomContinent(random, environment -> true);
        }
        if (continent == null) {
            LOGGER.warn("There is a battle on a planet without terrain. Add one with the planet editor.");
            PlanetEnvironment flatLand = new PlanetEnvironment();
            // the reader of the message needs a name
            flatLand.setName("Plains");
            return new BattleTerrain(new Continent(1, new Terrain(), new AdvancedTerrain()), flatLand);
        }

        PlanetEnvironment environment = continent.getEnvironment().getRandomEnvironment(random, isAllowed);
        if (environment == null) {
            environment = copy(continent.getEnvironment().getRandomEnvironment(random));
            environment.setStaticMap(false);
        }
        return new BattleTerrain(continent, hasOwnMap ? withOperationMap(environment, operation) : environment);
    }

    /**
     * Moves the battle into a region of a front. The weather and gravity stay those of the planet.
     *
     * @param names  the names of the terrains of the region; one of them is chosen
     * @param data   the terrains of the server
     * @param random the source of random numbers
     *
     * @return the place in the region, or this one if the server has none of the terrains
     */
    BattleTerrain inRegion(List<String> names, CampaignData data, Random random) {
        List<Terrain> terrains = names.stream().map(data::getTerrainByName).filter(Objects::nonNull).toList();
        if (terrains.isEmpty()) {
            return this;
        }
        Terrain terrain = terrains.get(random.nextInt(terrains.size()));
        PlanetEnvironment place = terrain.getRandomEnvironment(random, found -> !StaticMap.isBoard(found));
        return (place == null) ? this : new BattleTerrain(new Continent(1, terrain, continent.getAdvancedTerrain()), place);
    }

    private static PlanetEnvironment withOperationMap(PlanetEnvironment environment, Operation operation) {
        String mapName = operation.getValue("MapName").trim();
        BoardDimensions boards = new BoardDimensions(Math.max(1, operation.getIntValue("BoardSizeX")),
              Math.max(1, operation.getIntValue("BoardSizeY")));
        boolean isGenerated = mapName.isEmpty() || StaticMap.isGenerated(mapName);
        if (isGenerated && (boards.width() == 1) && (boards.height() == 1)) {
            // a normal map, whose size also depends on the armies
            return environment;
        }

        boolean isNamedBoard = !isGenerated && !StaticMap.isSurprise(mapName);
        BoardDimensions size = isNamedBoard ? StaticMap.findSize(mapName) : null;
        if (size == null) {
            if (isNamedBoard) {
                LOGGER.warn("The server does not have the board {} of the operation {}. Correct the map name, or put"
                      + " the file into data/boards.", mapName, operation.getName());
            }
            int width = operation.getIntValue("MapSizeX");
            int height = operation.getIntValue("MapSizeY");
            size = ((width > 0) && (height > 0)) ? new BoardDimensions(width, height) : StaticMap.DEFAULT_SIZE;
        }
        PlanetEnvironment operationMap = copy(environment);
        StaticMap.setMap(operationMap, isGenerated ? "generated" : mapName, boards, size);
        return operationMap;
    }

    /** Planets share their environments, so a battle must not change them. */
    private static PlanetEnvironment copy(PlanetEnvironment environment) {
        return new PlanetEnvironment(environment.toString());
    }
}
