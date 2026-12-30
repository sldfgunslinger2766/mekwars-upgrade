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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import megamek.client.Client;
import megamek.common.Player;
import megamek.common.board.Board;
import megamek.common.enums.GamePhase;
import megamek.common.event.GameListenerAdapter;
import megamek.common.event.PostGameResolution;
import megamek.common.event.player.GamePlayerChatEvent;
import megamek.common.game.Game;
import megamek.common.loaders.MapSettings;
import megamek.common.net.enums.PacketCommand;
import megamek.common.net.packets.Packet;
import megamek.common.options.GameOptions;
import megamek.common.options.IOption;
import megamek.common.options.OptionsConstants;
import megamek.common.units.BipedMek;
import mekwars.common.campaign.operations.BattleRole;
import mekwars.common.campaign.operations.BattleRole.Role;
import mekwars.common.campaign.operations.MapAllowance;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Tests who can join a battle and what they can do there, with real connections. */
class CampaignServerTest {
    private static final String TICKET = "secret";
    private static final long TIMEOUT_NANOS = 20_000_000_000L;

    private final CampaignGameManager manager = new CampaignGameManager((name, isGameMaster) -> {});
    private final List<Client> clients = new ArrayList<>();
    private final List<String> chat = new ArrayList<>();
    private CampaignServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = new CampaignServer("", 0, manager) {
            @Override
            protected long getAdmissionWait() {
                return 1_500;
            }

            @Override
            public void sendServerChat(String message) {
                synchronized (chat) {
                    chat.add(message);
                }
                super.sendServerChat(message);
            }

            @Override
            public void sendServerChat(int connectionId, String message) {
                synchronized (chat) {
                    chat.add(message);
                }
                super.sendServerChat(connectionId, message);
            }
        };
    }

    @AfterEach
    void stopServer() {
        clients.forEach(Client::die);
        server.die();
    }

    private void setRole(String name, Role role) {
        manager.setBattleRole(new BattleRole(name, role, TICKET));
    }

    private TestClient connect(String name, boolean isBot) {
        TestClient client = new TestClient(name, server.getPort(), isBot);
        clients.add(client);
        assertTrue(client.connect());
        return client;
    }

    private TestClient join(String name, Role role) {
        setRole(name, role);
        TestClient client = connect(name, false);
        await(() -> findPlayer(name) != null);
        return client;
    }

    private Player findPlayer(String name) {
        return server.getGame().getPlayersList().stream().filter(player -> player.getName().equals(name)).findAny()
                     .orElse(null);
    }

    private static void await(BooleanSupplier condition) {
        long end = System.nanoTime() + TIMEOUT_NANOS;
        while (!condition.getAsBoolean()) {
            assertTrue(System.nanoTime() < end, "Timeout");
            try {
                Thread.sleep(20);
            } catch (InterruptedException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }

    private boolean hasChat(String text) {
        synchronized (chat) {
            return chat.stream().anyMatch(line -> line.contains(text));
        }
    }

    @Test
    void announcedPlayersJoin() {
        join("Hanse", Role.FIGHTER);
        join("Katrina", Role.OBSERVER);

        assertEquals(2, server.getGame().getPlayersList().size());
    }

    @Test
    void playerCanBeFasterThanTheAnnouncement() {
        connect("Hanse", false);
        assertNull(findPlayer("Hanse"));

        setRole("Hanse", Role.FIGHTER);

        await(() -> findPlayer("Hanse") != null);
    }

    @Test
    void strangersAndRefusedPlayersAreDisconnected() {
        setRole("Maximilian", Role.NONE);
        Client stranger = connect("Stranger", false);
        Client refused = connect("Maximilian", false);

        await(() -> server.getPendingConnection(0) == null && server.getPendingConnection(1) == null);

        assertEquals(List.of(), server.getGame().getPlayersList());
        assertNull(stranger.getLocalPlayer());
        assertNull(refused.getLocalPlayer());
    }

    @Test
    void nameOfAPlayerCannotBeUsedTwice() {
        join("Hanse", Role.FIGHTER);
        connect("hanse", false);

        await(() -> server.getPendingConnection(1) != null);
        await(() -> server.getPendingConnection(1) == null);

        assertEquals(1, server.getGame().getPlayersList().size());
    }

    @Test
    void botsOfThisComputerJoin() {
        connect("Princess 1", true);

        await(() -> findPlayer("Princess 1") != null);
        assertFalse(manager.isObserver(findPlayer("Princess 1")));
    }

    @Test
    void nobodyActsBeforeJoining() {
        join("Hanse", Role.FIGHTER);
        connect("Stranger", false);
        await(() -> server.getPendingConnection(1) != null);
        Game battle = (Game) server.getGame();

        server.handle(1, new Packet(PacketCommand.CHAT, "/reset"));
        server.handle(1, new Packet(PacketCommand.LOAD_GAME, new Game()));

        assertSame(battle, server.getGame());
        assertNotNull(findPlayer("Hanse"));
        assertFalse(hasChat("resets the server"));
    }

    @Test
    void nobodyLoadsAnotherGame() {
        TestClient client = join("Hanse", Role.FIGHTER);
        Game battle = (Game) server.getGame();

        await(client::isConnected);
        client.loadNewGame();

        await(() -> hasChat("Nobody may load a game"));
        assertSame(battle, server.getGame());
    }

    @Test
    void observersRunNoCommands() {
        Client observer = join("Katrina", Role.OBSERVER);
        Client fighter = join("Hanse", Role.FIGHTER);

        observer.sendChat("/roll 2d6");
        await(() -> hasChat("Observers may not run commands"));
        fighter.sendChat("/reset");
        await(() -> hasChat("Only the game master"));
        synchronized (chat) {
            chat.clear();
        }
        fighter.sendChat("/who");
        await(() -> hasChat("Hanse"));
    }

    @Test
    void botDoesNotGiveUpBecauseAPlayerSaysSo() {
        join("Hanse", Role.FIGHTER);
        TestClient bot = connect("Princess 1", true);
        await(() -> findPlayer("Princess 1") != null);
        Game battle = (Game) server.getGame();
        battle.getOptions().getOption(OptionsConstants.VICTORY_USE_KILL_COUNT).setValue(true);
        battle.setPhase(GamePhase.MOVEMENT);

        await(bot::isConnected);
        bot.sendChat("/defeat");

        await(() -> hasChat("does not give up"));
        assertFalse(findPlayer("Princess 1").admitsDefeat());
    }

    /** MegaMek keeps the seat of a player who loses the connection during the battle. */
    @Test
    void droppedPlayerGetsTheSeatBack() {
        Player dropped = new Player(7, "Hanse");
        dropped.setGhost(true);
        ((Game) server.getGame()).addPlayer(7, dropped);
        connect("Hanse", false);
        await(() -> server.getPendingConnection(0) != null);
        assertTrue(dropped.isGhost());

        setRole("Hanse", Role.FIGHTER);

        await(() -> !dropped.isGhost());
        assertEquals(List.of(dropped), server.getGame().getPlayersList());
    }

    private Player addGhost(String name, boolean isBot) {
        Player ghost = new Player(7, name);
        ghost.setBot(isBot);
        ghost.setGhost(true);
        ((Game) server.getGame()).addPlayer(7, ghost);
        return ghost;
    }

    private void awaitRefusal(int connectionId) {
        await(() -> server.getPendingConnection(connectionId) != null);
        await(() -> server.getPendingConnection(connectionId) == null);
    }

    @Test
    void nobodyTakesTheSeatOfADroppedPlayerWithoutTheTicket() {
        Player dropped = addGhost("Hanse", false);
        manager.setBattleRole(new BattleRole("Hanse", Role.FIGHTER, "another"));

        connect("Hanse", false);

        awaitRefusal(0);
        assertTrue(dropped.isGhost());
        assertEquals(List.of(dropped), server.getGame().getPlayersList());
    }

    /** MegaMek would give a bot the units of the player. */
    @Test
    void botDoesNotTakeTheSeatOfAPlayer() {
        Player dropped = addGhost("Hanse", false);

        connect("Hanse", true);

        awaitRefusal(0);
        assertTrue(dropped.isGhost());
        assertFalse(dropped.isBot());
    }

    @Test
    void botComesBackOnlyFromItsComputer() {
        Player dropped = addGhost("War Bot 1", true);
        manager.rememberBot("War Bot 1", "192.0.2.1");
        connect("War Bot 1", true);
        awaitRefusal(0);
        assertTrue(dropped.isGhost());

        manager.rememberBot("War Bot 1", "127.0.0.1");
        connect("War Bot 1", true);

        await(() -> !dropped.isGhost());
    }

    @Test
    void observersCannotChangeTheLobby() {
        TestClient observer = join("Katrina", Role.OBSERVER);
        await(observer::isConnected);
        Player player = findPlayer("Katrina");
        int team = player.getTeam();
        MapSettings before = getGame().getMapSettings();

        observer.sendRaw(PacketCommand.SENDING_MAP_SETTINGS, createMap(30));
        observer.sendRaw(PacketCommand.LOBBY_GENERATE_BOARD);
        Player changed = new Player(player.getId(), "Katrina");
        changed.setTeam(team + 1);
        observer.sendRaw(PacketCommand.PLAYER_UPDATE, changed);
        observer.sendRaw(PacketCommand.ENTITY_REMOVE, List.of(1));

        await(() -> countChat("Observers can only watch") == 3);
        assertSame(before, getGame().getMapSettings());
        assertEquals(0, getGame().getBoard().getWidth());
        assertEquals(team, player.getTeam());
    }

    @Test
    void observersNeedNotBeReadyAndCanChat() {
        TestClient observer = join("Katrina", Role.OBSERVER);
        await(observer::isConnected);
        await(() -> findPlayer("Katrina").isObserver());

        observer.sendDone(true);
        await(() -> hasChat("do not have to press"));
        assertFalse(findPlayer("Katrina").isDone());

        AtomicBoolean isHeard = new AtomicBoolean();
        observer.getGame().addGameListener(new GameListenerAdapter() {
            @Override
            public void gamePlayerChat(GamePlayerChatEvent event) {
                if (event.getMessage().contains("Good luck")) {
                    isHeard.set(true);
                }
            }
        });
        observer.sendChat("Good luck");
        await(isHeard::get);
    }

    @Test
    void observerWhoDefendsLaterIsAwaitedAgain() {
        TestClient player = join("Katrina", Role.OBSERVER);
        await(player::isConnected);
        await(() -> findPlayer("Katrina").isObserver());

        manager.setBattleRole(new BattleRole("Katrina", Role.FIGHTER, TICKET));
        player.sendDone(true);

        await(() -> findPlayer("Katrina").isDone() && !findPlayer("Katrina").isObserver());
    }

    /** MegaMek has no observers while it shows the result, so it would wait for everyone. */
    @Test
    void resultDoesNotWaitForObservers() {
        TestClient hanse = join("Hanse", Role.FIGHTER);
        await(hanse::isConnected);
        TestClient observer = join("Katrina", Role.OBSERVER);
        await(observer::isConnected);
        await(() -> findPlayer("Katrina") != null);
        // MegaMek ends the phase of the result when somebody joins during it, so wait until the server has finished
        // with the observer: it answers the messages of a player after that
        observer.sendDone(true);
        await(() -> hasChat("Observers do not have to"));
        addUnit("Hanse");
        AtomicBoolean isReported = new AtomicBoolean();
        getGame().addGameListener(new GameListenerAdapter() {
            @Override
            public void gameVictory(PostGameResolution event) {
                isReported.set(true);
            }
        });
        getGame().setPhase(GamePhase.VICTORY);

        observer.sendDone(true);
        observer.sendChat("Well fought");
        assertFalse(isReported.get());
        hanse.sendDone(true);

        await(isReported::get);
    }

    /** MegaMek itself ends such a phase as soon as somebody joins, so the others could not read the report. */
    @ParameterizedTest
    @EnumSource(value = GamePhase.class, names = { "INITIATIVE_REPORT", "END_REPORT", "VICTORY" })
    void joiningDoesNotEndAReport(GamePhase phase) {
        TestClient hanse = join("Hanse", Role.FIGHTER);
        // the server answers this after it has finished with the new player
        hanse.sendChat("/who");
        await(() -> hasChat("end list"));
        addUnit("Hanse");
        getGame().setPhase(phase);
        int round = getGame().getCurrentRound();

        TestClient observer = join("Katrina", Role.OBSERVER);
        await(observer::isConnected);
        // the server refuses this after it has finished with the observer
        observer.sendMapSettings(createMap(16));
        await(() -> hasChat("Observers can only watch"));

        assertEquals(phase, getGame().getPhase());
        assertEquals(round, getGame().getCurrentRound());
        assertFalse(findPlayer("Hanse").isDone());
        // MegaMek would go on with this incomplete game when the players leave at the end of the test
        getGame().setPhase(GamePhase.LOUNGE);
    }

    @Test
    void observersCannotPause() {
        TestClient observer = join("Katrina", Role.OBSERVER);
        TestClient fighter = join("Hanse", Role.FIGHTER);
        await(observer::isConnected);
        await(fighter::isConnected);

        observer.sendPause();
        await(() -> hasChat("Observers can only watch"));
        assertFalse(hasChat("Game is paused"));
        fighter.sendPause();
        await(() -> hasChat("Game is paused"));

        observer.sendUnpause();
        await(() -> countChat("Observers can only watch") == 2);
        assertFalse(hasChat("Game is resumed"));
        fighter.sendUnpause();
        await(() -> hasChat("Game is resumed"));
    }

    @Test
    void strangersCannotPauseBeforeJoining() {
        TestClient stranger = connect("Stranger", false);
        await(() -> server.getPendingConnection(0) != null);

        stranger.sendPause();

        awaitRefusal(0);
        assertFalse(hasChat("Game is paused"));
    }

    private Game getGame() {
        return (Game) server.getGame();
    }

    private long countChat(String text) {
        synchronized (chat) {
            return chat.stream().filter(line -> line.contains(text)).count();
        }
    }

    private static MapSettings createMap(int width) {
        MapSettings settings = MapSettings.getInstance();
        settings.setBoardSize(width, 17);
        settings.setMapSize(1, 1);
        settings.setBoardsSelectedVector(List.of(MapSettings.BOARD_GENERATED));
        return settings;
    }

    private TestClient joinWithMaps(String name, int limit) {
        TestClient client = join(name, Role.FIGHTER);
        manager.setMapAllowance(new MapAllowance(name, 1, limit));
        await(client::isConnected);
        await(() -> client.getLocalPlayer() != null);
        return client;
    }

    private void addUnit(String playerName) {
        BipedMek unit = new BipedMek();
        unit.setOwner(findPlayer(playerName));
        unit.setId(getGame().getNoOfEntities());
        getGame().addEntity(unit);
    }

    private Board awaitNewMap(Board previous) {
        await(() -> (getGame().getBoard() != previous) && (getGame().getBoard().getWidth() > 0));
        return getGame().getBoard();
    }

    @Test
    void eachPlayerGetsALimitedNumberOfNewMaps() {
        TestClient hanse = joinWithMaps("Hanse", 1);
        TestClient theodore = joinWithMaps("Theodore", 1);
        hanse.sendMapSettings(createMap(16));

        hanse.sendLobbyBoardGenerationRequest();
        Board free = awaitNewMap(getGame().getBoard());
        hanse.sendLobbyBoardGenerationRequest();
        Board second = awaitNewMap(free);
        hanse.sendLobbyBoardGenerationRequest();
        await(() -> hasChat("You cannot ask for another map"));
        assertSame(second, getGame().getBoard());

        theodore.sendLobbyBoardGenerationRequest();
        Board third = awaitNewMap(second);
        theodore.sendLobbyBoardGenerationRequest();
        await(() -> countChat("You cannot ask for another map") == 2);
        assertSame(third, getGame().getBoard());
    }

    /** Players must not get around the limit with new settings, which make MegaMek drop the map. */
    @Test
    void settingsOfTheMapAreSettledOnceItExists() {
        TestClient hanse = joinWithMaps("Hanse", 1);
        hanse.sendMapSettings(createMap(16));
        hanse.sendLobbyBoardGenerationRequest();
        Board map = awaitNewMap(getGame().getBoard());

        // the client of the second player sends the same settings on its own
        hanse.sendMapSettings(createMap(16));
        hanse.sendMapSettings(createMap(30));
        await(() -> hasChat("The map of this battle is settled"));
        IOption basements = new GameOptions().getOption(OptionsConstants.BASE_RANDOM_BASEMENTS);
        basements.setValue(!getGame().getOptions().booleanOption(OptionsConstants.BASE_RANDOM_BASEMENTS));
        hanse.sendGameOptions("", new Vector<>(List.of(basements)));
        await(() -> countChat("The map of this battle is settled") == 2);

        assertSame(map, getGame().getBoard());
        assertEquals(16, getGame().getMapSettings().getBoardWidth());
    }

    @Test
    void playersSeeTheMapBeforeTheBattleBegins() {
        TestClient hanse = joinWithMaps("Hanse", 1);
        join("Katrina", Role.OBSERVER);
        hanse.sendMapSettings(createMap(16));
        await(() -> getGame().getMapSettings().getBoardWidth() == 16);
        addUnit("Hanse");

        hanse.sendDone(true);

        Board map = awaitNewMap(null);
        await(() -> hasChat("This is the map of the battle"));
        assertTrue(getGame().getPhase().isLounge());
        assertFalse(findPlayer("Hanse").isDone());

        // the observer is never ready, but the battle does not wait
        hanse.sendDone(true);
        await(() -> !getGame().getPhase().isLounge());
        assertSame(map, getGame().getBoard());
    }

    @Test
    void newOperationStartsCountingAgain() {
        TestClient hanse = joinWithMaps("Hanse", 0);
        hanse.sendMapSettings(createMap(16));
        hanse.sendLobbyBoardGenerationRequest();
        Board map = awaitNewMap(getGame().getBoard());
        hanse.sendLobbyBoardGenerationRequest();
        await(() -> hasChat("You cannot ask for another map"));

        manager.setMapAllowance(new MapAllowance("Hanse", 2, 1));
        hanse.sendLobbyBoardGenerationRequest();

        awaitNewMap(map);
    }

    /** A player who can pretend to be a bot, and send what the windows of MegaMek do not offer. */
    private static final class TestClient extends BattleClient {
        private final boolean isBot;

        private TestClient(String name, int port, boolean isBot) {
            super(name, "127.0.0.1", port);
            setTicket(TICKET);
            this.isBot = isBot;
        }

        @Override
        public boolean isBot() {
            return isBot;
        }

        private void sendRaw(PacketCommand command, Object... data) {
            send(new Packet(command, data));
        }

        private void loadNewGame() {
            send(new Packet(PacketCommand.LOAD_GAME, new Game()));
        }
    }
}
