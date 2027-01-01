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

package mekwars.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import megamek.common.enums.GamePhase;
import megamek.common.event.GamePhaseChangeEvent;
import megamek.common.event.GameVictoryEvent;
import megamek.common.game.Game;
import megamek.server.Server;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/** Tests that a host reports the result of a battle once, also if it closes before the players have left the result. */
class BattleReportTest {
    private final MWClient client = ClientFixture.client();
    private final Server server = mock(Server.class);
    private final Game game = new Game();
    private final List<String> sent = new ArrayList<>();

    @BeforeEach
    void openBattle() {
        when(server.getGame()).thenReturn(game);
        ClientFixture.set(client, "myServer", server);
        ClientFixture.set(client, "myUsername", "Hanse");
        Mockito.doAnswer(call -> sent.add(call.getArgument(0))).when(client).serverSend(anyString());
        Mockito.doReturn(false).when(client).isUsingAdvanceRepairs();
        Mockito.doReturn(false).when(client).isDedicated();
        decide();
    }

    private void decide() {
        game.setPhase(GamePhase.VICTORY);
        client.gamePhaseChange(new GamePhaseChangeEvent(this, GamePhase.END_REPORT, GamePhase.VICTORY));
    }

    private long countReports() {
        return sent.stream().filter(message -> message.startsWith("CR|")).count();
    }

    @Test
    void theResultIsSentBeforeTheHostCloses() {
        client.stopHost();

        assertEquals(List.of("CR|DRAW#", "SHS|Hanse|Open", "CG"), sent);
        verify(server).die();
    }

    @Test
    void theResultIsSentOnlyOnce() {
        client.gameVictory(new GameVictoryEvent(this, game));
        client.stopHost();
        assertEquals(1, countReports());

        ClientFixture.set(client, "myServer", server);
        decide();
        client.gameVictory(new GameVictoryEvent(this, game));
        assertEquals(2, countReports(), "the next battle has its own result");
    }

    @Test
    void aFailedReportIsTriedAgain() {
        doThrow(new IllegalStateException("test")).when(client).sendGameReport();
        assertThrows(IllegalStateException.class, () -> client.gameVictory(new GameVictoryEvent(this, game)));
        doNothing().when(client).sendGameReport();

        client.stopHost();

        verify(client, Mockito.times(2)).sendGameReport();
    }

    @Test
    void anUndecidedBattleHasNoResult() {
        game.setPhase(GamePhase.MOVEMENT);

        client.stopHost();

        assertEquals(List.of("CG"), sent);
    }
}
