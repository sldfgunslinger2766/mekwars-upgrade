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

import java.util.ArrayList;
import java.util.List;

import megamek.common.Player;
import megamek.common.board.Board;
import megamek.common.game.Game;
import megamek.common.loaders.MapSettings;
import megamek.common.options.OptionsConstants;
import megamek.common.rules.RulesGame;
import megamek.common.units.Entity;
import megamek.logging.MMLogger;
import mekwars.common.campaign.operations.HiddenUnitsLimit;

/**
 * Lets hidden units and walk-on deployment work together. MegaMek gives units that can walk on no turn in the deployment
 * phase, and hidden units none in the movement phase, so hidden units that start at an edge would never come.
 * <p>
 * As in the Core rules, hidden units therefore deploy before the first initiative; here they do so in an area at their
 * edge. All other units of both sides walk on from round 2.
 */
public final class HiddenDeployment {
    private static final MMLogger LOGGER = MMLogger.create(HiddenDeployment.class);

    /** Hidden units deploy before the first initiative, as in the Core rules. MegaMek calls this round 0. */
    static final int HIDDEN_ROUND = 0;
    /** The first round in which units walk on if there are hidden units */
    static final int WALK_ON_ROUND = 2;
    /** Hidden units deploy in the third of the map that is next to their edge, or in a quarter at a corner */
    private static final int DEPTH_DIVISOR = 3;

    private HiddenDeployment() {}

    /**
     * Prepares the deployment. This has to happen on the host, after the players are done in the lounge and before
     * MegaMek plans the deployment.
     *
     * @param game  the game on the host
     * @param limit how many units each player may hide
     *
     * @return the units that are no longer hidden, because their player has hidden too many
     */
    public static List<Entity> prepare(Game game, HiddenUnitsLimit limit) {
        RulesGame rules = Game.rulesManager.getRulesGame();
        MapSettings map = game.getMapSettings();
        boolean isHidingAllowed = game.getOptions().booleanOption(OptionsConstants.ADVANCED_HIDDEN_UNITS);
        if (!isHidingAllowed || (map.getMedium() != MapSettings.MEDIUM_GROUND)) {
            return List.of();
        }
        List<Entity> excess = new ArrayList<>();
        for (Player player : game.getPlayersList()) {
            excess.addAll(limit.findExcess(game.getPlayerEntities(player, false)));
        }
        for (Entity unit : excess) {
            unit.setHidden(false);
        }
        if (rules.isWalkOnDeployment() && hasHiddenUnits(game)) {
            planDeployment(game, rules);
        }
        return excess;
    }

    private static void planDeployment(Game game, RulesGame rules) {
        MapSettings map = game.getMapSettings();
        int width = map.getBoardWidth() * map.getMapWidth();
        int height = map.getBoardHeight() * map.getMapHeight();
        int hiddenCount = 0;
        int walkOnCount = 0;
        for (Entity unit : game.getEntitiesVector()) {
            // units that do not start at an edge never walk on, so MegaMek deploys them as usual
            boolean isAtEdge = rules.restrictDeploymentWidth(unit.getOwner(), unit.getStartingPos());
            if (unit.isHidden()) {
                unit.setDeployRound(HIDDEN_ROUND);
                hiddenCount++;
                if (isAtEdge) {
                    setHiddenArea(unit, width, height);
                }
            } else if (isAtEdge) {
                unit.setDeployRound(Math.max(unit.getDeployRound(), WALK_ON_ROUND));
                walkOnCount++;
            }
        }
        LOGGER.info("{} hidden units deploy before the first initiative, {} units walk on from round {}.", hiddenCount,
              walkOnCount, WALK_ON_ROUND);
    }

    private static boolean hasHiddenUnits(Game game) {
        for (Entity unit : game.getEntitiesVector()) {
            if (unit.isHidden()) {
                return true;
            }
        }
        return false;
    }

    private static void setHiddenArea(Entity unit, int width, int height) {
        int right = width - 1;
        int bottom = height - 1;
        int middleX = right / 2;
        int middleY = bottom / 2;
        int depthX = right / DEPTH_DIVISOR;
        int depthY = bottom / DEPTH_DIVISOR;
        switch (unit.getStartingPos()) {
            case Board.START_NW -> setArea(unit, 0, 0, middleX, middleY);
            case Board.START_N -> setArea(unit, 0, 0, right, depthY);
            case Board.START_NE -> setArea(unit, right - middleX, 0, right, middleY);
            case Board.START_E -> setArea(unit, right - depthX, 0, right, bottom);
            case Board.START_SE -> setArea(unit, right - middleX, bottom - middleY, right, bottom);
            case Board.START_S -> setArea(unit, 0, bottom - depthY, right, bottom);
            case Board.START_SW -> setArea(unit, 0, bottom - middleY, middleX, bottom);
            case Board.START_W -> setArea(unit, 0, 0, depthX, bottom);
            // all edges at once, which is not a rectangle
            default -> unit.setStartingPos(Board.START_CENTER);
        }
    }

    private static void setArea(Entity unit, int left, int top, int right, int bottom) {
        unit.setStartingPos(Board.START_ANY);
        unit.setStartingAnyNWx(left);
        unit.setStartingAnyNWy(top);
        unit.setStartingAnySEx(right);
        unit.setStartingAnySEy(bottom);
    }
}
