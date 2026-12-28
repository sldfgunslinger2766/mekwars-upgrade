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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import mekwars.common.Influences;
import mekwars.common.Unit;
import mekwars.common.UnitFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests who owns a planet, its factories, and saving. */
class SPlanetTest {
    private TestCampaign campaign;
    private SHouse davion;
    private SHouse kurita;
    private SPlanet planet;

    @BeforeEach
    void createPlanet() {
        campaign = new TestCampaign().set("MinPlanetOwnerShip", 51).set("AllowSinglePlayerFactions", false);
        davion = new SHouse(1, "Davion", "#FFFF00", 4, 5, "FS");
        kurita = new SHouse(2, "Kurita", "#FF0000", 4, 5, "DC");
        campaign.main().getData().addHouse(davion);
        campaign.main().getData().addHouse(kurita);
        planet = new SPlanet(5, "Galtor", new Influences(new HashMap<>(Map.of(1, 60, 2, 40))), 0, 7, 1.5, -2.5);
        planet.setMinPlanetOwnerShip(-1);
        planet.setOwner(null, planet.checkOwner(), false);
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    @Test
    void ownerNeedsAMajority() {
        assertSame(davion, planet.getOwner());
        assertEquals(Map.of("Galtor", planet), davion.getPlanets());
        assertEquals(51, planet.getMinPlanetOwnerShip(), "from the campaign");

        planet.setMinPlanetOwnerShip(61);
        assertNull(planet.checkOwner());
    }

    @Test
    void conquestChangesTheOwner() {
        addFactory("Works", "Light", UnitFactory.BUILD_MEK);

        assertEquals(20, planet.doGainInfluence(kurita, davion, 20, false));

        assertSame(kurita, planet.getOwner());
        assertTrue(davion.getPlanets().isEmpty());
        assertTrue(kurita.getPlanets().containsKey("Galtor"));
        assertEquals(2, campaign.messages().size(), campaign.messages().toString());
        assertTrue(campaign.messages().stream().anyMatch(text -> text.startsWith("Davion!: HS|RF|0$")));
        assertTrue(campaign.messages().stream().anyMatch(text -> text.startsWith("Kurita!: HS|AF|0$")));
    }

    @Test
    void someFactionsConquerNothing() {
        kurita.setConquerable(false);

        assertEquals(0, planet.doGainInfluence(kurita, davion, 20, false));
        assertSame(davion, planet.getOwner());
        assertEquals(20, planet.doGainInfluence(kurita, davion, 20, true), "administrators can do it");
    }

    @Test
    void planetIsTheSameAfterSavingAndLoading() {
        SUnitFactory factory = addFactory("Works", "Heavy", UnitFactory.BUILD_MEK | UnitFactory.BUILD_VEHICLES);
        factory.setTicksUntilRefresh(12);
        factory.setAccessLevel(3);
        planet.setDescription("A desert");
        planet.setBaysProvided(8);
        planet.setHomeWorld(true);
        planet.setOriginalOwner("Davion");
        planet.setMinPlanetOwnerShip(55);

        SPlanet loaded = new SPlanet();
        loaded.fromString(planet.toString(), new Random(0), campaign.main().getData());

        assertEquals("Galtor", loaded.getName());
        assertEquals(5, loaded.getId());
        assertEquals(7, loaded.getCompProduction());
        assertEquals(1.5, loaded.getPosition().getX());
        assertEquals(-2.5, loaded.getPosition().getY());
        assertEquals(60, loaded.getInfluence().getInfluence(1));
        assertEquals(40, loaded.getInfluence().getInfluence(2));
        assertEquals("A desert", loaded.getDescription());
        assertEquals(8, loaded.getBaysProvided());
        assertEquals(55, loaded.getMinPlanetOwnerShip());
        assertTrue(loaded.isHomeWorld());
        assertEquals("Davion", loaded.getOriginalOwner());
        assertEquals(planet.getConquestPoints(), loaded.getConquestPoints());
        assertSame(davion, loaded.getOwner());
        SUnitFactory loadedFactory = loaded.getFactoriesByName("Works").getFirst();
        assertEquals(factory.toString(), loadedFactory.toString());
        assertEquals(12, loadedFactory.getTicksUntilRefresh());
        assertSame(loaded, loadedFactory.getPlanet());
    }

    @Test
    void bestFactoryBuildsTheHeaviestUnits() {
        assertNull(planet.getBestUnitFactory());
        assertNull(planet.getRandomUnitFactory());

        addFactory("Light", "Light", UnitFactory.BUILD_MEK);
        addFactory("Tanks", "Heavy", UnitFactory.BUILD_VEHICLES);
        SUnitFactory best = addFactory("Best", "Heavy", UnitFactory.BUILD_MEK);

        assertSame(best, planet.getBestUnitFactory());
        assertEquals(2, planet.getFactoriesOfWeightClass(Unit.HEAVY).size());
        assertTrue(planet.getFactoriesOfWeightClass(Unit.ASSAULT).isEmpty());
        assertTrue(planet.getFactoriesByName("None").isEmpty());
    }

    @Test
    void factoriesBecomeReadyWithTime() {
        SUnitFactory both = addFactory("Both", "Light", UnitFactory.BUILD_MEK | UnitFactory.BUILD_VEHICLES);
        SUnitFactory one = addFactory("One", "Light", UnitFactory.BUILD_MEK);
        both.setTicksUntilRefresh(30);
        one.setTicksUntilRefresh(5);

        String updates = planet.tick(10);

        assertEquals(10, both.getTicksUntilRefresh(), "10 for each type");
        assertEquals(0, one.getTicksUntilRefresh());
        assertEquals(2, updates.split("CF\\|", -1).length - 1, updates);
        one.addRefresh(4, true);
        assertTrue(campaign.messages().getLast().startsWith("Davion!: HS|CF|0$"), campaign.messages().toString());
        assertEquals("", one.addRefresh(0, true), "nothing has changed");
    }

    @Test
    void founderOfTheFactorySetsThePrice() {
        SUnitFactory factory = addFactory("Works", "Heavy", UnitFactory.BUILD_MEK);
        factory.setFounder("Kurita");
        kurita.setHouseUnitPriceMod(Unit.MEK, Unit.HEAVY, 7);

        assertEquals(67, factory.getPriceForUnit(Unit.HEAVY, Unit.MEK));
        assertEquals(40, factory.getInfluenceForUnit(Unit.HEAVY, Unit.MEK));
        assertEquals(45000, factory.getPPCost(Unit.HEAVY, Unit.MEK));
        assertTrue(factory.getIcons().contains("/hm.gif"));
        factory.setFounder("Nobody");
        assertEquals(-1, factory.getPriceForUnit(Unit.HEAVY, Unit.MEK));
    }

    @Test
    void statusNamesFactoriesAndInfluence() {
        addFactory("Works", "Heavy", UnitFactory.BUILD_MEK);

        String status = planet.getSmallStatus(false);

        assertTrue(status.startsWith("Galtor [Heavy,Davion,"), status);
        assertTrue(status.contains("Davion(60cp)"), status);
        assertTrue(planet.getSmallStatus(true).contains("#FFFF00"));
        assertFalse(planet.isNullOwner());
    }

    // The next test shows an error in the program. It expects the right behavior and is to be enabled with the fix.

    @Test
    void lockedFactoryKeepsItsRefreshTime() {
        SUnitFactory factory = addFactory("Works", "Heavy", UnitFactory.BUILD_MEK);
        factory.setTicksUntilRefresh(12);
        factory.setLock(true);

        SUnitFactory loaded = new SUnitFactory();
        loaded.fromString(factory.toString(), planet, new Random(0));
        assertTrue(loaded.isLocked());
        loaded.setLock(false);

        assertEquals(12, loaded.getTicksUntilRefresh());
    }

    @Test
    void refreshTimeOfOldSavesIsRepaired() {
        SUnitFactory factory = addFactory("Works", "Heavy", UnitFactory.BUILD_MEK);
        factory.setTicksUntilRefresh(Integer.MAX_VALUE);

        SUnitFactory unlocked = new SUnitFactory();
        unlocked.fromString(factory.toString(), planet, new Random(0));
        assertEquals(0, unlocked.getTicksUntilRefresh());

        factory.setLock(true);
        SUnitFactory locked = new SUnitFactory();
        locked.fromString(factory.toString(), planet, new Random(0));
        assertEquals(Integer.MAX_VALUE, locked.getTicksUntilRefresh(), "a locked factory is never ready");
        locked.setLock(false);
        assertEquals(9999, locked.getTicksUntilRefresh());
    }

    private SUnitFactory addFactory(String name, String size, int type) {
        SUnitFactory factory = new SUnitFactory(name, planet, size, "Davion", 0, 100, type, BuildTable.STANDARD, 0);
        factory.setID("id-" + name);
        planet.getUnitFactories().add(factory);
        return factory;
    }
}
