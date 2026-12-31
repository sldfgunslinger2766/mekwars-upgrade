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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.Vector;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import mekwars.common.CampaignData;
import mekwars.common.Influences;
import mekwars.common.Planet;
import mekwars.server.campaign.mercenaries.ContractInfo;
import mekwars.server.campaign.mercenaries.MercHouse;
import mekwars.server.campaign.saves.SaveGroup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests how the single player faction "Test Legion" of Natasha begins and ends. */
class SinglePlayerFactionsTest {
    private static final String NAME = "Test Legion";
    /** One for each of the 6 types and 4 weight classes, and 2 more for light Meks */
    private static final int FACTORIES = 26;
    private static final Path TABLES = Path.of("data", "buildtables");
    private static final Path OTHER_PLAYER = Path.of("campaign", "players", "spftestplayer.dat");

    private static final Path FACTION_FILE = Path.of("campaign", "factions", "test legion.dat");
    private static final Path MERCENARY_FILE = Path.of("campaign", "factions", "test mercenaries.dat");
    private static final Path PLANET_FILE = Path.of("campaign", "planets", "test legion prime.dat");

    private final Vector<ContractInfo> offers = new Vector<>();
    private TestCampaign campaign;
    private CampaignData data;
    private SHouse none;
    private SHouse davion;

    @BeforeEach
    void createCampaign() throws IOException {
        Files.createDirectories(TABLES.resolve(BuildTable.STANDARD));
        Files.createDirectories(TABLES.resolve(BuildTable.REWARD));
        Files.createDirectories(OTHER_PLAYER.getParent());
        Files.createDirectories(FACTION_FILE.getParent());
        Files.createDirectories(PLANET_FILE.getParent());
        campaign = new TestCampaign().set("AllowSinglePlayerFactions", true).set("MinPlanetOwnerShip", 51)
                         .set("StartingLightMekFactory", 3).set("StartingPlanetBays", 20)
                         .set("MaxFactionName", 20).set("MaxFactionShortName", 5);
        CampaignMain main = campaign.main();
        data = main.getData();
        doReturn(offers).when(main).getUnresolvedContracts();
        doNothing().when(main).saveTopUnitID();
        doAnswer(call -> data.getHouse(call.getArgument(0))).when(main).getHouseById(anyInt());
        doAnswer(call -> {
            data.addPlanet(call.getArgument(0));
            return null;
        }).when(main).addPlanet(any());
        doAnswer(call -> {
            data.addHouse(call.getArgument(0));
            return null;
        }).when(main).addHouse(any());
        doAnswer(call -> data.getAllHouses().stream().filter(MercHouse.class::isInstance).map(MercHouse.class::cast)
                               .collect(Collectors.toCollection(Vector::new))).when(main).getMercHouses();
        doAnswer(call -> data.getHouseByName(call.getArgument(0))).when(main)
              .getHouseFromPartialString(anyString(), any());
        doAnswer(call -> data.getHouseByName(call.getArgument(0))).when(main).getHouseFromPartialString(anyString());
        none = new MercHouse();
        none.createNoneHouse();
        data.addHouse(none);
        davion = new SHouse(1, "Davion", "#FFFF00", 4, 5, "FS");
        data.addHouse(davion);
        addPlanet("New Avalon", Map.of(1, 100), 0, 0);
    }

    @AfterEach
    void removeFiles() throws IOException {
        campaign.close();
        Files.deleteIfExists(OTHER_PLAYER);
        for (Path file : List.of(FACTION_FILE, MERCENARY_FILE, PLANET_FILE, Path.of("campaign", "topserverid.dat"))) {
            Files.deleteIfExists(file);
            Files.deleteIfExists(Path.of(file.toString().replace(".dat", ".bak")));
        }
        for (String folder : List.of(BuildTable.STANDARD, BuildTable.REWARD)) {
            try (Stream<Path> tables = Files.list(TABLES.resolve(folder))) {
                for (Path table : tables.filter(file -> file.getFileName().toString().startsWith(NAME)).toList()) {
                    Files.delete(table);
                }
            }
        }
    }

    private SPlanet addPlanet(String name, Map<Integer, Integer> influences, double x, double y) {
        SPlanet planet = new SPlanet(data.getUnusedPlanetID(), name, new Influences(new HashMap<>(influences)), 0, 0,
              x, y);
        planet.setOriginalOwner("None");
        data.addPlanet(planet);
        planet.setOwner(null, planet.checkOwner(), false);
        return planet;
    }

    private static SPlanet getOnlyPlanet(SHouse faction) {
        assertEquals(1, faction.getPlanets().size());
        return faction.getPlanets().values().iterator().next();
    }

    @Test
    void ownerCanLeaveAndNobodyCanJoin() {
        SHouse faction = SinglePlayerFactions.found(NAME, "TL");

        assertTrue(faction.isSinglePlayerFaction());
        assertTrue(faction.getHouseDefectionFrom());
        assertFalse(faction.getHouseDefectionTo());
        assertNull(SinglePlayerFactions.found(NAME, "XX"), "the name is taken");
    }

    @Test
    void markIsSaved() {
        SHouse faction = SinglePlayerFactions.found(NAME, "TL");
        SHouse loaded = new SHouse(50);
        loaded.fromString(faction.toString(), new Random(0));
        SHouse other = new SHouse(51);
        other.fromString(davion.toString(), new Random(0));

        assertTrue(loaded.isSinglePlayerFaction());
        assertEquals(NAME, loaded.getName());
        assertEquals(faction.getId(), loaded.getId());
        assertEquals(faction.toString(), loaded.toString());
        assertFalse(other.isSinglePlayerFaction());
    }

    @Test
    void freePlanetIsUsedFirst() throws IOException {
        SPlanet connector = addPlanet("Empty Star", Map.of(-1, 100), 50, 50);
        connector.setPlanetFlags(new TreeMap<>(Map.of(Planet.CONNECTOR_FLAG, "")));
        SPlanet free = addPlanet("Outreach", Map.of(-1, 100), 90, 90);

        SHouse faction = SinglePlayerFactions.found(NAME, "TL");

        assertSame(free, getOnlyPlanet(faction));
        assertSame(faction, free.getOwner());
        assertEquals(FACTORIES, free.getUnitFactories().size());
        assertEquals(3, data.getAllPlanets().size());
        Path table = TABLES.resolve(BuildTable.STANDARD).resolve(NAME + "_Light.txt");
        assertTrue(Files.readString(table).contains("Common"));
    }

    @Test
    void planetIsCreatedIfNoneIsFree() {
        SHouse faction = SinglePlayerFactions.found(NAME, "TL");

        SPlanet planet = getOnlyPlanet(faction);
        assertEquals("Test Legion Prime", planet.getName());
        assertSame(planet, data.getPlanetByName("Test Legion Prime"));
        assertEquals(2, data.getAllPlanets().size());
        assertEquals("None", planet.getOriginalOwner());
        assertEquals(FACTORIES, planet.getUnitFactories().size());
        assertEquals(20, faction.getBaysProvided());
        Planet neighbor = data.getPlanetByName("New Avalon");
        assertEquals(10, Math.sqrt(planet.getPosition().distanceSq(neighbor.getPosition())), 0.1);
        assertSame(davion, ((SPlanet) neighbor).getOwner());

        SPlanet loaded = new SPlanet();
        loaded.fromString(planet.toString(), new Random(0), data);
        assertSame(faction, loaded.getOwner());
        assertEquals(FACTORIES, loaded.getUnitFactories().size());
    }

    @Test
    void createdPlanetsKeepTheirDistanceAndHaveOwnNames() {
        addPlanet("Test Legion Prime", Map.of(1, 100), 10, 0);

        SPlanet planet = getOnlyPlanet(SinglePlayerFactions.found(NAME, "TL"));

        assertEquals("Test Legion Prime 2", planet.getName());
        for (Planet other : data.getAllPlanets()) {
            if (other != planet) {
                assertTrue(planet.getPosition().distanceSq(other.getPosition()) > 98, other.getName());
            }
        }
    }

    @Test
    void onlyServersForSinglePlayerFactionsGivePlanets() {
        campaign.set("AllowSinglePlayerFactions", false);

        SHouse faction = SinglePlayerFactions.found(NAME, "TL");

        assertTrue(faction.getPlanets().isEmpty());
        assertEquals(1, data.getAllPlanets().size());
    }

    @Test
    void namesAreCheckedAndCutOff() {
        assertTrue(SinglePlayerFactions.isNameAllowed("Wolf-Spiders (3rd)"));
        for (String name : List.of("A|B", "../Davion", "A#B", "<b>Bold", "common", "")) {
            assertFalse(SinglePlayerFactions.isNameAllowed(name), name);
        }
        campaign.set("MaxFactionName", 11);

        assertEquals(NAME, SinglePlayerFactions.found("Test Legion of Doom", "TESTLEGION").getName());
        assertEquals("TESTL", ((SHouse) data.getHouseByName(NAME)).getAbbreviation());
    }

    @Test
    void factionIsDissolvedWithItsLastPlayer() {
        SHouse faction = SinglePlayerFactions.found(NAME, "TL");
        SPlanet planet = getOnlyPlanet(faction);
        SPlanet shared = addPlanet("Galtor", Map.of(1, 70, faction.getId(), 30), 200, 200);
        MercHouse mercenaries = new MercHouse(7, "Mercenaries", "#000000", 4, 5, "ME");
        data.addHouse(mercenaries);
        SPlayer mercenary = campaign.mockPlayer("Jaime", mercenaries);
        SPlayer owner = campaign.mockPlayer("Natasha", faction);
        ContractInfo contract = new ContractInfo(60, 100, faction, "Jaime", ContractInfo.CONTRACT_EXP);
        contract.setOfferingPlayer(owner);
        mercenaries.setContract(contract, mercenary);
        offers.add(contract);

        assertTrue(SinglePlayerFactions.dissolveIfEmpty(faction, "Natasha"));

        assertNull(data.getHouseByName(NAME));
        assertEquals(1000, planet.getInfluence().getInfluence(-1));
        assertTrue(planet.isNullOwner());
        assertSame(none, planet.getOwner());
        assertTrue(planet.getUnitFactories().isEmpty(), "all factories are gone");
        assertEquals(30, shared.getInfluence().getInfluence(-1));
        assertEquals(0, shared.getInfluence().getInfluence(faction.getId()));
        assertSame(davion, shared.getOwner());
        assertSame(mercenaries, mercenaries.getHouseFightingFor(mercenary));
        assertTrue(offers.isEmpty());
        assertTrue(campaign.messages().contains("*: PL|RPF|" + faction.getId()));

        SHouse next = SinglePlayerFactions.found("Test Legion Two", "TT");
        assertSame(planet, getOnlyPlanet(next), "the planet is free again");
    }

    @Test
    void otherFactionsAreNeverDissolved() {
        assertFalse(SinglePlayerFactions.dissolveIfEmpty(davion, "Hanse"));
        assertSame(davion, data.getHouseByName("Davion"));
    }

    @Test
    void factionWithAnotherPlayerStays() throws IOException {
        SHouse faction = SinglePlayerFactions.found(NAME, "TL");
        Files.writeString(OTHER_PLAYER, "CP~SpfTestPlayer~0~0~0~0~" + NAME + "~1~\n");

        assertFalse(SinglePlayerFactions.dissolveIfEmpty(faction, "Natasha"));
        assertNotNull(data.getHouseByName(NAME));
        assertTrue(SinglePlayerFactions.dissolveIfEmpty(faction, "SpfTestPlayer"));
    }

    @Test
    void factionIsSavedTogetherWithItsPlanet() throws IOException {
        SHouse faction;
        try (SaveGroup command = SaveGroup.begin()) {
            faction = SinglePlayerFactions.found(NAME, "TL");
            faction.addLeader("Natasha");
            assertFalse(Files.exists(FACTION_FILE), "saved with the rest of the command");
        }

        assertEquals(faction.toString(), Files.readString(FACTION_FILE).strip());
        SPlanet planet = getOnlyPlanet(faction);
        assertEquals(planet.toString(), Files.readString(PLANET_FILE).strip());

        try (SaveGroup command = SaveGroup.begin()) {
            assertTrue(SinglePlayerFactions.dissolveIfEmpty(faction, "Natasha"));
        }

        assertFalse(Files.exists(FACTION_FILE), "the faction does not come back after a restart");
        assertTrue(planet.getUnitFactories().isEmpty());
        assertEquals(planet.toString(), Files.readString(PLANET_FILE).strip());
    }

    @Test
    void contractIsSavedTogetherWithItsPayment() throws IOException {
        MercHouse mercenaries = new MercHouse(7, "Test Mercenaries", "#000000", 4, 5, "ME");
        data.addHouse(mercenaries);
        SPlayer mercenary = campaign.mockPlayer("Jaime", mercenaries);
        ContractInfo contract = new ContractInfo(60, 100, davion, "Jaime", ContractInfo.CONTRACT_EXP);
        contract.setOfferingPlayer(campaign.mockPlayer("Hanse", davion));

        try (SaveGroup command = SaveGroup.begin()) {
            mercenaries.setContract(contract, mercenary);
        }
        assertTrue(Files.readString(MERCENARY_FILE).contains(contract.toString()));

        try (SaveGroup command = SaveGroup.begin()) {
            mercenaries.endContractWithRefund(mercenary);
        }
        assertFalse(Files.readString(MERCENARY_FILE).contains(contract.toString()), "or it could be paid back again");
    }
}
