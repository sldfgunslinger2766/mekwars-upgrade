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
import java.util.Hashtable;
import java.util.concurrent.ConcurrentHashMap;

import mekwars.common.MMGame;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.bot.BotPlayerManager;
import mekwars.server.campaign.operations.ShortOperation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests from whom the server accepts the result of a battle. */
class BattleReportSenderTest {
    private static final String HOST = "[Dedicated] Galax";
    private static final String OTHER_HOST = "[Dedicated] Solaris";
    private static final String REPORT = "Hanse#GY*Hanse#AL*Katrina";

    private final TestCampaign campaign = new TestCampaign();
    private final MWServ server = mock(MWServ.class, CALLS_REAL_METHODS);
    private final ShortOperation operation = mock(ShortOperation.class);

    @BeforeEach
    void createBattle() throws ReflectiveOperationException {
        // the constructor would start a real server
        setField(MWServ.class, server, "games", new Hashtable<String, MMGame>());
        setField(MWServ.class, server, "myCommunicator", mock(ServerWrapper.class));
        setField(MWServ.class, server, "campaign", campaign.main());
        doReturn(server).when(campaign.main()).getServer();
        doReturn(2).when(server).getUserLevel(anyString());

        BotPlayerManager bots = mock(BotPlayerManager.class);
        doReturn(true).when(bots).isReportAccepted(any(), anyString());
        setField(CampaignMain.class, campaign.main(), "botPlayerManager", bots);

        setField(ShortOperation.class, operation, "battleHosts", ConcurrentHashMap.newKeySet());
        doCallRealMethod().when(operation).addBattleHost(anyString());
        doCallRealMethod().when(operation).isBattleHost(anyString());
        doReturn(true).when(operation).validatePlayers(any());
        addPlayer("Hanse", true);
        addPlayer("Katrina", true);
        addPlayer("Romano", false);
        openHost(HOST);
        openHost(OTHER_HOST);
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
    void fighterCanReport() {
        assertAccepted("Katrina");
    }

    @Test
    void otherPlayerCannotReport() {
        assertIgnored("Romano");
    }
}
