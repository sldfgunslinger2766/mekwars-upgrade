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
package mekwars.livetest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Vector;

import megamek.client.Client;
import megamek.common.board.Board;
import megamek.common.board.Coords;
import megamek.common.enums.GamePhase;
import megamek.common.enums.MoveStepType;
import megamek.common.event.GameListenerAdapter;
import megamek.common.event.player.GamePlayerChatEvent;
import megamek.common.game.Game;
import megamek.common.moves.MovePath;
import megamek.common.units.Entity;
import megamek.common.units.Terrains;

/** Plays battles in the simplest legal way: deploys or walks on, then stands still and does not shoot. */
final class BattlePlayer {
    private static final int PAUSE_AFTER_ACTION = 700;
    private static final int PAUSE_IN_LOBBY = 2_700;
    private static final int LONGEST_WALK = 5;
    private static final int FACINGS = 6;
    /** Too little to destroy a unit, and a pilot survives a hit to the head */
    private static final int DAMAGE = 10;

    private final Log log;
    private final Map<Client, String> phases = new HashMap<>();
    private final Map<Client, Long> nextAction = new HashMap<>();
    private volatile boolean ready = false;

    BattlePlayer(Log log) {
        this.log = log;
    }

    /** @param isReady whether to press "Done" in the lobby as soon as the units are there */
    void setReady(boolean isReady) {
        ready = isReady;
    }

    /** Does the next thing in a battle, if there is one. */
    void play(Client client) {
        if ((client == null) || (client.getLocalPlayer() == null)) {
            return;
        }
        Game game = client.getGame();
        GamePhase phase = game.getPhase();
        if (!phases.containsKey(client)) {
            game.addGameListener(new GameListenerAdapter() {
                @Override
                public void gamePlayerChat(GamePlayerChatEvent event) {
                    log.add("BATTLE CHAT " + event.getMessage());
                }
            });
        }
        String text = "BATTLE round " + game.getRoundCount() + ' ' + phase + " units " + game.getNoOfEntities();
        if (!text.equals(phases.put(client, text))) {
            log.add(text);
        }
        long now = System.currentTimeMillis();
        if (now < nextAction.getOrDefault(client, 0L)) {
            return;
        }

        if (phase.isLounge()) {
            if (ready && (game.getEntitiesOwnedBy(client.getLocalPlayer()) > 0)) {
                sendDone(client, now);
            }
        } else if (phase.isVictory() || phase.isReport() || phase.isInitiativeReport() || phase.isEndReport()
                         || phase.isExchange()) {
            sendDone(client, now);
        } else if (client.isMyTurn()) {
            nextAction.put(client, now + PAUSE_AFTER_ACTION);
            Entity entity = phase.isDeployment()
                                  ? game.getEntity(game.getFirstDeployableEntityNum(game.getTurn()))
                                  : game.getFirstEntity(game.getTurn());
            if (entity != null) {
                play(client, game, phase, entity);
            }
        }
    }

    /** Lets a bomb from orbit hit an own unit at the end of the round. The player must be the Game Master of the battle. */
    void damage(Client client) {
        for (Entity entity : client.getGame().getPlayerEntities(client.getLocalPlayer(), false)) {
            Coords place = entity.getPosition();
            if (place != null) {
                log.add("DAMAGE " + entity.getShortName());
                client.sendChat("/ob " + (place.getX() + 1) + ' ' + (place.getY() + 1) + ' ' + DAMAGE + " 1");
                return;
            }
        }
        log.add("ERROR in damage: no unit is on the map");
    }

    private void sendDone(Client client, long now) {
        if (!client.getLocalPlayer().isDone()) {
            nextAction.put(client, now + PAUSE_IN_LOBBY);
            client.sendDone(true);
        }
    }

    private void play(Client client, Game game, GamePhase phase, Entity entity) {
        if (phase.isDeployment()) {
            deploy(client, game, entity);
        } else if (!phase.isMovement()) {
            client.sendAttackData(entity.getId(), new Vector<>());
        } else if (entity.isDeployed()) {
            client.moveEntity(entity.getId(), new MovePath(game, entity));
        } else {
            walkOn(client, game, entity);
        }
    }

    private void deploy(Client client, Game game, Entity entity) {
        Board board = game.getBoard();
        for (int x = 0; x < board.getWidth(); x++) {
            for (int y = 0; y < board.getHeight(); y++) {
                Coords place = new Coords(x, y);
                if (isFree(game, entity, place) && !board.getHex(place).containsTerrain(Terrains.WATER)) {
                    client.deploy(entity.getId(), place, 0, board.getBoardId(), 0, List.of(), false);
                    return;
                }
            }
        }
        log.add("ERROR: no place for " + entity.getShortName());
    }

    /** With MegaMek's Core rules, units walk onto the map in the first round. */
    private void walkOn(Client client, Game game, Entity entity) {
        Board board = game.getBoard();
        for (int facing = 0; facing < FACINGS; facing++) {
            for (int x = 0; x < board.getWidth(); x++) {
                for (int y = 0; y < board.getHeight(); y++) {
                    Coords place = new Coords(x, y);
                    if (!isFree(game, entity, place)) {
                        continue;
                    }
                    entity.setPosition(place);
                    entity.setFacing(facing);
                    MovePath path = new MovePath(game, entity);
                    path.addStep(MoveStepType.DEPLOY);
                    for (int step = 0; step < LONGEST_WALK; step++) {
                        MovePath longer = path.clone();
                        longer.addStep(MoveStepType.FORWARDS);
                        if (!longer.isMoveLegal()) {
                            break;
                        }
                        path = longer;
                    }
                    if (path.isMoveLegal()) {
                        client.moveEntity(entity.getId(), path);
                        return;
                    }
                }
            }
        }
        log.add("ERROR: no way onto the map for " + entity.getShortName());
    }

    private static boolean isFree(Game game, Entity entity, Coords place) {
        return game.getBoard().isLegalDeployment(place, entity) && !entity.isLocationProhibited(place)
                     && game.getEntitiesVector(place).isEmpty();
    }
}
