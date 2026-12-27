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

package mekwars.server.campaign.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.TreeMap;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;

import mekwars.common.CampaignData;
import mekwars.common.House;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.ImmunityThread;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests who is told that an army is ready, or no longer ready, to fight. */
class OpponentListHelperTest {
    private TestCampaign campaign;
    private final SHouse davion = mock(SHouse.class);
    private final SHouse liao = mock(SHouse.class);
    private final ImmunityThread immunity = mock(ImmunityThread.class);
    private final Operation operation = mock(Operation.class);
    private final ConcurrentHashMap<String, SPlayer> active = new ConcurrentHashMap<>();
    private SPlayer searcher;
    private SArmy attacker;

    @BeforeEach
    void setUp() {
        campaign = new TestCampaign();
        campaign.set("MinActiveTime", 0).set("IPCheck", false);
        CampaignData data = mock(CampaignData.class);
        when(data.getAllHouses()).thenReturn(new Vector<House>(List.of(liao)));
        doReturn(data).when(campaign.main()).getData();
        doReturn(immunity).when(campaign.main()).getImmunityThread();
        when(liao.getActivePlayers()).thenReturn(active);
        when(davion.getName()).thenReturn("Davion");
        when(davion.getColoredNameAsLink()).thenReturn("Davion");
        when(campaign.operations().getOperation("Raid")).thenReturn(operation);
        attacker = army(1);
        searcher = player("Searcher", davion, attacker);
    }

    @AfterEach
    void tearDown() {
        campaign.close();
    }

    private SArmy army(int id) {
        SArmy army = mock(SArmy.class);
        when(army.getID()).thenReturn(id);
        when(army.getLegalOperations()).thenReturn(new TreeMap<>(java.util.Map.of("Raid", "Raid")));
        when(army.matches(any(), any())).thenReturn(true);
        return army;
    }

    private SPlayer player(String name, SHouse house, SArmy... armies) {
        SPlayer player = campaign.mockPlayer(name, house);
        when(player.getArmies()).thenReturn(new Vector<>(List.of(armies)));
        when(player.getExclusionList()).thenReturn(mock(ExclusionList.class));
        return player;
    }

    private SPlayer defender(String name, SArmy... armies) {
        SPlayer player = player(name, liao, armies);
        active.put(name.toLowerCase(), player);
        return player;
    }

    private void announce() {
        new OpponentListHelper(searcher, OpponentListHelper.MODE_ADD).sendInfoToOpponents("is ready: ");
    }

    @ParameterizedTest
    @CsvSource({"1, Army 5", "2, 'Armies 5 and 6'", "3, 'Armies 5, 6 and 7'"})
    void opponentIsToldWhichArmiesCanDefend(int count, String expected) {
        SArmy[] armies = {army(7), army(6), army(5)};
        SArmy[] used = count == 1 ? new SArmy[] {armies[2]}
              : java.util.Arrays.copyOfRange(armies, 3 - count, 3);
        defender("Enemy", used);

        announce();

        assertEquals(1, campaign.messages().size());
        String message = campaign.messages().getFirst();
        assertTrue(message.startsWith("Enemy: ED:[!] A "), message);
        assertTrue(message.contains("Davion unit is ready: " + expected + ". "), message);
    }

    @ParameterizedTest
    @CsvSource({"immune", "unmatched", "disabled", "excluding", "excluded", "unarmed", "same faction"})
    void playerWhoCannotFightIsNotTold(String reason) {
        SArmy enemy = army(5);
        SPlayer other = defender("Enemy", enemy);
        ExclusionList excluded = mock(ExclusionList.class);
        when(excluded.checkExclude(any())).thenReturn(ExclusionList.PLAYER_EXCLUDED);
        switch (reason) {
            case "immune" -> when(immunity.isImmune(other)).thenReturn(true);
            case "unmatched" -> when(attacker.matches(enemy, operation)).thenReturn(false);
            case "disabled" -> when(enemy.isDisabled()).thenReturn(true);
            case "excluding" -> when(other.getExclusionList()).thenReturn(excluded);
            case "excluded" -> when(searcher.getExclusionList()).thenReturn(excluded);
            case "unarmed" -> when(other.getArmies()).thenReturn(new Vector<>());
            default -> when(searcher.getHouseFightingFor()).thenReturn(liao);
        }

        announce();

        assertEquals(List.of(), campaign.messages());
        verify(attacker, never()).addOpponent(any());
    }

    @Test
    void ownFactionIsFoughtIfTheOperationAllowsIt() {
        when(searcher.getHouseFightingFor()).thenReturn(liao);
        when(liao.getName()).thenReturn("Liao");
        when(operation.getBooleanValue("AllowInFaction")).thenReturn(true);
        SArmy enemy = army(5);
        defender("Enemy", enemy);

        announce();

        verify(attacker).addOpponent(enemy);
        verify(enemy).addOpponent(attacker);
        assertEquals(1, campaign.messages().size());
    }

    @Test
    void removedArmyIsUnlinkedAndItsOpponentsAreTold() {
        SArmy enemy = army(5);
        defender("Enemy", enemy);
        when(enemy.getPlayerName()).thenReturn("Enemy");
        when(attacker.getOpponents()).thenReturn(new Vector<>(List.of(enemy)));

        new OpponentListHelper(searcher, OpponentListHelper.MODE_REMOVE).sendInfoToOpponents("has left.");

        verify(enemy).removeOpponent(attacker);
        verify(attacker).setOpponents(new Vector<>());
        assertTrue(campaign.messages().getFirst().contains("Davion unit has left."),
              campaign.messages().toString());
    }
}
