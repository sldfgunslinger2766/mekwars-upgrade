/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.server.campaign.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;

import mekwars.common.SubFaction;
import mekwars.server.MWChatServer.MWChatClient;
import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.commands.leader.DemotePlayerCommand;
import mekwars.server.campaign.commands.leader.PromotePlayerCommand;
import mekwars.server.campaign.months.PlayerMonth;
import mekwars.server.campaign.votes.Vote;
import mekwars.server.campaign.votes.VoteManager;
import mekwars.server.util.FirstAdministrator;
import mekwars.server.util.MWPasswd;
import mekwars.server.util.MWPasswdRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

/** Tests the commands for the registration, the rank and the votes of players. */
class AccountCommandsTest extends CommandTestBase {
    private final VoteManager votes = mock(VoteManager.class);

    @BeforeEach
    void createGuard() {
        doReturn(votes).when(campaign.main()).getVoteManager();
        when(votes.getAllVotesBy(any())).thenReturn(new Vector<>());
        when(votes.addVote(any())).thenReturn(true);
        doReturn("").when(campaign.main()).getPlayerUpdateString(any());
        SubFaction guard = mock(SubFaction.class);
        when(guard.getConfig("MinELO")).thenReturn("1600");
        when(guard.getConfig("MinExp")).thenReturn("50");
        when(guard.getConfig("AccessLevel")).thenReturn("3");
        ConcurrentHashMap<String, SubFaction> ranks = new ConcurrentHashMap<>();
        ranks.put("Guard", guard);
        when(davion.getSubFactionList()).thenReturn(ranks);
        when(davion.getCompleteStatus()).thenReturn("");
        when(melissa.canBePromoted()).thenReturn(true);
        when(melissa.getExperience()).thenReturn(50);
        when(melissa.getRating()).thenReturn(1600.0);
        campaign.set("Self_Promote_Subfaction", true).set("VotingEnabled", true);
    }

    @Test
    void leaderPromotesOwnPlayers() {
        send(new PromotePlayerCommand(), "Melissa#Guard", theodore);
        send(new PromotePlayerCommand(), "Melissa#Unknown", hanse);
        when(melissa.getExperience()).thenReturn(49);
        send(new PromotePlayerCommand(), "Melissa#Guard", hanse);
        verify(melissa, never()).setSubFaction(anyString());

        when(melissa.getExperience()).thenReturn(50);
        send(new PromotePlayerCommand(), "Melissa#Guard", hanse);
        verify(melissa).setSubFaction("Guard");
    }

    @Test
    void leaderDemotesOwnPlayers() {
        send(new DemotePlayerCommand(), "Melissa#Guard", hanse);
        when(melissa.getSubFactionAccess()).thenReturn(4);
        send(new DemotePlayerCommand(), "Melissa#Guard", theodore);
        verify(melissa, never()).setSubFaction(anyString());

        send(new DemotePlayerCommand(), "Melissa#Guard", hanse);
        verify(melissa).setSubFaction("Guard");
    }

    @Test
    void playerChoosesASubfactionOnce() {
        send(new SelfPromoteCommand(), "Guard", melissa);
        verify(melissa).setSubFaction("Guard");

        when(melissa.getSubFactionAccess()).thenReturn(3);
        send(new SelfPromoteCommand(), "Guard", melissa);
        assertMessage("already chosen");
    }

    @Test
    void votesStayInTheFaction() {
        when(hanse.getNumberOfVotesAllowed()).thenReturn(1);
        send(new VoteCommand(), "Theodore#1", hanse);
        send(new VoteCommand(), "Hanse#1", hanse);
        send(new VoteCommand(), "Melissa#9", hanse);
        verify(votes, never()).addVote(any());

        send(new VoteCommand(), "Melissa#1", hanse);
        verify(votes).addVote(any());
    }

    @Test
    void playerRegistersTheOwnName() {
        prepareRegistration("melissa");
        try (MockedStatic<MWPasswd> passwords = mockStatic(MWPasswd.class)) {
            send(new RegisterCommand(), "Melissa,secret", melissa);
            passwords.verify(() -> MWPasswd.writeRecord("melissa", 2, "secret"));
        }
        assertMessage("successfully registered");
    }

    @Test
    void theAdministratorOfTheWizardNeedsTheChosenPassword() {
        prepareRegistration("melissa");
        FirstAdministrator administrator = mock(FirstAdministrator.class);
        when(administrator.hasName("melissa")).thenReturn(true);
        when(administrator.hasPassword("secret")).thenReturn(true);
        try (MockedStatic<MWPasswd> passwords = mockStatic(MWPasswd.class);
              MockedStatic<FirstAdministrator> first = mockStatic(FirstAdministrator.class)) {
            first.when(() -> FirstAdministrator.read(any())).thenReturn(administrator);

            send(new RegisterCommand(), "Melissa,guess", melissa);
            assertMessage("belongs to the administrator");
            passwords.verify(() -> MWPasswd.writeRecord(anyString(), anyInt(), anyString()), never());
            first.verify(() -> FirstAdministrator.delete(any()), never());

            send(new RegisterCommand(), "Melissa,secret", melissa);
            passwords.verify(() -> MWPasswd.writeRecord("melissa", IAuthenticator.ADMIN, "secret"));
            first.verify(() -> FirstAdministrator.delete(any()));
        }
        assertMessage("You are the administrator");
    }

    @Test
    void otherPlayersRegisterAsUsualBeforeTheAdministrator() {
        prepareRegistration("melissa");
        FirstAdministrator administrator = mock(FirstAdministrator.class);
        try (MockedStatic<MWPasswd> passwords = mockStatic(MWPasswd.class);
              MockedStatic<FirstAdministrator> first = mockStatic(FirstAdministrator.class)) {
            first.when(() -> FirstAdministrator.read(any())).thenReturn(administrator);

            send(new RegisterCommand(), "Melissa,secret", melissa);

            passwords.verify(() -> MWPasswd.writeRecord("melissa", IAuthenticator.REGISTERED, "secret"));
            first.verify(() -> FirstAdministrator.delete(any()), never());
        }
    }

    @Test
    void nobodyRegistersTheNameOfAnotherPlayer() {
        prepareRegistration("melissa");
        try (MockedStatic<MWPasswd> passwords = mockStatic(MWPasswd.class)) {
            send(new RegisterCommand(), "Melissa,secret", theodore);
            passwords.verify(() -> MWPasswd.writeRecord(anyString(), anyInt(), anyString()), never());
        }
    }

    @Test
    void passwordHasALength() {
        prepareRegistration("melissa");
        try (MockedStatic<MWPasswd> passwords = mockStatic(MWPasswd.class)) {
            for (String password : List.of("x", "abc", "12345678901")) {
                send(new RegisterCommand(), "Melissa," + password, melissa);
                assertMessage("between 4 and 10 characters");
            }
            passwords.verify(() -> MWPasswd.writeRecord(anyString(), anyInt(), anyString()), never());

            send(new RegisterCommand(), "Melissa,abcd", melissa);
            send(new RegisterCommand(), "Melissa,1234567890", melissa);
            passwords.verify(() -> MWPasswd.writeRecord(eq("melissa"), anyInt(), anyString()), times(2));
        }
    }

    @Test
    void onlyAccountCommandsWorkBeforeTheLogin() {
        when(campaign.server().getClient("Melissa")).thenReturn(mock(MWChatClient.class));
        doReturn(false).when(campaign.main()).isLoggedIn("Melissa");

        for (String text : List.of("c mail#Hanse,please login", "c scrap#5#enroll", "c loginx", "c ")) {
            campaign.messages().clear();
            campaign.main().fromUser(text, "Melissa");
            assertMessage("not logged in");
        }
    }

    @Test
    void playersLogInBeforeOtherCommands() throws Exception {
        when(campaign.server().getClient("Melissa")).thenReturn(mock(MWChatClient.class));
        doReturn(false).when(campaign.main()).isLoggedIn("Melissa");
        Command login = mock(Command.class);
        Field commands = CampaignMain.class.getDeclaredField("commands");
        commands.setAccessible(true);
        commands.set(campaign.main(), new Hashtable<>(Map.of("LOGIN", login, "ENROLL", login, "REGISTER", login)));

        for (String text : List.of("c login", "c Enroll", "c register#Melissa,secret")) {
            campaign.main().fromUser(text, "Melissa");
        }

        verify(login, times(3)).process(any(), eq("Melissa"));
    }

    @Test
    void campaignMonthDecidesWhichCommandsAreCarriedOut() throws Exception {
        campaign.set("UseCampaignMonths", true);
        when(campaign.server().getClient("Melissa")).thenReturn(mock(MWChatClient.class));
        doReturn(true).when(campaign.main()).isLoggedIn("Melissa");
        when(melissa.getPlayerMonth()).thenReturn(new PlayerMonth());
        Command activate = mock(Command.class);
        Command sell = mock(Command.class);
        Field commands = CampaignMain.class.getDeclaredField("commands");
        commands.setAccessible(true);
        commands.set(campaign.main(), new Hashtable<>(Map.of("ACTIVATE", activate, "SELL", sell,
              "ADVANCEMONTH", new AdvanceMonthCommand())));

        campaign.main().fromUser("c activate", "Melissa");
        campaign.main().fromUser("c sell#5", "Melissa");
        verify(activate, never()).process(any(), anyString());
        verify(sell).process(any(), eq("Melissa"));
        assertMessage("You cannot fight during your downtime");

        campaign.main().fromUser("c advancemonth", "Melissa");
        campaign.main().fromUser("c activate", "Melissa");
        campaign.main().fromUser("c Sell#5", "Melissa");
        verify(activate).process(any(), eq("Melissa"));
        verify(sell, times(1)).process(any(), eq("Melissa"));

        // between two battles the arguments decide
        melissa.getPlayerMonth().load("cm:2:false:false:0:1:0:1:1");
        when(melissa.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        Command repair = mock(Command.class);
        campaign.main().getServerCommands().put("REPAIRUNIT", repair);
        campaign.main().fromUser("c repairunit#5#1#15#true#0", "Melissa");
        verify(repair, never()).process(any(), anyString());
        campaign.main().fromUser("c repairunit#5#1#13#true#0", "Melissa");
        verify(repair).process(any(), eq("Melissa"));
    }

    @Test
    void votesAreLimited() {
        when(hanse.getNumberOfVotesAllowed()).thenReturn(0);

        send(new VoteCommand(), "Melissa#1", hanse);

        verify(votes, never()).addVote(any());
    }

    @Test
    void clientLearnsTheNewRank() {
        send(new PromotePlayerCommand(), "Melissa#Guard", hanse);

        assertMessage("Melissa: PL|SSN|Guard");
    }

    @Test
    void clientLearnsTheRankThatThePlayerHasChosen() {
        send(new SelfPromoteCommand(), "Guard", melissa);

        assertMessage("Melissa: PL|SSN|Guard");
    }

    @Test
    void votesUseTheNameOfThePlayer() {
        when(hanse.getNumberOfVotesAllowed()).thenReturn(2);

        send(new VoteCommand(), "hanse#1", hanse);
        verify(votes, never()).addVote(any());

        send(new VoteCommand(), "melissa#1", hanse);
        verify(votes).addVote(argThat(vote -> vote.getRecipient().equals("Melissa")));
    }

    @Test
    void votesAreRemovedByAnySpellingOfTheName() {
        Vote vote = new Vote(Vote.POSITIVE_VOTE, "Hanse", "Melissa");
        when(votes.getAllVotesBy(hanse)).thenReturn(new Vector<>(List.of(vote)));

        send(new RemoveVoteCommand(), "melissa", hanse);

        verify(votes).removeVote(vote);
    }

    /** The login reads the player from their file, so the server saves another object than the one that enrolled. */
    @Test
    void theAdministratorIsRegisteredInThePlayerThatTheServerSaves(@TempDir Path data) throws IOException {
        FirstAdministrator.create("Melissa", "secret").write(data);
        when(campaign.server().isAdmin("Melissa")).thenReturn(true);
        doNothing().when(campaign.main()).forceSavePlayer(any());

        EnrollCommand.registerAdministrator("Melissa", data);

        ArgumentCaptor<MWPasswdRecord> password = ArgumentCaptor.forClass(MWPasswdRecord.class);
        verify(melissa).setPassword(password.capture());
        assertEquals(IAuthenticator.ADMIN, password.getValue().getAccess());
        verify(campaign.main()).forceSavePlayer(melissa);
        assertNull(FirstAdministrator.read(data));
    }

    @Test
    void nobodyElseBecomesTheAdministrator(@TempDir Path data) throws IOException {
        FirstAdministrator.create("Hanse", "secret").write(data);
        when(campaign.server().isAdmin(anyString())).thenReturn(true);

        EnrollCommand.registerAdministrator("Melissa", data);

        verify(melissa, never()).setPassword(any());
        assertNotNull(FirstAdministrator.read(data));
    }

    private void prepareRegistration(String name) {
        when(campaign.server().isAdmin(anyString())).thenReturn(false);
        when(campaign.server().getClient(name)).thenReturn(mock());
        when(campaign.server().getUser(name)).thenReturn(mock());
    }
}
