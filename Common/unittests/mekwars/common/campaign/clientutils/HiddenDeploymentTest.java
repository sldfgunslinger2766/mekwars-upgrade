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

package mekwars.common.campaign.clientutils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import megamek.common.Player;
import megamek.common.board.Board;
import megamek.common.board.Coords;
import megamek.common.enums.GamePhase;
import megamek.common.game.Game;
import megamek.common.loaders.MapSettings;
import megamek.common.options.OptionsConstants;
import megamek.common.units.BipedMek;
import megamek.common.units.Entity;
import mekwars.common.campaign.Buildings;
import mekwars.common.campaign.operations.HiddenUnitsLimit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests that hidden units can deploy with walk-on deployment, and that the others still walk on. */
class HiddenDeploymentTest {
    private static final int WIDTH = 32;
    private static final int HEIGHT = 17;

    private final Game game = new Game();
    private final Board board = new Board(WIDTH, HEIGHT);
    private final Player attacker = new Player(0, "Attacker");
    private final Player defender = new Player(1, "Defender");
    private Entity attackerUnit;
    private Entity visibleUnit;
    private Entity hiddenUnit;

    @BeforeEach
    void createGame() {
        // the Core rules always use walk-on deployment
        game.initializeRulesManager(OptionsConstants.RULES_CORE);
        game.getOptions().getOption(OptionsConstants.ADVANCED_HIDDEN_UNITS).setValue(true);
        MapSettings map = MapSettings.getInstance();
        map.setBoardSize(WIDTH / 2, HEIGHT);
        map.setMapSize(2, 1);
        game.setMapSettings(map);
        game.addPlayer(0, attacker);
        game.addPlayer(1, defender);
        attacker.setStartingPos(Board.START_N);
        defender.setStartingPos(Board.START_S);
        attackerUnit = addUnit(attacker);
        visibleUnit = addUnit(defender);
        hiddenUnit = addUnit(defender);
        hiddenUnit.setHidden(true);
        game.setPhase(GamePhase.DEPLOYMENT);
    }

    private Entity addUnit(Player owner) {
        Entity unit = new BipedMek();
        unit.setOwner(owner);
        unit.setId(game.getNoOfEntities());
        game.addEntity(unit);
        return unit;
    }

    private static boolean canWalkOn(Entity unit) {
        return Game.rulesManager.getRulesGame().canWalkOnThisRound(unit);
    }

    @Test
    void hiddenUnitsDeployFirstAndOthersWalkOnInRoundTwo() {
        HiddenDeployment.prepare(game, HiddenUnitsLimit.UNLIMITED);

        game.setCurrentRound(1);
        assertTrue(hiddenUnit.shouldDeploy(1));
        // MegaMek skips units in the deployment phase that can walk on
        assertFalse(canWalkOn(hiddenUnit));
        assertFalse(canWalkOn(visibleUnit));
        assertFalse(canWalkOn(attackerUnit));
        assertFalse(attackerUnit.shouldDeploy(1));

        game.setCurrentRound(2);
        assertTrue(canWalkOn(visibleUnit));
        assertTrue(canWalkOn(attackerUnit));
        assertEquals(Board.START_N, attackerUnit.getStartingPos());
    }

    /** Deep zones are at an edge for MegaMek, so the same order counts there */
    @Test
    void unitsInDeepZonesKeepTheOrder() {
        DeploymentZone.assign(attacker, Buildings.NORTH_DEEP, game.getMapSettings());
        DeploymentZone.assign(defender, Buildings.SOUTH_DEEP, game.getMapSettings());
        int offset = HEIGHT / 5;

        HiddenDeployment.prepare(game, HiddenUnitsLimit.UNLIMITED);

        assertEquals(HiddenDeployment.HIDDEN_ROUND, hiddenUnit.getDeployRound());
        assertTrue(board.isLegalDeployment(new Coords(5, HEIGHT - 1), hiddenUnit));
        assertTrue(board.isLegalDeployment(new Coords(5, HEIGHT - 1 - offset), hiddenUnit));
        assertFalse(board.isLegalDeployment(new Coords(5, HEIGHT / 2), hiddenUnit));

        game.setCurrentRound(1);
        assertFalse(canWalkOn(attackerUnit));
        assertFalse(canWalkOn(visibleUnit));
        game.setCurrentRound(HiddenDeployment.WALK_ON_ROUND);
        game.setPhase(GamePhase.MOVEMENT);
        assertTrue(canWalkOn(attackerUnit));
        assertTrue(canWalkOn(visibleUnit));
        assertFalse(board.isLegalDeployment(new Coords(5, 0), attackerUnit));
        assertTrue(board.isLegalDeployment(new Coords(5, offset), attackerUnit));
        assertFalse(board.isLegalDeployment(new Coords(5, offset + 1), attackerUnit));
        assertTrue(board.isLegalDeployment(new Coords(5, HEIGHT - 1 - offset), visibleUnit));
    }

    @Test
    void hiddenUnitsAlwaysDeployBeforeTheFirstInitiative() {
        hiddenUnit.setDeployRound(3);
        HiddenDeployment.prepare(game, HiddenUnitsLimit.UNLIMITED);
        assertEquals(HiddenDeployment.HIDDEN_ROUND, hiddenUnit.getDeployRound());
        assertTrue(hiddenUnit.shouldDeploy(0));
    }

    @Test
    void unitsAboveTheLimitWalkOn() {
        Entity secondHiddenUnit = addUnit(defender);
        secondHiddenUnit.setHidden(true);

        List<Entity> excess = HiddenDeployment.prepare(game, new HiddenUnitsLimit(HiddenUnitsLimit.Type.UNITS, 1));

        assertEquals(List.of(secondHiddenUnit), excess);
        assertTrue(hiddenUnit.isHidden());
        assertFalse(secondHiddenUnit.isHidden());
        assertEquals(HiddenDeployment.WALK_ON_ROUND, secondHiddenUnit.getDeployRound());
    }

    @Test
    void laterReinforcementsStayLater() {
        attackerUnit.setDeployRound(5);
        HiddenDeployment.prepare(game, HiddenUnitsLimit.UNLIMITED);
        assertEquals(5, attackerUnit.getDeployRound());
    }

    @Test
    void changesNothingWithoutHiddenUnits() {
        hiddenUnit.setHidden(false);
        HiddenDeployment.prepare(game, HiddenUnitsLimit.UNLIMITED);
        assertUnchanged();
    }

    @Test
    void changesNothingIfTheOptionIsOff() {
        game.getOptions().getOption(OptionsConstants.ADVANCED_HIDDEN_UNITS).setValue(false);
        HiddenDeployment.prepare(game, HiddenUnitsLimit.UNLIMITED);
        assertUnchanged();
    }

    @Test
    void changesNothingWithoutWalkOnDeployment() {
        game.getOptions().getOption(OptionsConstants.BASE_WALK_ON_DEPLOYMENT).setValue(false);
        game.initializeRulesManager(OptionsConstants.RULES_TW);
        HiddenDeployment.prepare(game, HiddenUnitsLimit.UNLIMITED);
        assertUnchanged();
    }

    private void assertUnchanged() {
        for (Entity unit : game.getEntitiesVector()) {
            assertEquals(0, unit.getDeployRound());
            assertEquals(Board.START_NONE, unit.getStartingPos(false));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = { Board.START_NW, Board.START_N, Board.START_NE, Board.START_E, Board.START_SE, Board.START_S,
                          Board.START_SW, Board.START_W, Board.START_EDGE, Board.START_CENTER, Board.START_ANY })
    void hiddenUnitsHaveRoomToDeploy(int edge) {
        defender.setStartingPos(edge);
        HiddenDeployment.prepare(game, HiddenUnitsLimit.UNLIMITED);

        assertFalse(canWalkOn(hiddenUnit));
        int hexes = 0;
        for (int x = 0; x < WIDTH; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                if (board.isLegalDeployment(new Coords(x, y), hiddenUnit)) {
                    hexes++;
                }
            }
        }
        assertTrue(hexes >= 50, "only " + hexes + " hexes");
    }

    @Test
    void hiddenUnitsStayOnTheirSide() {
        HiddenDeployment.prepare(game, HiddenUnitsLimit.UNLIMITED);

        assertTrue(board.isLegalDeployment(new Coords(0, HEIGHT - 1), hiddenUnit));
        assertTrue(board.isLegalDeployment(new Coords(WIDTH - 1, HEIGHT - 1), hiddenUnit));
        assertFalse(board.isLegalDeployment(new Coords(0, HEIGHT / 2), hiddenUnit));
        assertFalse(board.isLegalDeployment(new Coords(0, 0), hiddenUnit));
    }
}
