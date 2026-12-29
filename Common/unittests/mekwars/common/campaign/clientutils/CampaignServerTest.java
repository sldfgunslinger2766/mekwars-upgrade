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
import java.util.function.BooleanSupplier;

import megamek.client.Client;
import megamek.common.Player;
import megamek.common.enums.GamePhase;
import megamek.common.game.Game;
import megamek.common.net.enums.PacketCommand;
import megamek.common.net.packets.Packet;
import megamek.common.options.OptionsConstants;
import mekwars.common.campaign.operations.BattleRole;
import mekwars.common.campaign.operations.BattleRole.Role;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests who can join a battle and what they can do there, with real connections. */
class CampaignServerTest {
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
        manager.setBattleRole(new BattleRole(name, role));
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

    /** A player who can pretend to be a bot, and send what the windows of MegaMek do not offer. */
    private static final class TestClient extends BattleClient {
        private final boolean isBot;

        private TestClient(String name, int port, boolean isBot) {
            super(name, "127.0.0.1", port);
            this.isBot = isBot;
        }

        @Override
        public boolean isBot() {
            return isBot;
        }

        private void loadNewGame() {
            send(new Packet(PacketCommand.LOAD_GAME, new Game()));
        }
    }
}
