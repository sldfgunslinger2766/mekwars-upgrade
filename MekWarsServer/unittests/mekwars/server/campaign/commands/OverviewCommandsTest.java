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

package mekwars.server.campaign.commands;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Hashtable;
import java.util.List;
import java.util.TreeMap;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;

import mekwars.common.CampaignData;
import mekwars.common.Influences;
import mekwars.common.campaign.operations.Operation;
import mekwars.common.util.UnitFileNames;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.commands.admin.AdminRandomlySetPlanetProductionCommand;
import mekwars.server.campaign.commands.admin.AdminRemoveUnitsOnMarketCommand;
import mekwars.server.campaign.commands.admin.AdminReturnPlanetsToOriginalOwnersCommand;
import mekwars.server.campaign.commands.mod.GetPlayerUnitsCommand;
import mekwars.server.campaign.market.Market;
import mekwars.server.campaign.operations.OperationManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

/**
 * Tests commands that show the state of the campaign. Davion owns Galax and has a part of Luthien, which belongs to
 * Kurita.
 */
class OverviewCommandsTest extends CommandTestBase {
    private SPlanet galax;
    private SPlanet luthien;

    @BeforeEach
    void createPlanets() {
        CampaignData data = mock(CampaignData.class);
        when(davion.getId()).thenReturn(1);
        when(kurita.getId()).thenReturn(2);
        galax = planet("Galax", davion, 100, 0);
        luthien = planet("Luthien", kurita, 30, 70);
        for (SHouse house : List.of(davion, kurita)) {
            String name = house.getName();
            when(data.getHouseByName(name)).thenReturn(house);
            when(house.getColoredName()).thenReturn(name);
            when(house.getColoredNameAsLink()).thenReturn(name);
            when(house.getAllOnlinePlayers()).thenReturn(new Hashtable<>());
            when(house.getReservePlayers()).thenReturn(new ConcurrentHashMap<>());
            when(house.getActivePlayers()).thenReturn(new ConcurrentHashMap<>());
            when(house.getFightingPlayers()).thenReturn(new ConcurrentHashMap<>());
            when(house.getSmallPlayers()).thenReturn(new Hashtable<>());
            doReturn(house).when(campaign.main()).getHouseFromPartialString(name, "Hanse");
        }
        when(data.getAllHouses()).thenReturn(List.of(davion, kurita));
        when(data.getAllPlanets()).thenReturn(List.of(galax, luthien));
        doReturn(data).when(campaign.main()).getData();
        when(campaign.operations().getRunningOps()).thenReturn(new TreeMap<>());
    }

    private static SPlanet planet(String name, SHouse owner, int davionShare, int kuritaShare) {
        SPlanet planet = mock(SPlanet.class);
        Influences influences = mock(Influences.class);
        when(influences.getInfluence(1)).thenReturn(davionShare);
        when(influences.getInfluence(2)).thenReturn(kuritaShare);
        when(planet.getInfluence()).thenReturn(influences);
        when(planet.getName()).thenReturn(name);
        when(planet.getNameAsColoredLink()).thenReturn(name);
        when(planet.getSmallStatus(true)).thenReturn(name);
        when(planet.getOwner()).thenReturn(owner);
        when(planet.getConquestPoints()).thenReturn(100);
        return planet;
    }

    /** Sends a command and returns all new messages. */
    private String show(Command command, String arguments) {
        campaign.messages().clear();
        send(command, arguments, hanse);
        return String.join("\n", campaign.messages());
    }

    @Test
    void factionShowsItsPlanets() {
        when(davion.getInitialHouseRanking()).thenReturn(100);

        String text = show(new HouseCommand(), "Davion");

        assertTrue(text.contains("Ranking: +30/100"), text);
        assertTrue(text.contains("<b>Planets (Owned):</b><br>Galax<br>"), text);
        assertTrue(text.indexOf("Luthien") > text.indexOf("Planets (Contested)"), text);
        assertTrue(show(new HouseCommand(), "Unknown").contains("Could not find faction"));
    }

    @Test
    void universeCanBeFiltered() {
        String all = show(new ISStatusCommand(), "Davion");
        assertTrue(all.contains("Galax") && all.contains("Luthien"), all);
        String own = show(new ISStatusCommand(), "Davion#own");
        assertTrue(own.contains("Galax") && !own.contains("Luthien"), own);
        String shared = show(new ISStatusCommand(), "Davion#Kurita");
        assertTrue(!shared.contains("Galax") && shared.contains("Luthien"), shared);
    }

    @Test
    void activePlayersAreHiddenFromOthers() {
        davion.getActivePlayers().put("melissa", melissa);
        kurita.getActivePlayers().put("theodore", theodore);
        when(melissa.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        when(theodore.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);

        campaign.set("HideActiveStatus", false);
        String open = show(new PlayersCommand(), "");
        assertTrue(open.contains("Active Duty Players:</h2><br><b>Davion:</b> Melissa"), open);

        campaign.set("HideActiveStatus", true);
        String hidden = show(new PlayersCommand(), "");
        assertTrue(hidden.contains("<i>Melissa</i> (Active: 1)"), hidden);
        assertTrue(hidden.contains("Theodore<br>"), hidden);
        assertFalse(hidden.contains("<i>Theodore"), hidden);
    }

    @Test
    void moderatorSeesTheUnitsOfAPlayer() {
        giveUnit(theodore);
        Hashtable<String, Command> commands = new Hashtable<>();
        commands.put("SCRAP", new ScrapCommand());
        doReturn(commands).when(campaign.main()).getServerCommands();

        assertTrue(show(new GetPlayerUnitsCommand(), "Theodore#Scrap").contains("LPU|Scrap|Theodore|5 Orion (4/5)#"));
        assertTrue(show(new GetPlayerUnitsCommand(), "Theodore#Dance").contains("Unknown command Dance"));
    }

    @Test
    void offersAreRemovedFromTheMarket() {
        Market market = replaceMarket(Market.class);

        send(new AdminRemoveUnitsOnMarketCommand(), "12", hanse);
        verify(market).removeListing(12);
        send(new AdminRemoveUnitsOnMarketCommand(), "Melissa", hanse);
        verify(market, never()).removePlayerListings(any());
        when(market.hasActiveListings(melissa)).thenReturn(true);
        send(new AdminRemoveUnitsOnMarketCommand(), "Melissa", hanse);
        verify(market).removePlayerListings(melissa);
        verify(market, never()).removeAllListings();
        send(new AdminRemoveUnitsOnMarketCommand(), "all", hanse);
        verify(market).removeAllListings();
    }

    @Test
    void playerLearnsWhomAnArmyCanAttack() {
        campaign.set("ProbeInReserve", true).set("UseOperationsRule", false).set("ShowInfInCheckAttack", true);
        SArmy own = mock(SArmy.class);
        SArmy target = mock(SArmy.class);
        when(hanse.getArmy(1)).thenReturn(own);
        when(own.getOpponents()).thenReturn(new Vector<>(List.of(target)));
        TreeMap<String, String> legal = new TreeMap<>();
        legal.put("Raid", "");
        doReturn(legal).when(own).getLegalOperations();
        when(target.getPlayerName()).thenReturn("Theodore");
        when(target.getAmountOfUnits()).thenReturn(4);
        OperationManager operations = campaign.operations();
        Operation raid = mock(Operation.class);
        when(operations.getOperation("Raid")).thenReturn(raid);
        when(own.matches(target, raid)).thenReturn(true);

        String text = show(new CheckAttackCommand(), "1");
        assertTrue(text.contains("Kurita(4)") && text.contains("[Raid]"), text);
        assertFalse(text.contains("Theodore"), "the name of the player is secret");

        when(operations.validateShortDefense(any(), any(), any(), any())).thenReturn("too weak");
        assertFalse(show(new CheckAttackCommand(), "1").contains("Raid"));
    }

    @Test
    void someNamesCannotEnroll() {
        for (String name : List.of("Nobody1", "DRAW", "SERVER", "[Dedicated] Host", "Davion", "Han~se", "Han#se")) {
            SPlayer visitor = mock(SPlayer.class);
            when(visitor.getName()).thenReturn(name);
            campaign.messages().clear();
            send(new EnrollCommand(), "", visitor);
            assertFalse(campaign.messages().stream().anyMatch(text -> text.contains("WELCOME")), name);
            assertFalse(campaign.messages().isEmpty(), name);
        }
    }

    // The next tests show errors in the program. They expect the right behavior and are to be enabled with the fixes.

    @Test
    void onlyBuildTablesAreListed(@TempDir Path folder) throws IOException {
        Files.writeString(folder.resolve("secret.txt"), "1 password\n");
        try (MockedStatic<UnitFileNames> names = mockStatic(UnitFileNames.class)) {
            names.when(() -> UnitFileNames.toFileName(anyString())).thenAnswer(call -> call.getArgument(0));

            String text = show(new BuildTableListCommand(), folder.toString());

            assertFalse(text.contains("secret.txt"), text);
        }
    }

    @Test
    void productionOfAFactionIsTheSumOfItsPlanets() {
        ConcurrentHashMap<String, SPlanet> planets = new ConcurrentHashMap<>();
        planets.put("Galax", galax);
        planets.put("Luthien", luthien);
        when(davion.getPlanets()).thenReturn(planets);
        when(kurita.getPlanets()).thenReturn(new ConcurrentHashMap<>());
        when(galax.getCompProduction()).thenReturn(5);
        when(luthien.getCompProduction()).thenReturn(5);
        doReturn(0).when(campaign.main()).getRandomNumber(anyInt());

        send(new AdminRandomlySetPlanetProductionCommand(), "0#0#confirm", hanse);
        send(new AdminRandomlySetPlanetProductionCommand(), "0#0#confirm#confirm", hanse);

        verify(davion).setComponentProduction(10);
    }

    @Test
    void factionWithoutVisiblePlayersIsNotListed() {
        when(theodore.isInvisible()).thenReturn(true);
        kurita.getReservePlayers().put("theodore", theodore);
        davion.getReservePlayers().put("melissa", melissa);

        for (boolean hideStatus : List.of(false, true)) {
            campaign.set("HideActiveStatus", hideStatus);
            String players = show(new PlayersCommand(), "");
            assertTrue(players.contains("<b>Davion:</b> Melissa"), players);
            assertFalse(players.contains("Kurita"), players);
        }
    }

    @Test
    void newProductionCountsForTheFaction() {
        ConcurrentHashMap<String, SPlanet> planets = new ConcurrentHashMap<>();
        planets.put("Galax", galax);
        when(davion.getPlanets()).thenReturn(planets);
        when(kurita.getPlanets()).thenReturn(new ConcurrentHashMap<>());
        when(galax.getCompProduction()).thenReturn(0, 7);
        doReturn(7).when(campaign.main()).getRandomNumber(10);

        send(new AdminRandomlySetPlanetProductionCommand(), "5#10#confirm#confirm", hanse);

        verify(galax).setCompProduction(7);
        verify(davion).setComponentProduction(7);
    }

    @Test
    void planetsStayIfAnOriginalOwnerIsMissing() {
        ConcurrentHashMap<String, SPlanet> planets = new ConcurrentHashMap<>();
        planets.put("Galax", galax);
        when(davion.getPlanets()).thenReturn(planets);
        when(kurita.getPlanets()).thenReturn(new ConcurrentHashMap<>());
        when(galax.getOriginalOwner()).thenReturn("Davion");
        when(luthien.getOriginalOwner()).thenReturn("Rasalhague");
        doReturn(davion).when(campaign.main()).getHouseFromPartialString("Davion", null);
        doReturn(null).when(campaign.main()).getHouseFromPartialString("Rasalhague", null);

        send(new AdminReturnPlanetsToOriginalOwnersCommand(), "confirm#confirm", hanse);

        assertMessage("Luthien (Rasalhague)");
        assertTrue(planets.containsKey("Galax"));
        verify(galax, never()).setOwner(any(), any(), anyBoolean());

        when(luthien.getOriginalOwner()).thenReturn("Davion");
        send(new AdminReturnPlanetsToOriginalOwnersCommand(), "confirm#confirm", hanse);

        verify(luthien).setOwner(kurita, davion, true);
        verify(davion).removePlanet(galax);
    }
}
