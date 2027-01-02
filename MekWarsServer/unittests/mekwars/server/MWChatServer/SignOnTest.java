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

package mekwars.server.MWChatServer;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import mekwars.common.campaign.clientutils.protocol.CConnector;
import mekwars.connection.ServerCertificate;
import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.MWClientInfo;
import mekwars.server.MWServ;
import mekwars.server.ServerWrapper;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.bot.BotHostManager;
import mekwars.server.campaign.bot.BotPlayerManager;
import mekwars.server.campaign.commands.EnrollCommand;
import mekwars.server.util.FirstAdministrator;
import mekwars.server.util.MWPasswd;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

/** Tests who gets into the server, with the lines that a client sends. No real connections are made. */
class SignOnTest {
    @TempDir
    private static Path certificateFolder;
    private static ServerCertificate certificate;

    @BeforeAll
    static void createCertificate() throws IOException {
        Path file = certificateFolder.resolve("server.p12");
        ServerCertificate.create(file, "password");
        certificate = ServerCertificate.load(file, "password");
    }

    private TestCampaign campaign;
    private MWServ server;
    private ServerWrapper communicator;

    @BeforeEach
    void startServer() throws Exception {
        campaign = new TestCampaign();
        server = campaign.server();
        when(server.getConfigParam("SERVER_IP")).thenReturn("127.0.0.1");
        when(server.getConfigParam("SERVER_PORT")).thenReturn("0");
        when(server.getCertificate()).thenReturn(certificate);
        when(server.clientLogin(anyString())).thenReturn(true);
        MWClientInfo user = mock(MWClientInfo.class);
        when(server.getUser(anyString())).thenReturn(user);
        BotHostManager hosts = mock(BotHostManager.class);
        BotPlayerManager bots = mock(BotPlayerManager.class);
        when(bots.getHosts()).thenReturn(hosts);
        doReturn(bots).when(campaign.main()).getBotPlayerManager();
        doNothing().when(campaign.main()).doLoginPlayer(anyString());
        SPlayer hanse = campaign.mockPlayer("Hanse", mock(SHouse.class));
        doAnswer(call -> when(hanse.getPassword()).thenReturn(call.getArgument(0))).when(hanse).setPassword(any());
        MWPasswd.writeRecord("Hanse", IAuthenticator.REGISTERED, "secret");
        communicator = new ServerWrapper(server);
    }

    @AfterEach
    void stopServer() throws IOException {
        communicator._serverSocket.close();
        campaign.close();
    }

    @Test
    void playerSignsOnWithThePassword() throws IOException {
        MWChatClient client = connect();

        client.incomingMessage("/signon\tHanse\tsecret\t4\tblue");

        assertSame(client, communicator.getClient("HANSE"));
        assertEquals(IAuthenticator.REGISTERED, client.getAccessLevel());
        verify(client._connectionHandler).queueMessage("/ack_signon\tHanse");
        verify(server).clientLogin("Hanse");
        verify(campaign.main()).doLoginPlayer("Hanse");
    }

    @Test
    void strangerIsAGuest() throws IOException {
        MWChatClient client = connect();

        client.incomingMessage("/signon\tMelissa\tnothing\t4\tblue");

        assertEquals(IAuthenticator.GUEST, client.getAccessLevel());
        assertTrue(campaign.messages().getLast().contains("not password protected"));
    }

    private interface SignOns {
        void run() throws IOException;
    }

    /** Names the administrator of the server creation wizard while the action runs. */
    private void withAdministrator(FirstAdministrator administrator, SignOns action) throws IOException {
        try (MockedStatic<FirstAdministrator> first = mockStatic(FirstAdministrator.class)) {
            first.when(() -> FirstAdministrator.read(any())).thenReturn(administrator);
            action.run();
        }
    }

    @Test
    void administratorOfTheWizardNeedsTheChosenPassword() throws IOException {
        withAdministrator(FirstAdministrator.create("Melissa", "secret"), () -> {
            MWChatClient stranger = signOn("melissa", "guess");
            assertTrue(stranger.getAccessLevel() < IAuthenticator.REGISTERED);
            assertFalse(communicator.userExists("Melissa"));
            assertEquals(IAuthenticator.GUEST, signOn("Katrina", "x1").getAccessLevel());

            assertEquals(IAuthenticator.ADMIN, signOn("Melissa", "secret").getAccessLevel());
        });
    }

    @Test
    void administratorIsEnrolledAtTheFirstSignOn() throws IOException {
        try (MockedConstruction<EnrollCommand> enrollments = mockConstruction(EnrollCommand.class,
              (command, context) -> doAnswer(call -> campaign.mockPlayer("Melissa", mock(SHouse.class)))
                                          .when(command).process(any(), eq("Melissa")))) {
            withAdministrator(FirstAdministrator.create("Melissa", "secret"), () -> {
                signOn("Katrina", "x1");
                assertTrue(enrollments.constructed().isEmpty(), "Other players decide themselves");
                signOn("Melissa", "secret");
            });
            assertEquals(1, enrollments.constructed().size());
        }
        verify(campaign.main(), never()).doLoginPlayer("Melissa");
    }

    @Test
    void administratorWithAnAccountIsRegistered() throws IOException {
        SPlayer melissa = campaign.mockPlayer("Melissa", mock(SHouse.class));
        doNothing().when(campaign.main()).forceSavePlayer(melissa);
        withAdministrator(FirstAdministrator.create("Melissa", "secret"), () -> signOn("Melissa", "secret"));

        verify(melissa).setPassword(argThat(account -> account.access == IAuthenticator.ADMIN));
        verify(campaign.main()).forceSavePlayer(melissa);
    }

    @Test
    void someNamesAreRefused() throws IOException {
        for (String name : new String[] { "Server", "moderator", "[Dedicated]", "X", "a#b", "<a|b>" }) {
            MWChatClient client = connect();
            client.incomingMessage("/signon\t" + name + "\tnothing\t4\tblue");
            assertEquals(IAuthenticator.NONE, client.getAccessLevel(), name);
            assertFalse(communicator.userExists(name), name);
        }
        verify(server, never()).clientLogin(anyString());
    }

    @Test
    void nobodySignsOnAsABot() throws IOException {
        signOn("[Bot] Davion", "nothing");

        assertFalse(communicator.userExists("[Bot] Davion"));
        verify(server, never()).clientLogin("[Bot] Davion");
    }

    @Test
    void wrongPasswordOpensNothing() throws IOException {
        MWChatClient client = connect();

        client.incomingMessage("/signon\tHanse\twrong\t4\tblue");

        assertFalse(communicator.userExists("Hanse"));
        assertTrue(client.getAccessLevel() < IAuthenticator.REGISTERED);
        assertNotEquals("Hanse", client.getUserId());
        verify(server, never()).clientLogin("Hanse");
        verify(campaign.main(), never()).doLoginPlayer("Hanse");
    }

    @Test
    void passwordIsNotCheckedAfterTooManyWrongOnes() throws IOException {
        for (int i = 0; i < 5; i++) {
            signOn("Hanse", "wrong");
        }

        MWChatClient client = signOn("Hanse", "secret");

        assertFalse(communicator.userExists("Hanse"));
        assertNotEquals("Hanse", client.getUserId());
        assertTrue(campaign.messages().getLast().contains("Too many wrong passwords"));
        // guests have no password that somebody could guess
        assertEquals(IAuthenticator.GUEST, signOn("Melissa", "x1").getAccessLevel());
    }

    @Test
    void newConnectionReplacesTheOldOneOfARegisteredPlayer() throws IOException {
        MWChatClient first = signOn("Hanse", "secret");
        MWChatClient second = signOn("Hanse", "secret");

        assertSame(second, communicator.getClient("Hanse"));
        verify(first._connectionHandler).shutdown(false);
        verify(second._connectionHandler, never()).shutdown(false);
    }

    @Test
    void nameOfAGuestInUseIsRefused() throws IOException {
        MWChatClient first = signOn("Melissa", "x1");
        signOn("Melissa", "x2");

        assertSame(first, communicator.getClient("Melissa"));
    }

    @Test
    void messagesReachTheServerAfterSignOnOnly() throws IOException {
        connect().incomingMessage("/comm\t" + CConnector.encode("CH|hello"));
        verify(server, never()).clientRecieve(anyString(), any());

        signOn("Hanse", "secret").incomingMessage("/comm\t" + CConnector.encode("CH|hello"));
        verify(server).clientRecieve("CH|hello", "Hanse");
    }

    @Test
    void messagesAreSentToOneOrAll() throws IOException {
        MWChatClient hanse = signOn("Hanse", "secret");
        MWChatClient melissa = signOn("Melissa", "x1");

        communicator.sendServerMessage("one", "hanse");
        communicator.sendServerMessage("nobody", "Theodore");
        communicator.broadcastComm("all");

        verify(hanse._connectionHandler).queueMessage("/comm\t" + CConnector.encode("one"));
        verify(melissa._connectionHandler, never()).queueMessage("/comm\t" + CConnector.encode("one"));
        verify(hanse._connectionHandler).queueMessage("/comm\t" + CConnector.encode("all"));
        verify(melissa._connectionHandler).queueMessage("/comm\t" + CConnector.encode("all"));
    }

    @Test
    void onlyModeratorsRemovePlayers() throws IOException {
        MWChatClient hanse = signOn("Hanse", "secret");
        MWChatClient melissa = signOn("Melissa", "x1");

        communicator.kill("Hanse", melissa, "Bye");
        assertTrue(communicator.userExists("Hanse"));

        melissa.setAccessLevel(IAuthenticator.MODERATOR);
        communicator.kill("Hanse", melissa, "Bye");
        assertFalse(communicator.userExists("Hanse"));
        verify(hanse._connectionHandler).queuePriorityMessage(contains("Bye"));
        verify(server).clientLogout("Hanse");
    }

    @Test
    void unknownCommandIsAnswered() throws IOException {
        MWChatClient client = connect();

        client.incomingMessage("/dance");

        verify(client._connectionHandler).queueMessage(contains("didnotrecognize"));
    }

    // The next tests show errors in the program. They expect the right behavior and are to be enabled with the fix.

    @Test
    void failedSignOnDoesNotLogOutThePlayer() throws IOException {
        signOn("Hanse", "secret");
        MWChatClient stranger = signOn("Hanse", "wrong");

        stranger.socketClosed();

        assertTrue(communicator.userExists("Hanse"));
        verify(server, never()).clientLogout("Hanse");
    }

    @Test
    void oldConnectionDoesNotLogOutTheNewOne() throws IOException {
        MWChatClient first = signOn("Hanse", "secret");
        MWChatClient second = signOn("Hanse", "secret");
        verify(server).clientLogout("Hanse");

        first.socketClosed();

        assertSame(second, communicator.getClient("Hanse"));
        verify(server).clientLogout("Hanse");
    }

    @Test
    void closedConnectionLogsThePlayerOut() throws IOException {
        signOn("Hanse", "secret").socketClosed();

        assertFalse(communicator.userExists("Hanse"));
        verify(server).clientLogout("Hanse");
    }

    @Test
    void reconnectWaitsForLogoutToFinish() throws Exception {
        MWChatClient first = signOn("Hanse", "secret");
        MWChatClient second = connect();
        CountDownLatch logoutStarted = new CountDownLatch(1);
        CountDownLatch finishLogout = new CountDownLatch(1);
        CountDownLatch reconnectStarted = new CountDownLatch(1);
        doAnswer(call -> {
            logoutStarted.countDown();
            assertTrue(finishLogout.await(5, TimeUnit.SECONDS));
            return null;
        }).when(server).clientLogout("Hanse");

        ExecutorService executor = Executors.newFixedThreadPool(3);
        try {
            Future<?> logout = executor.submit(first::socketClosed);
            assertTrue(logoutStarted.await(5, TimeUnit.SECONDS));
            assertNull(executor.submit(() -> communicator.getClient("Hanse")).get(5, TimeUnit.SECONDS));
            Future<?> reconnect = executor.submit(() -> {
                reconnectStarted.countDown();
                second.incomingMessage("/signon\tHanse\tsecret\t4\tblue");
            });
            assertTrue(reconnectStarted.await(5, TimeUnit.SECONDS));
            assertThrows(TimeoutException.class, () -> reconnect.get(250, TimeUnit.MILLISECONDS));
            finishLogout.countDown();
            logout.get(5, TimeUnit.SECONDS);
            reconnect.get(5, TimeUnit.SECONDS);
            assertSame(second, communicator.getClient("Hanse"));
        } finally {
            finishLogout.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void replacingAConnectionDoesNotBlockClientLookupsDuringLogout() throws Exception {
        signOn("Hanse", "secret");
        MWChatClient second = connect();
        CountDownLatch logoutStarted = new CountDownLatch(1);
        CountDownLatch finishLogout = new CountDownLatch(1);
        doAnswer(call -> {
            logoutStarted.countDown();
            assertTrue(finishLogout.await(5, TimeUnit.SECONDS));
            return null;
        }).when(server).clientLogout("Hanse");

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> reconnect = executor.submit(() -> second.incomingMessage("/signon\tHanse\tsecret\t4\tblue"));
            assertTrue(logoutStarted.await(5, TimeUnit.SECONDS));
            assertNull(executor.submit(() -> communicator.getClient("Hanse")).get(5, TimeUnit.SECONDS));
            finishLogout.countDown();
            reconnect.get(5, TimeUnit.SECONDS);
            assertSame(second, communicator.getClient("Hanse"));
        } finally {
            finishLogout.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void timeoutSweepDoesNotBlockClientLookupsDuringLogout() throws Exception {
        MWChatClient client = signOn("Hanse", "secret");
        client._connectionHandler._lastReceived = 0;
        CountDownLatch logoutStarted = new CountDownLatch(1);
        CountDownLatch finishLogout = new CountDownLatch(1);
        doAnswer(call -> {
            logoutStarted.countDown();
            assertTrue(finishLogout.await(5, TimeUnit.SECONDS));
            return null;
        }).when(server).clientLogout("Hanse");

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> sweep = executor.submit(communicator::checkForPongs);
            assertTrue(logoutStarted.await(5, TimeUnit.SECONDS));
            assertNull(executor.submit(() -> communicator.getClient("Hanse")).get(5, TimeUnit.SECONDS));
            finishLogout.countDown();
            sweep.get(5, TimeUnit.SECONDS);
        } finally {
            finishLogout.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void logoutWaitsForLoginToFinish() throws Exception {
        MWChatClient client = connect();
        CountDownLatch loginStarted = new CountDownLatch(1);
        CountDownLatch finishLogin = new CountDownLatch(1);
        CountDownLatch logoutStarted = new CountDownLatch(1);
        when(server.clientLogin("Hanse")).thenAnswer(call -> {
            loginStarted.countDown();
            assertTrue(finishLogin.await(5, TimeUnit.SECONDS));
            return true;
        });

        ExecutorService executor = Executors.newFixedThreadPool(3);
        try {
            Future<?> login = executor.submit(() -> client.incomingMessage("/signon\tHanse\tsecret\t4\tblue"));
            assertTrue(loginStarted.await(5, TimeUnit.SECONDS));
            assertSame(client, executor.submit(() -> communicator.getClient("Hanse")).get(5, TimeUnit.SECONDS));
            Future<?> logout = executor.submit(() -> {
                logoutStarted.countDown();
                client.socketClosed();
            });
            assertTrue(logoutStarted.await(5, TimeUnit.SECONDS));
            assertThrows(TimeoutException.class, () -> logout.get(250, TimeUnit.MILLISECONDS));
            finishLogin.countDown();
            login.get(5, TimeUnit.SECONDS);
            logout.get(5, TimeUnit.SECONDS);
            verify(server).clientLogout("Hanse");
        } finally {
            finishLogin.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void removedConnectionSendsNoMoreCommands() throws IOException {
        MWChatClient first = signOn("Hanse", "secret");
        signOn("Hanse", "secret");

        first.incomingMessage("/comm\t" + CConnector.encode("/c scrap#5"));

        verify(server, never()).clientRecieve(anyString(), any());
    }

    @Test
    void wrongPasswordLeadsToAGuestName() throws IOException {
        MWChatClient client = signOn("Hanse", "wrong");

        assertSame(client, communicator.getClient("Nobody (1)"));
        verify(client._connectionHandler).queueMessage(startsWith("/ack_signon\tNobody"));
    }

    @Test
    void incompleteSignOnIsAnswered() throws IOException {
        MWChatClient client = connect();

        for (String line : List.of("/signon", "/signon\tHanse", "/signon\tHanse\tsecret")) {
            assertDoesNotThrow(() -> client.incomingMessage(line));
        }

        verify(client._connectionHandler, times(3)).queueMessage(contains("not complete"));
        assertNull(client.getUserId());
    }

    @Test
    void wrongPasswordGivesNoAccessToThePlayer() throws IOException {
        signOn("Hanse", "secret");
        MWChatClient stranger = signOn("Hanse", "wrong");

        stranger.incomingMessage("/comm\t" + CConnector.encode("/c scrap#5"));

        verify(server, never()).clientRecieve(anyString(), eq("Hanse"));
    }

    private MWChatClient signOn(String name, String password) throws IOException {
        MWChatClient client = connect();
        client.incomingMessage("/signon\t" + name + "\t" + password + "\t4\tblue");
        return client;
    }

    private MWChatClient connect() throws IOException {
        Socket socket = mock(Socket.class);
        when(socket.getInetAddress()).thenReturn(InetAddress.getLoopbackAddress());
        return new MWChatClient(communicator, socket) {
            @Override
            public AbstractConnectionHandler createConnectionHandler(Socket connection) {
                return mock(ConnectionHandler.class);
            }
        };
    }
}
