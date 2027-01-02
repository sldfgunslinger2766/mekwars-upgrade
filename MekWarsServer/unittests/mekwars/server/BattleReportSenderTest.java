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

package mekwars.server;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Field;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import mekwars.common.MMGame;
import mekwars.common.campaign.battle.BattleFacts;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.bot.BotPlayerManager;
import mekwars.server.campaign.operations.ShortOperation;
import mekwars.server.util.HomeNetwork;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests from whom the server accepts the result of a battle. */
class BattleReportSenderTest {
    private static final String HOST = "[Dedicated] Galax";
    private static final String OTHER_HOST = "[Dedicated] Solaris";
    private static final BattleFacts FACTS = new BattleFacts(true, 1, false, false, List.of());
    private static final String REPORT = "Hanse#GY*Hanse#AL*Katrina";

    private final TestCampaign campaign = new TestCampaign();
    private final MWServ server = mock(MWServ.class, CALLS_REAL_METHODS);
    private final ServerWrapper connections = mock(ServerWrapper.class);
    private final ShortOperation operation = mock(ShortOperation.class);

    @BeforeEach
    void createBattle() throws ReflectiveOperationException {
        // the constructor would start a real server
        setField(MWServ.class, server, "games", new Hashtable<String, MMGame>());
        setField(MWServ.class, server, "homeNetwork", new HomeNetwork());
        setField(MWServ.class, server, "joinedHosts", new ConcurrentHashMap<>());
        setField(MWServ.class, server, "announcedHosts", new ConcurrentHashMap<>());
        setField(MWServ.class, server, "myCommunicator", connections);
        setField(MWServ.class, server, "campaign", campaign.main());
        doReturn(server).when(campaign.main()).getServer();
        doReturn(2).when(server).getUserLevel(anyString());

        BotPlayerManager bots = mock(BotPlayerManager.class);
        doReturn(true).when(bots).isReportAccepted(any(), anyString());
        setField(CampaignMain.class, campaign.main(), "botPlayerManager", bots);

        setField(ShortOperation.class, operation, "battleHosts", new ConcurrentHashMap<>());
        doCallRealMethod().when(operation).addBattleHost(anyString(), any());
        doCallRealMethod().when(operation).isBattleHost(anyString(), any());
        doReturn(List.of("hanse", "katrina")).when(operation).getAllPlayerNames();
        doReturn(true).when(operation).validatePlayers(any());
        addPlayer("Hanse", true);
        addPlayer("Katrina", true);
        addPlayer("Romano", false);
        setAddress(HOST, 1);
        setAddress(OTHER_HOST, 2);
        openHost(HOST);
        openHost(OTHER_HOST);
    }

    private void setAddress(String host, int number) {
        try {
            doReturn(InetAddress.getByAddress(new byte[] { (byte) 192, 0, 2, (byte) number })).when(connections)
                  .getIP(host);
        } catch (UnknownHostException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @AfterEach
    void closeCampaign() {
        campaign.close();
    }

    private static void setField(Class<?> type, Object target, String name, Object value)
          throws ReflectiveOperationException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private void addPlayer(String name, boolean isFighter) {
        SPlayer player = mock(SPlayer.class);
        doReturn(name).when(player).getName();
        campaign.addPlayer(name, player);
        if (isFighter) {
            doReturn(true).when(operation).hasPlayer(player);
            doReturn(operation).when(campaign.operations()).getShortOpForPlayer(player);
        }
    }

    private void openHost(String name) {
        server.clientRecieve("NG|" + new MMGame(name, "192.0.2.1", 2346, 12, "0", ""), name);
    }

    private void assertAccepted(String sender) {
        server.clientRecieve("CR|" + REPORT, sender);
        verify(campaign.operations()).resolveShortAttack(any(), any(), anyString());
    }

    private void assertIgnored(String sender) {
        server.clientRecieve("CR|" + REPORT, sender);
        verify(campaign.operations(), never()).resolveShortAttack(any(), any(), anyString());
    }

    @Test
    void hostThatAFighterHasJoinedCanReport() {
        server.clientRecieve("JG|" + HOST, "Hanse");
        assertAccepted(HOST);
    }

    private void sendFacts(String sender) {
        doReturn(new TreeMap<>(Map.of(1, operation))).when(campaign.operations()).getRunningOps();
        server.clientRecieve(FACTS.toMessage(), sender);
    }

    @Test
    void factsOfTheHostAreKept() {
        server.clientRecieve("JG|" + HOST, "Hanse");
        sendFacts(HOST);
        verify(operation).addBattleFacts(FACTS);
    }

    @Test
    void factsOfOthersAreIgnored() {
        server.clientRecieve("JG|" + HOST, "Hanse");
        sendFacts(OTHER_HOST);
        sendFacts("Katrina");
        verify(operation, never()).addBattleFacts(any());
    }

    @Test
    void damagedFactsAreIgnored() {
        server.clientRecieve("JG|" + HOST, "Hanse");
        doReturn(new TreeMap<>(Map.of(1, operation))).when(campaign.operations()).getRunningOps();
        server.clientRecieve("BFR|nonsense", HOST);
        verify(operation, never()).addBattleFacts(any());
    }

    @Test
    void hostCanReportAfterTheFightersHaveLeft() {
        server.clientRecieve("JG|" + HOST, "Hanse");
        server.clientRecieve("LG|" + HOST, "Hanse");
        assertAccepted(HOST);
    }

    @Test
    void hostCanReportIfTheOperationBeganAfterThePlayerJoined() {
        SPlayer hanse = campaign.main().getPlayer("Hanse");
        doReturn(null).when(campaign.operations()).getShortOpForPlayer(hanse);
        server.clientRecieve("JG|" + HOST, "Hanse");
        doReturn(operation).when(campaign.operations()).getShortOpForPlayer(hanse);
        server.sendBattleRole("Hanse");
        assertAccepted(HOST);
    }

    @Test
    void otherHostCannotReport() {
        server.clientRecieve("JG|" + HOST, "Hanse");
        assertIgnored(OTHER_HOST);
    }

    @Test
    void hostWithOnlyAnObserverCannotReport() {
        server.clientRecieve("JG|" + OTHER_HOST, "Romano");
        assertIgnored(OTHER_HOST);
    }

    @Test
    void hostCannotClaimThatAFighterIsThere() {
        for (String announced : List.of(OTHER_HOST, HOST)) {
            server.clientRecieve("NG|" + announced + "~192.0.2.2~2346~12~0~ ~Hanse~Katrina~", OTHER_HOST);
            server.sendBattleRole("Hanse");
            server.sendBattleRole("Katrina");
            assertIgnored(OTHER_HOST);
        }
    }

    @Test
    void otherProgramWithTheNameOfTheHostCannotReport() {
        server.clientRecieve("JG|" + HOST, "Hanse");
        setAddress(HOST, 3);
        openHost(HOST);
        server.sendBattleRole("Hanse");
        assertIgnored(HOST);
    }

    @Test
    void hostThatSignsOnAgainCanReport() {
        server.clientRecieve("JG|" + HOST, "Hanse");
        openHost(HOST);
        assertAccepted(HOST);
    }

    @Test
    void hostCanReportIfAFighterJoinedWhileItsConnectionWasLost() {
        // the server then only knows an address of its own
        setAddress(HOST, 99);
        server.clientRecieve("JG|" + HOST, "Hanse");
        setAddress(HOST, 1);
        openHost(HOST);
        assertAccepted(HOST);
    }

    @Test
    void hostCannotReportForAFighterWhoHasLeftTheOperation() {
        server.clientRecieve("JG|" + OTHER_HOST, "Hanse");
        doReturn(List.of("katrina")).when(operation).getAllPlayerNames();
        assertIgnored(OTHER_HOST);
    }

    @Test
    void hostCannotReportAfterTheFighterHasGoneToAnotherOne() {
        server.clientRecieve("JG|" + OTHER_HOST, "Hanse");
        server.clientRecieve("JG|" + HOST, "Hanse");
        assertIgnored(OTHER_HOST);
        assertAccepted(HOST);
    }

    @Test
    void fighterCanReport() {
        assertAccepted("Katrina");
    }

    @Test
    void otherPlayerCannotReport() {
        assertIgnored("Romano");
    }
}
