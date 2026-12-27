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

package mekwars.server.campaign.operations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import java.util.Vector;

import mekwars.common.AdvancedTerrain;
import mekwars.common.Continent;
import mekwars.common.PlanetEnvironment;
import mekwars.common.PlanetEnvironments;
import mekwars.common.Terrain;
import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.mercenaries.ContractInfo;
import mekwars.server.campaign.mercenaries.MercHouse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/** Tests who takes part in a battle that waits for more players, and in which team. */
class ShortOperationTest {
    private final Properties settings = new Properties();
    private final SHouse davion = house("Davion");
    private final SHouse kurita = house("Kurita");
    private TestCampaign campaign;
    private SPlayer hanse;
    private SPlayer theodore;

    @BeforeEach
    void createCampaign() {
        campaign = new TestCampaign();
        doReturn("").when(campaign.main()).getMegaMekOptionsToString();
        doReturn(new Random(1)).when(campaign.main()).getRandom();
        when(campaign.operations().getOperation(anyString()))
              .thenAnswer(call -> new Operation(call.getArgument(0), new DefaultOperation(), settings));
        hanse = player("Hanse", davion, 1, 1000);
        theodore = player("Theodore", kurita, 2, 2000);
        // the battle does not start when the first defender comes
        settings.setProperty("FreeForAllOperation", "true");
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    @Test
    void playersComeAndGo() {
        ShortOperation battle = attack();
        battle.addDefender(theodore, theodore.getArmy(1), "");

        assertEquals(Map.of("hanse", 1, "theodore", 1), battle.getAllPlayersAndArmies());
        assertTrue(battle.hasPlayer(hanse));
        assertTrue(battle.hasPlayerFrom(kurita));
        assertTrue(battle.hasPlayerWhoseHouseBeginsWith("dav"));
        assertFalse(battle.hasPlayerWhoseHouseBeginsWith("lia"));
        assertEquals(3000, battle.getStartingBV());
        assertEquals(8, battle.getStartingUnits());
        assertEquals(ShortOperation.STATUS_WAITING, battle.getStatus());
        verify(theodore).lockArmy(1);

        battle.removeDefender(theodore);
        assertFalse(battle.hasPlayer(theodore));
        assertEquals(1000, battle.getStartingBV());
        assertEquals(4, battle.getStartingUnits());
        battle.removeAttacker(hanse);
        battle.removeAttacker(hanse);
        assertEquals(0, battle.getStartingBV());
        assertTrue(battle.getAllPlayerNames().isEmpty());
    }

    @Test
    void onlyOneCanClaimTheDefense() {
        ShortOperation battle = attack();

        assertTrue(battle.claimDefense());
        assertFalse(battle.claimDefense());
    }

    @Test
    void botIsRecognizedByItsName() {
        ShortOperation battle = attack();
        assertFalse(battle.isBotBattle());

        SPlayer bot = player("[Bot] Kurita", kurita, 2, 100);
        battle.addDefender(bot, bot.getArmy(1), "");

        assertTrue(battle.isBotBattle());
    }

    @Test
    void teamsHaveLimits() {
        settings.setProperty("TeamSize", "2");
        settings.setProperty("MaxBVDifference", "100");
        settings.setProperty("MaxAttackerBV", "1900");
        ShortOperation battle = attack();

        assertEquals("", battle.checkTeam(1, 999, true));
        assertTrue(battle.checkTeam(1, 1000, true).contains("too large"));
        SPlayer melissa = player("Melissa", davion, 1, 1);
        battle.addAttacker(melissa, melissa.getArmy(1), "");
        assertTrue(battle.checkTeam(1, 0, true).contains("Full"));
        assertEquals("", battle.checkTeam(2, 0, true));
        assertEquals(1, battle.getAttackersTeam());
        assertEquals(1001, battle.getAttackersBV());
    }

    @Test
    void factionStaysInOneTeam() {
        ShortOperation battle = attack();

        assertEquals(1, battle.getFactionTeam("DAVION"));
        assertEquals(2, battle.getFactionTeam("Kurita"), "the first free team");
    }

    @Test
    void allPlayersMustBeOnTheList() {
        ShortOperation battle = attack();
        battle.addDefender(theodore, theodore.getArmy(1), "");

        assertTrue(battle.validatePlayers(new TreeSet<>(Set.of("hanse", "theodore", "melissa"))));
        assertFalse(battle.validatePlayers(new TreeSet<>(Set.of("hanse"))));
    }

    @Test
    void battleIsRemovedAfterThreeTicks() {
        ShortOperation battle = attack();

        assertEquals(List.of(false, false, false, true), List.of(battle.decrementShowsToClear(),
              battle.decrementShowsToClear(), battle.decrementShowsToClear(), battle.decrementShowsToClear()));
    }

    @Test
    void reportsDuringTheBattleAreKept() {
        ShortOperation battle = attack();

        battle.addInProgressUpdate("5*Hanse*0*0*1* *true*false*false*a.blk");
        battle.addInProgressUpdate("5*Hanse*3*0*1* *true*false*false*a.blk");
        battle.addInProgressUpdate("MW*7*8*true");

        assertEquals(Set.of(5), battle.getUnitsInProgress().keySet());
        assertEquals(3, battle.getUnitsInProgress().get(5).getPilothits(), "the last report counts");
        assertEquals(Set.of(7), battle.getPilotsInProgress().keySet());
        assertTrue(battle.getPilotsInProgress().get(7).isDead());
    }

    @Test
    void mercenariesFulfillOnlyTheirKindOfContract() {
        MercHouse mercenaries = mock(MercHouse.class);
        when(mercenaries.isMercHouse()).thenReturn(true);
        SPlayer natasha = player("Natasha", mercenaries, 1, 1);
        ContractInfo contract = new ContractInfo(100, 1, davion, "Natasha", ContractInfo.CONTRACT_LAND);
        when(mercenaries.getContractInfo(natasha)).thenReturn(contract);
        ShortOperation battle = attack();

        battle.checkMercContracts(natasha, ContractInfo.CONTRACT_LAND, 7);
        battle.checkMercContracts(natasha, ContractInfo.CONTRACT_UNITS, 50);
        battle.checkMercContracts(hanse, ContractInfo.CONTRACT_LAND, 50);

        assertEquals(7, contract.getEarnedAmount());
    }

    // The next test shows an error in the program. It expects the right behavior and is to be enabled with the fix.

    @Test
    @Disabled("Bug: a new faction can get the team of another one, because the players are checked by name, not by team")
    void newFactionGetsAFreeTeam() {
        when(hanse.getTeamNumber()).thenReturn(2);
        when(theodore.getTeamNumber()).thenReturn(1);
        ShortOperation battle = attack();
        battle.addDefender(theodore, theodore.getArmy(1), "");

        assertEquals(3, battle.getFactionTeam("Liao"));
    }

    /** Hanse attacks. Nobody is told about it. */
    private ShortOperation attack() {
        SPlanet planet = mock(SPlanet.class);
        when(planet.getName()).thenReturn("Galtor");
        PlanetEnvironment environment = new PlanetEnvironment();
        Terrain terrain = new Terrain();
        terrain.setName("Hills");
        terrain.getEnvironments().add(environment);
        PlanetEnvironments environments = new PlanetEnvironments();
        environments.add(new Continent(10, terrain, new AdvancedTerrain()));
        when(planet.getEnvironments()).thenReturn(environments);
        return new ShortOperation("Raid", planet, hanse, hanse.getArmy(1), new ArrayList<>(), 3, -1, true);
    }

    private SPlayer player(String name, SHouse house, int team, int battleValue) {
        SArmy army = mock(SArmy.class);
        when(army.getID()).thenReturn(1);
        when(army.getBV()).thenReturn(battleValue);
        when(army.getOperationsBV(any())).thenReturn(battleValue);
        when(army.getAmountOfUnits()).thenReturn(4);
        when(army.getUnits()).thenReturn(new Vector<>());
        SPlayer player = campaign.mockPlayer(name, house);
        when(player.getArmy(anyInt())).thenReturn(army);
        when(player.getLockedArmy()).thenReturn(army);
        when(player.getTeamNumber()).thenReturn(team);
        return player;
    }

    private static SHouse house(String name) {
        SHouse house = mock(SHouse.class);
        when(house.getName()).thenReturn(name);
        return house;
    }
}
