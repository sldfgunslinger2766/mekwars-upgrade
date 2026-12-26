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

package mekwars.common;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import jakarta.annotation.Nullable;
import megamek.common.Configuration;
import megamek.common.board.Board;
import megamek.common.board.BoardDimensions;
import megamek.common.loaders.MapSettings;
import megamek.common.util.fileUtils.MegaMekFile;
import megamek.logging.MMLogger;
import megamek.server.ServerBoardHelper;

/**
 * Battles on finished boards, the {@code .board} files in {@code data/boards}, instead of maps that MegaMek generates.
 * <p>
 * A planet gets such a board as a continent whose terrain is named {@code Static Map: <folder>/<board>}. The name says
 * all that is needed to make the terrain, so it is not in {@code terrain.xml}: {@link #findTerrain} makes it when a
 * planet uses it.
 * <p>
 * The map name of an environment is a board, {@code generated}, or {@code surprise} (also {@code random}) for any board
 * of the right size. A folder can stand before {@code surprise}. Boards are named by their path in {@code data/boards},
 * without {@code .board}.
 */
public final class StaticMap {
    private static final MMLogger LOGGER = MMLogger.create(StaticMap.class);

    /** What the names of the terrains with a single board start with */
    public static final String TERRAIN_PREFIX = "Static Map: ";
    /** The size of a normal board, in hexes. It counts if the size is not known. */
    public static final BoardDimensions DEFAULT_SIZE = new BoardDimensions(16, 17);

    private static final String EXTENSION = ".board";
    /** Characters that separate values in the messages, the saved planets or the XML files */
    private static final String FORBIDDEN_CHARACTERS = "#|$~*^<>&\n\r";
    /** How many boards a surprise can be. MegaMek sends their names to all players. */
    private static final int MAX_SURPRISE_BOARDS = 20;

    private StaticMap() {}

    /**
     * @param environment a terrain to play on
     *
     * @return whether its map is a finished board, or several, and not generated
     */
    public static boolean isBoard(PlanetEnvironment environment) {
        return environment.isStaticMap() && !isGenerated(environment.getStaticMapName());
    }

    /**
     * @param mapName the map name of an environment or an operation
     *
     * @return whether MegaMek generates the map
     */
    public static boolean isGenerated(String mapName) {
        return "generated".equals(getKeyword(mapName));
    }

    /**
     * @param mapName the map name of an environment or an operation
     *
     * @return whether the map is any board of the right size
     */
    public static boolean isSurprise(String mapName) {
        String keyword = getKeyword(mapName);
        return "surprise".equals(keyword) || "random".equals(keyword);
    }

    /** The name without its folder, and without the brackets that MegaMek puts around the special names. */
    private static String getKeyword(String mapName) {
        String name = normalize(mapName);
        return name.substring(name.lastIndexOf('/') + 1).replaceAll("[\\[\\]]", "").toLowerCase(Locale.ROOT);
    }

    /** The path of a board in {@code data/boards}, with {@code /} between folders but not at the start. */
    private static String normalize(String boardName) {
        String name = boardName.trim().replace('\\', '/');
        while (name.startsWith("/")) {
            name = name.substring(1);
        }
        return name.toLowerCase(Locale.ROOT).endsWith(EXTENSION) ?
                     name.substring(0, name.length() - EXTENSION.length()) :
                     name;
    }

    /**
     * @param terrainName the name of a terrain
     *
     * @return whether a terrain with this name is a single board that {@link #findTerrain} can make
     */
    public static boolean isTerrainName(String terrainName) {
        return terrainName.regionMatches(true, 0, TERRAIN_PREFIX, 0, TERRAIN_PREFIX.length());
    }

    /**
     * @param boardName the path of a board
     *
     * @return the name of the terrain with this board
     */
    public static String getTerrainName(String boardName) {
        return TERRAIN_PREFIX + normalize(boardName);
    }

    /**
     * Finds a terrain by its name. If it is a board that no planet had before, this makes the terrain and adds it to
     * the campaign.
     *
     * @param data        the campaign
     * @param terrainName the name of the terrain
     *
     * @return the terrain, or {@code null} if there is none. A board whose file is missing gives a terrain too, so that
     *       planets keep it until the file is back.
     */
    public static @Nullable Terrain findTerrain(CampaignData data, String terrainName) {
        synchronized (data) {
            if (!isTerrainName(terrainName)) {
                return data.getTerrainByName(terrainName);
            }
            String boardName = terrainName.substring(TERRAIN_PREFIX.length());
            Terrain terrain = data.getTerrainByName(getTerrainName(boardName));
            if (terrain == null) {
                terrain = createTerrain(boardName);
                terrain.setId(data.getUnusedTerrainID());
                data.addTerrain(terrain);
            }
            return terrain;
        }
    }

    /**
     * Makes a terrain that consists of one board.
     *
     * @param boardName the path of the board
     *
     * @return the terrain, which does not belong to a campaign yet
     */
    public static Terrain createTerrain(String boardName) {
        BoardDimensions size = findSize(boardName);
        if (size == null) {
            LOGGER.warn("There is no board {} in {}. Battles there get a generated map. Put the file there, or remove"
                  + " the continent from the planets.", normalize(boardName), Configuration.boardsDir());
            size = DEFAULT_SIZE;
        }
        PlanetEnvironment environment = new PlanetEnvironment();
        environment.setName(getTerrainName(boardName));
        environment.setEnvironmentalProb(1);
        setMap(environment, normalize(boardName), new BoardDimensions(1, 1), size);

        Terrain terrain = new Terrain();
        terrain.setName(getTerrainName(boardName));
        terrain.getEnvironments().add(environment);
        return terrain;
    }

    /**
     * Sets the map of an environment.
     *
     * @param environment the environment to change
     * @param mapName     a board, {@code surprise} or {@code generated}
     * @param boards      how many boards the map is wide and high
     * @param size        the size of each board, in hexes
     */
    public static void setMap(PlanetEnvironment environment, String mapName, BoardDimensions boards,
          BoardDimensions size) {
        environment.setStaticMap(true);
        environment.setStaticMapName(mapName);
        environment.setXSize(boards.width());
        environment.setYSize(boards.height());
        environment.setXBoardSize(size.width());
        environment.setYBoardSize(size.height());
    }

    /**
     * @param boardName the path of a board
     *
     * @return the size of the board in hexes, or {@code null} if there is no such board or its name cannot be used
     */
    public static @Nullable BoardDimensions findSize(String boardName) {
        String name = normalize(boardName);
        if (!isValidName(name)) {
            return null;
        }
        BoardDimensions size = Board.getSize(new MegaMekFile(Configuration.boardsDir(), name + EXTENSION).getFile());
        return ((size == null) || (size.width() < 1) || (size.height() < 1)) ? null : size;
    }

    private static boolean isValidName(String name) {
        boolean hasForbiddenCharacter = name.chars().anyMatch(character -> FORBIDDEN_CHARACTERS.indexOf(character) >= 0);
        return !name.isEmpty() && !hasForbiddenCharacter && !List.of(name.split("/")).contains("..");
    }

    /**
     * @return the paths of all boards in {@code data/boards}, in alphabetical order; empty if there are none
     */
    public static List<String> findBoards() {
        Path folder = Configuration.boardsDir().toPath();
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(folder)) {
            return files.map(file -> folder.relativize(file).toString())
                         .filter(name -> name.toLowerCase(Locale.ROOT).endsWith(EXTENSION))
                         .map(StaticMap::normalize)
                         .filter(StaticMap::isValidName)
                         .sorted(String.CASE_INSENSITIVE_ORDER)
                         .toList();
        } catch (IOException ex) {
            LOGGER.error(ex, "Could not read the boards in {}", folder);
            return List.of();
        }
    }

    /**
     * Selects the boards of a battle. Places without a suitable board get a generated one, so the settings for the map
     * generator should be set too.
     *
     * @param mapSettings the settings to change
     * @param environment the terrain, with a {@link PlanetEnvironment#isStaticMap() static map}
     */
    public static void selectBoards(MapSettings mapSettings, PlanetEnvironment environment) {
        mapSettings.setBoardSize(positiveOr(environment.getXBoardSize(), DEFAULT_SIZE.width()),
              positiveOr(environment.getYBoardSize(), DEFAULT_SIZE.height()));
        mapSettings.setMapSize(positiveOr(environment.getXSize(), 1), positiveOr(environment.getYSize(), 1));
        int count = mapSettings.getMapWidth() * mapSettings.getMapHeight();

        String mapName = environment.getStaticMapName();
        List<String> boards = isGenerated(mapName) ? List.of() : findSuitableBoards(mapSettings, mapName);
        if (boards.isEmpty() && !isGenerated(mapName)) {
            LOGGER.warn("There is no board {} with {}x{} hexes in {}. MegaMek generates the map instead.", mapName,
                  mapSettings.getBoardWidth(), mapSettings.getBoardHeight(), Configuration.boardsDir());
        }

        List<String> selected = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            selected.add(boards.isEmpty() ? MapSettings.BOARD_GENERATED : chooseBoard(boards));
        }
        mapSettings.setBoardsSelectedVector(selected);
    }

    private static int positiveOr(int value, int defaultValue) {
        return (value > 0) ? value : defaultValue;
    }

    /**
     * MegaMek's own search gives the names, because the host drops a board whose name is not exactly the same.
     */
    private static List<String> findSuitableBoards(MapSettings mapSettings, String mapName) {
        String name = normalize(mapName);
        List<String> boards = ServerBoardHelper.scanForBoards(mapSettings);
        if (isSurprise(mapName)) {
            String folder = name.substring(0, name.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
            return boards.stream()
                         .filter(board -> normalize(board).toLowerCase(Locale.ROOT).startsWith(folder))
                         .toList();
        }
        return boards.stream().filter(board -> normalize(board).equalsIgnoreCase(name)).limit(1).toList();
    }

    /** With several boards, MegaMek chooses one of them when the battle begins, and does not show it before. */
    private static String chooseBoard(List<String> boards) {
        if (boards.size() == 1) {
            return boards.getFirst();
        }
        List<String> shuffled = new ArrayList<>(boards);
        Collections.shuffle(shuffled);
        return MapSettings.BOARD_SURPRISE
                     + String.join("\n", shuffled.subList(0, Math.min(MAX_SURPRISE_BOARDS, shuffled.size())));
    }
}
