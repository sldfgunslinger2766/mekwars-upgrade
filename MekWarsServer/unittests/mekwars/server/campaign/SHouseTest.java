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

package mekwars.server.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.Vector;

import megamek.common.TechConstants;
import mekwars.common.Influences;
import mekwars.common.SubFaction;
import mekwars.common.Unit;
import mekwars.common.UnitFactory;
import mekwars.common.util.ComponentToCritsConverter;
import mekwars.common.util.Position;
import mekwars.server.campaign.mercenaries.ContractInfo;
import mekwars.server.campaign.mercenaries.MercHouse;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

/** Tests factions: their money, prices, components, hangar, planets, and saving. */
class SHouseTest {
    private TestCampaign campaign;
    private SHouse davion;

    @BeforeEach
    void createFaction() {
        campaign = new TestCampaign();
        doAnswer(call -> campaign.main().getData().getHouseByName(call.getArgument(0)))
              .when(campaign.main()).getHouseFromPartialString(anyString());
        doAnswer(call -> campaign.main().getData().getHouseByName(call.getArgument(0)))
              .when(campaign.main()).getHouseFromPartialString(anyString(), any());
        doNothing().when(campaign.main()).doSendHouseMail(any(), anyString(), anyString());
        davion = addFaction(new SHouse(1, "Davion", "#FFFF00", 4, 5, "FS"));
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    @Test
    void factionIsTheSameAfterSavingAndLoading() {
        davion.setMoney(123);
        davion.setLogo("http://www.example.com/logo.png");
        davion.setAnnouncement("Hello\nWorld");
        davion.setMessageOfTheDay("Attack!");
        davion.setInitialHouseRanking(7);
        davion.setConquerable(false);
        davion.setInHouseAttacks(true);
        davion.setHousePlayerColors("#112233");
        davion.setHouseDefectionFrom(true);
        davion.setHouseDefectionTo(false);
        davion.setBaseGunner(3, Unit.VEHICLE);
        davion.setBasePilot(6, Unit.AERO);
        davion.setTechLevel(TechConstants.T_CLAN_TW);
        davion.setTechResearchPoints(9);
        davion.getSubFactionList().put("Guards", new SubFaction("Guards", "2"));
        davion.addLeader("Hanse");
        davion.getComponents().get(Unit.VEHICLE).set(Unit.HEAVY, 55);

        SHouse loaded = new SHouse(1);
        loaded.fromString(davion.toString(), new Random(0));

        assertEquals("Davion", loaded.getName());
        assertEquals("FS", loaded.getAbbreviation());
        assertEquals("#FFFF00", loaded.getHouseColor());
        assertEquals(123, loaded.getMoney());
        assertEquals("http://www.example.com/logo.png", loaded.getLogo());
        assertTrue(loaded.getAnnouncement().startsWith("Hello"), loaded.getAnnouncement());
        assertEquals("Attack!", loaded.getMessageOfTheDay());
        assertEquals(7, loaded.getInitialHouseRanking());
        assertFalse(loaded.isConquerable());
        assertTrue(loaded.isInHouseAttacks());
        assertEquals("#112233", loaded.getHousePlayerColor());
        assertTrue(loaded.getHouseDefectionFrom());
        assertFalse(loaded.getHouseDefectionTo());
        assertEquals(3, loaded.getBaseGunner(Unit.VEHICLE));
        assertEquals(6, loaded.getBasePilot(Unit.AERO));
        assertEquals(TechConstants.T_CLAN_TW, loaded.getTechLevel());
        assertEquals(9, loaded.getTechResearchPoints());
        assertEquals("2", loaded.getSubFactionList().get("Guards").getConfig("AccessLevel"));
        assertTrue(loaded.isLeader("hanse"));
        assertEquals(55, loaded.getPP(Unit.HEAVY, Unit.VEHICLE));
        assertEquals(0, loaded.getPP(Unit.HEAVY, Unit.MEK));
    }

    @Test
    void pricesDependOnTheFaction() {
        assertEquals(60, davion.getPriceForUnit(Unit.HEAVY, Unit.MEK));
        assertEquals(30, davion.getPriceForUnit(Unit.HEAVY, Unit.VEHICLE));
        assertEquals(40, davion.getInfluenceForUnit(Unit.HEAVY, Unit.MEK));
        assertEquals(45000, davion.getPPCost(Unit.HEAVY, Unit.VEHICLE));

        davion.setHouseUnitPriceMod(Unit.MEK, Unit.HEAVY, -5);
        davion.setHouseUnitFluMod(Unit.MEK, Unit.HEAVY, -100);
        davion.setHouseUnitComponentMod(Unit.VEHICLE, Unit.HEAVY, -100000);
        assertEquals(55, davion.getPriceForUnit(Unit.HEAVY, Unit.MEK));
        assertEquals(0, davion.getInfluenceForUnit(Unit.HEAVY, Unit.MEK));
        assertEquals(1, davion.getPPCost(Unit.HEAVY, Unit.VEHICLE), "units always need components");
    }

    @Test
    void componentsNeedAFactory() {
        assertEquals("", davion.addPP(Unit.LIGHT, Unit.MEK, 10, true));
        assertEquals(0, davion.getPP(Unit.LIGHT, Unit.MEK));

        addFactory(addPlanet(1, davion, 0), "Davion", 0);
        assertNotEquals("", davion.addPP(Unit.LIGHT, Unit.MEK, 10, true));
        assertEquals(10, davion.getPP(Unit.LIGHT, Unit.MEK));
        assertTrue(campaign.messages().getLast().startsWith("Davion!: HS|"), campaign.messages().toString());

        campaign.set("ProduceComponentsWithNoFactory", true);
        davion.addPP(Unit.HEAVY, Unit.VEHICLE, 7, false);
        assertEquals(7, davion.getPP(Unit.HEAVY, Unit.VEHICLE));
    }

    @Test
    void factionBuildsWithoutAFactory() throws IOException {
        SHouse nomads = createNomads();
        assertFalse(nomads.canBuildWithoutFactory(Unit.INFANTRY, Unit.LIGHT));
        assertEquals("", nomads.addPP(Unit.LIGHT, Unit.INFANTRY, 10, false));

        campaign.set("BuildInfantryWithoutFactory", true);
        assertTrue(nomads.canBuildWithoutFactory(Unit.INFANTRY, Unit.LIGHT));
        assertFalse(nomads.canBuildWithoutFactory(Unit.VEHICLE, Unit.LIGHT));
        assertNotEquals("", nomads.addPP(Unit.LIGHT, Unit.INFANTRY, 10, false));
        assertEquals(10, nomads.getPP(Unit.LIGHT, Unit.INFANTRY));

        campaign.set("BuildAllWithoutFactory", true).set("UseOnlyLightInfantry", false);
        assertTrue(nomads.canBuildWithoutFactory(Unit.INFANTRY, Unit.LIGHT));
        assertFalse(nomads.canBuildWithoutFactory(Unit.INFANTRY, Unit.ASSAULT), "there is no build table");
    }

    @Test
    void unitWithoutAFactoryComesFromTheTableOfTheFaction() throws IOException {
        SUnitFactory replacement = createNomads().createWithoutFactory(Unit.LIGHT);
        List<Object> arguments = new ArrayList<>();
        try (MockedConstruction<SUnit> units = mockConstruction(SUnit.class,
              (unit, context) -> arguments.addAll(context.arguments()))) {
            assertEquals(units.constructed(), replacement.getMechProduced(Unit.INFANTRY, null));
        }

        assertEquals(List.of("Built by Nomads", "Foot Platoon.blk", Unit.LIGHT), arguments);
        assertEquals("", replacement.getOrigin());
        assertEquals("", replacement.addRefresh(30, true));
        assertEquals(0, replacement.getTicksUntilRefresh());
        assertTrue(campaign.messages().isEmpty());
    }

    @Test
    void overflowOfComponentsBecomesAUnitWithoutAFactory() throws IOException {
        SHouse nomads = createNomads();
        campaign.set("BuildInfantryWithoutFactory", true).set("LightInfantryPP", 100)
              .set("UseAutoProdClassic", true).set("UseAutoProdNew", false).set("AutoProductionFailureRate", 0)
              .set("APAtMaxLightUnits", 1);
        nomads.addPP(Unit.LIGHT, Unit.INFANTRY, 150, false);

        String report;
        try (MockedConstruction<SUnit> ignored = mockConstruction(SUnit.class, (unit, context) -> {
            when(unit.getType()).thenReturn(Unit.INFANTRY);
            when(unit.getWeightClass()).thenReturn(Unit.LIGHT);
            when(unit.getModelName()).thenReturn("Foot Platoon");
            when(unit.getPilot()).thenReturn(new SPilot("Dana", 4, 5));
        })) {
            report = nomads.tick(false, 1);
        }

        assertTrue(report.contains("A militia unit [Foot Platoon] activated for front line duty!"), report);
        assertEquals(1, nomads.getHangar(Unit.INFANTRY).get(Unit.LIGHT).size());
        assertEquals(50, nomads.getPP(Unit.LIGHT, Unit.INFANTRY));
    }

    /** Creates a faction that has no factories, only a build table for light infantry. */
    private SHouse createNomads() throws IOException {
        Path folder = Files.createDirectories(Path.of("data", "buildtables", BuildTable.STANDARD));
        Files.writeString(folder.resolve("Nomads_LightInfantry.txt"), "1 Foot Platoon.blk\n");
        return addFaction(new SHouse(7, "Nomads", "#00FF00", 4, 5, "NOM"));
    }

    @Test
    void factoryMustBeReadyAndMayHaveToBeNative() {
        SPlanet planet = addPlanet(1, davion, 0);
        assertNull(davion.getNativeFactoryForProduction(Unit.MEK, Unit.LIGHT, false));

        SUnitFactory captured = addFactory(planet, "Kurita", 0);
        SUnitFactory busy = addFactory(planet, "Davion", 5);
        assertSame(captured, davion.getNativeFactoryForProduction(Unit.MEK, Unit.LIGHT, false));
        assertNull(davion.getNativeFactoryForProduction(Unit.MEK, Unit.LIGHT, true));
        assertNull(davion.getNativeFactoryForProduction(Unit.VEHICLE, Unit.LIGHT, false));
        assertEquals(2, davion.getPossibleFactoryForProduction(Unit.MEK, Unit.LIGHT, true).size());

        busy.setTicksUntilRefresh(0);
        busy.setAccessLevel(3);
        assertSame(busy, davion.getNativeFactoryForProduction(Unit.MEK, Unit.LIGHT, true));
        assertSame(busy, davion.getNativeAccessableFactoryForProduction(Unit.MEK, Unit.LIGHT, 3, "Hanse"));
        assertNull(davion.getNativeAccessableFactoryForProduction(Unit.MEK, Unit.LIGHT, 2, "Hanse"));
    }

    @Test
    void unitsForSaleDoNotLeaveTheHangar() {
        campaign.set("MaxLightUnits", 10);
        SUnit forSale = unit(Unit.STATUS_FOR_SALE);
        SUnit free = unit(Unit.STATUS_OK);
        List<SUnit> hangar = davion.getHangar(Unit.MEK).get(Unit.LIGHT);
        hangar.addAll(List.of(forSale, free));

        assertEquals(9, davion.remainingHangarSpaceForWeightclass(Unit.LIGHT, Unit.MEK));
        assertEquals(5, davion.remainingHangarSpaceForWeightclass(Unit.LIGHT, Unit.VEHICLE), "half of it");
        assertSame(free, davion.getEntity(Unit.LIGHT, Unit.MEK));
        assertNull(davion.getEntity(Unit.LIGHT, Unit.MEK));
        assertEquals(List.of(forSale), hangar);
    }

    @Test
    void factionsCanBeKeptOffTheBlackMarket() {
        assertTrue(davion.maySellOnBM());
        assertTrue(davion.mayBuyFromBM());

        campaign.set("BMNoSell", "Kurita$Davion$").set("BMNoBuy", "Dav$");
        assertFalse(davion.maySellOnBM());
        assertTrue(davion.mayBuyFromBM());
    }

    @Test
    void unitIsSupportedAsLongAsOneFactoryBuildsIt() {
        davion.addUnitSupported(" a.mtf ", true);
        davion.addUnitSupported("a.mtf", true);
        davion.addUnitSupported(" ", true);
        assertEquals(Map.of("a.mtf", 2), davion.getSupportedUnits());

        davion.removeUnitSupported("a.mtf", true);
        assertTrue(davion.houseSupportsUnit("a.mtf"));
        davion.removeUnitSupported("a.mtf", true);
        davion.removeUnitSupported("a.mtf", true);
        assertFalse(davion.houseSupportsUnit("a.mtf"));
        assertEquals(2, campaign.messages().size(), "one for the first factory, one for the last");
    }

    @Test
    void planetsGiveBaysAndComponents() {
        SPlanet planet = addPlanet(1, davion, 0);
        planet.setBaysProvided(3);
        planet.setCompProduction(4);
        davion.removePlanet(planet);
        davion.setBaysProvided(0);
        davion.setComponentProduction(0);

        davion.addPlanet(planet);
        davion.addPlanet(planet);
        assertEquals(3, davion.getBaysProvided());
        assertEquals(4, davion.getComponentProduction());

        davion.removePlanet(planet);
        davion.removePlanet(planet);
        assertEquals(0, davion.getBaysProvided());
        assertEquals(0, davion.getComponentProduction());
    }

    @Test
    void distanceIsMeasuredFromTheNearestPlanet() {
        SHouse kurita = addFaction(new SHouse(2, "Kurita", "#FF0000", 4, 5, "DC"));
        addPlanet(1, davion, 0);
        SPlanet border = addPlanet(2, davion, 6);
        SPlanet target = addPlanet(3, kurita, 10);

        assertEquals(0, davion.getDistanceTo(border, null));
        assertEquals(4, davion.getDistanceTo(target, null));
    }

    @Test
    void richerFactionsComeLater() {
        SHouse kurita = new SHouse(2, "Kurita", "#FF0000", 4, 5, "DC");
        assertTrue(davion.compareTo(kurita) < 0, "by name");
        davion.addMoney(1);
        assertTrue(davion.compareTo(kurita) > 0);
        assertNotEquals(davion, kurita);
        assertEquals(davion, new SHouse(9, "Davion", "#000000", 1, 1, "X"));
    }

    @Test
    void newTechLevelUsesUpTheResearch() {
        assertEquals(1, davion.getTechResearchLevel(TechConstants.T_INTRO_BOX_SET));
        assertEquals(5, davion.getTechResearchLevel(TechConstants.T_CLAN_TW));
        assertEquals(9, davion.getTechResearchLevel(TechConstants.T_ALL));

        davion.setTechLevel(TechConstants.T_CLAN_ADVANCED);
        davion.addTechResearchPoint(5);
        davion.updateHouseTechLevel();
        assertEquals(TechConstants.T_CLAN_ADVANCED, davion.getTechLevel());
        assertEquals(0, davion.getTechResearchPoints());
    }

    @Test
    void mercenariesFightForTheirEmployer() {
        MercHouse mercenaries = createMercenaries();
        SPlayer natasha = campaign.mockPlayer("Natasha", mercenaries);

        assertSame(davion, mercenaries.getHouseFightingFor(natasha));
        assertTrue(mercenaries.endContract(natasha));
        assertFalse(mercenaries.endContract(natasha));
        assertSame(mercenaries, mercenaries.getHouseFightingFor(natasha));
        assertNull(mercenaries.getContractInfo(natasha));
    }

    @Test
    void contractsAreSavedWithTheFaction() {
        MercHouse mercenaries = createMercenaries();
        SPlayer natasha = campaign.mockPlayer("Natasha", mercenaries);
        campaign.mockPlayer("Hanse", davion);
        String saved = mercenaries.toString();
        assertTrue(saved.startsWith("[M]"), saved);

        MercHouse loaded = new MercHouse(3);
        loaded.fromString(saved.substring(3), new Random(0));

        ContractInfo contract = loaded.getContractInfo(natasha);
        assertEquals(100, contract.getContractDuration());
        assertEquals(20, contract.getPayment());
        assertEquals(30, contract.getEarnedAmount());
        assertEquals(ContractInfo.CONTRACT_LAND, contract.getType());
        assertEquals("hanse", contract.getOfferingPlayerName());
        assertSame(davion, contract.getEmployingHouse());
    }

    @Test
    void contractTypesHaveNames() {
        for (int type = ContractInfo.CONTRACT_EXP; type <= ContractInfo.CONTRACT_DELAY; type++) {
            assertEquals(type, ContractInfo.getContractType(ContractInfo.getContractName(type)));
        }
    }

    @Test
    void trainingFactionIsMarkedInTheSave() {
        NewbieHouse training = new NewbieHouse(4, "Training", "#FFFFFF", 4, 5, "TR");

        assertTrue(training.toString().startsWith("[N][C]Training|"), training.toString());
        assertTrue(training.isNewbieHouse());
        assertEquals(0, training.getMoney());
        assertEquals(training.getPPCost(Unit.LIGHT, Unit.MEK), training.getPP(Unit.LIGHT, Unit.MEK));
    }

    @Test
    void newPlayersCannotRequestUnitsAtAnyTime() {
        NewbieHouse training = new NewbieHouse(4, "Training", "#FFFFFF", 4, 5, "TR");
        SPlayer player = campaign.mockPlayer("Theodore", training);
        Vector<SUnit> units = new Vector<>(List.of(unit(0), unit(0), unit(0)));
        when(player.getUnits()).thenReturn(units);
        campaign.set("NumUnitsToQualifyForNew", 2);

        when(player.getDutyStatus()).thenReturn(SPlayer.STATUS_FIGHTING);
        assertTrue(training.requestNewMech(player, false, null).contains("while playing"));
        when(player.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        assertTrue(training.requestNewMech(player, false, null).contains("active duty"));
        when(player.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        assertTrue(training.requestNewMech(player, false, null).contains("enough units"));

        training.addResetPlayer(player, 1);
        assertTrue(training.requestNewMech(player, true, null).contains("0 post-game resets"));
        assertEquals(0, training.getResetsRemaining(player));
    }

    @Test
    void rulesForPartsAreSaved() {
        campaign.set("UsePartsRepair", true);
        ComponentToCritsConverter converter = new ComponentToCritsConverter();
        converter.setCritName("Heat Sink");
        converter.setMinCritLevel(12);
        converter.setComponentUsedType(Unit.MEK);
        converter.setComponentUsedWeight(Unit.HEAVY);
        davion.addComponentConverter(converter);

        SHouse loaded = new SHouse(1);
        loaded.fromString(davion.toString(), new Random(0));

        assertEquals(Set.of("Heat Sink"), loaded.getComponentConverter().keySet());
        assertEquals(12, loaded.getComponentConverter().get("Heat Sink").getMinCritLevel());
    }

    @Test
    void contractWithoutAnEmployerIsRemoved() {
        MercHouse mercenaries = createMercenaries();
        campaign.mockPlayer("Natasha", mercenaries);

        mercenaries.toString();

        assertTrue(mercenaries.getOutstandingContracts().isEmpty(), "the player Hanse does not exist");
    }

    /** Creates a mercenary faction in which Natasha has a contract with Hanse, who is not yet a player. */
    private MercHouse createMercenaries() {
        MercHouse mercenaries = new MercHouse(3, "Mercenaries", "#FFFFFF", 4, 5, "MERC");
        addFaction(mercenaries);
        ContractInfo contract = new ContractInfo(100, 20, davion, "Natasha", ContractInfo.CONTRACT_LAND);
        SPlayer hanse = mock(SPlayer.class);
        when(hanse.getName()).thenReturn("Hanse");
        contract.setOfferingPlayer(hanse);
        contract.setEarnedAmount(30);
        SPlayer natasha = mock(SPlayer.class);
        when(natasha.getName()).thenReturn("Natasha");
        mercenaries.setContract(contract, natasha);
        return mercenaries;
    }

    private SHouse addFaction(SHouse house) {
        campaign.main().getData().addHouse(house);
        return house;
    }

    private SPlanet addPlanet(int id, SHouse owner, double x) {
        SPlanet planet = new SPlanet(id, "Planet " + id, new Influences(new HashMap<>(Map.of(owner.getId(), 100))),
              0, 0, x, 0);
        planet.setPosition(new Position(x, 0));
        campaign.main().getData().addPlanet(planet);
        planet.setOwner(null, owner, false);
        return planet;
    }

    private static SUnitFactory addFactory(SPlanet planet, String founder, int ticks) {
        SUnitFactory factory = new SUnitFactory("Works", planet, "Light", founder, ticks, 100, UnitFactory.BUILD_MEK,
              BuildTable.STANDARD, 0);
        planet.getUnitFactories().add(factory);
        return factory;
    }

    private static SUnit unit(int status) {
        SUnit unit = mock(SUnit.class);
        when(unit.getStatus()).thenReturn(status);
        return unit;
    }
}
