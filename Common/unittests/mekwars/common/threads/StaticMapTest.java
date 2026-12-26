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

package mekwars.common.threads;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Dimension;
import java.util.List;

import megamek.common.board.Board;
import megamek.common.board.BoardDimensions;
import megamek.common.board.postprocess.TWBoardTransformer;
import megamek.common.loaders.MapSettings;
import megamek.common.options.GameOptions;
import megamek.common.planetaryConditions.PlanetaryConditions;
import megamek.server.ServerBoardHelper;
import mekwars.common.CampaignData;
import mekwars.common.PlanetEnvironment;
import mekwars.common.StaticMap;
import mekwars.common.Terrain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests that battles take place on finished boards, with the boards of MegaMek. */
class StaticMapTest {
    private static final String BOARD = "solaris/26x12 BorealReach";

    /** What a MegaMek host does with the settings that a client sends. It drops boards that it does not know. */
    private static MapSettings sendToHost(PlanetEnvironment environment) {
        // the client gets the environment as text
        PlanetEnvironment received = new PlanetEnvironment(environment.toString(""));
        MapSettings settings = ClientThread.createMapSettings(received, new Dimension(20, 15));
        settings.setBoardsAvailableVector(ServerBoardHelper.scanForBoards(settings));
        settings.removeUnavailable();
        settings.setNullBoards(MapSettings.BOARD_GENERATED);
        return settings;
    }

    private static Board build(MapSettings settings) {
        return TWBoardTransformer.instantiateBoardResolvingSettings(settings, new PlanetaryConditions(),
              new GameOptions());
    }

    private static PlanetEnvironment createEnvironment(String mapName, int columns, int rows, int width, int height) {
        PlanetEnvironment environment = new PlanetEnvironment();
        environment.setName("Test");
        StaticMap.setMap(environment, mapName, new BoardDimensions(columns, rows), new BoardDimensions(width, height));
        return environment;
    }

    @ParameterizedTest
    @ValueSource(strings = { BOARD, "/" + BOARD, "solaris\\26x12 BorealReach.board" })
    void hostPlaysOnTheBoardOfTheTerrain(String name) {
        Terrain terrain = StaticMap.createTerrain(name);
        assertEquals("Static Map: " + BOARD, terrain.getName());

        MapSettings settings = sendToHost(terrain.getEnvironments().getFirst());

        assertEquals(List.of("/" + BOARD), settings.getBoardsSelectedVector());
        Board board = build(settings);
        assertEquals(26, board.getWidth());
        assertEquals(12, board.getHeight());
    }

    @Test
    void missingBoardGivesAGeneratedMap() {
        MapSettings settings = sendToHost(StaticMap.createTerrain("solaris/Nothing").getEnvironments().getFirst());

        assertEquals(List.of(MapSettings.BOARD_GENERATED), settings.getBoardsSelectedVector());
        assertEquals(16, build(settings).getWidth());
    }

    @ParameterizedTest
    @ValueSource(strings = { "solaris/surprise", "solaris/RANDOM", "solaris/[SURPRISE]" })
    void surpriseTakesBoardsOfTheFolder(String name) {
        MapSettings settings = sendToHost(createEnvironment(name, 2, 1, 15, 15));

        assertEquals(2, settings.getBoardsSelectedVector().size());
        settings.chooseSurpriseBoards();
        for (String board : settings.getBoardsSelectedVector()) {
            assertTrue(board.startsWith("/solaris/15x15 "), board);
        }
        build(settings);
    }

    @Test
    void severalGeneratedBoards() {
        MapSettings settings = sendToHost(createEnvironment("generated", 2, 2, 18, 20));

        assertEquals(4, settings.getBoardsSelectedVector().size());
        Board board = build(settings);
        assertEquals(36, board.getWidth());
        assertEquals(40, board.getHeight());
    }

    @Test
    void otherTerrainKeepsTheSizeOfTheBattle() {
        PlanetEnvironment environment = createEnvironment(BOARD, 1, 1, 26, 12);
        environment.setStaticMap(false);

        MapSettings settings = sendToHost(environment);

        assertEquals(List.of(MapSettings.BOARD_GENERATED), settings.getBoardsSelectedVector());
        assertEquals(new BoardDimensions(20, 15), settings.getBoardSize());
    }

    @Test
    void campaignMakesEachTerrainOnce() {
        CampaignData data = new CampaignData();
        Terrain first = StaticMap.findTerrain(data, "Static Map: " + BOARD);
        Terrain second = StaticMap.findTerrain(data, "Static Map: solaris/15x15 Colosseum01");

        assertNotNull(first);
        assertNotNull(second);
        assertSame(first, StaticMap.findTerrain(data, "static map: /" + BOARD + ".board"));
        assertSame(second, data.getTerrain(second.getId()));
        assertNull(StaticMap.findTerrain(data, "Nowhere"));
        assertEquals(2, data.getAllTerrains().size());
    }

    @Test
    void findsBoards() {
        List<String> boards = StaticMap.findBoards();
        assertTrue(boards.contains(BOARD));
        assertFalse(boards.contains("solaris/Nothing"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "../boards/" + BOARD, "a#b", "a|b", "solaris" })
    void refusesOtherNames(String name) {
        assertNull(StaticMap.findSize(name));
    }
}
