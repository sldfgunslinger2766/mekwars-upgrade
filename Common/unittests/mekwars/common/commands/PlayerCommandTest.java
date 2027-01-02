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

package mekwars.common.commands;

import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.util.UnitComponents;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the messages that change the data of the own player. */
class PlayerCommandTest {
    private final IClient client = mock(IClient.class);
    private final CPlayer player = mock(CPlayer.class);
    private final PlayerCommand command = new PlayerCommand(client);

    @BeforeEach
    void givePlayer() {
        when(client.getPlayer()).thenReturn(player);
    }

    @Test
    void valuesArePassedToThePlayer() {
        command.execute("PL|SE|120");
        command.execute("PL|SM|-5");
        command.execute("PL|SR|1500.5");
        command.execute("PL|ST|7");
        command.execute("PL|RU|33");
        command.execute("PL|LA|2");
        command.execute("PL|SAD|data");
        command.execute("PL|SCT|NONE#0#0#0#0#0#");
        command.execute("PL|SCM|14#true#false#0#false#STANDARD");

        verify(player).setExp(120);
        verify(player).setMoney(-5);
        verify(player).setRating(1500.5);
        verify(player).setTechnicians(7);
        verify(player).removeUnit(33);
        verify(player).playerLockArmy(2);
        verify(player).setArmyData("data");
        verify(player).setContract("NONE#0#0#0#0#0#");
        verify(player).setCampaignMonth("14#true#false#0#false#STANDARD");
        verify(client, atLeastOnce()).refreshGUI(IClient.REFRESH_HQ_PANEL);
    }

    @Test
    void unknownTasksChangeNothing() {
        command.execute("PL|NOSUCHTASK|1");

        verifyNoInteractions(player);
        verify(client, never()).refreshGUI(IClient.REFRESH_HQ_PANEL);
    }

    @Test
    void botSettingsGoToTheClient() {
        command.execute("PL|UB|true");
        command.execute("PL|BOST|false");

        verify(client).setUsingBots(true);
        verify(client).setBotsOnSameTeam(false);
    }

    @Test
    void theServerCanClearThePartsCache() {
        UnitComponents parts = mock(UnitComponents.class);
        when(player.getPartsCache()).thenReturn(parts);

        command.execute("PL|CPPC");

        verify(parts).clear();
    }
}
