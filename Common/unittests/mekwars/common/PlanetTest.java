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

package mekwars.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import mekwars.common.persistence.BinReader;
import mekwars.common.persistence.BinWriter;
import mekwars.common.util.Position;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests planets: owner, conquest points, and sending them to the client. */
class PlanetTest {
    private CampaignFixture campaign;
    private Planet planet;

    @BeforeEach
    void createPlanet() {
        campaign = new CampaignFixture();
        campaign.house(-1, "None");
        campaign.house(0, "Davion");
        planet = new Planet(7, "New Avalon", new Position(3, 4), new Influences(new HashMap<>(Map.of(0, 60))));
    }

    @AfterEach
    void restore() {
        campaign.close();
    }

    @Test
    void theOwnerFollowsTheInfluence() {
        assertTrue(planet.isOwner(0));
        assertFalse(planet.isOwner(1));

        planet.setInfluence(new Influences());
        assertNull(planet.getPlanetOwner());
        assertFalse(planet.isOwner(0));
    }

    @Test
    void unusedConquestPointsAreNeutral() {
        planet.setConquestPoints(100);
        planet.updateInfluences();

        assertEquals(40, planet.getInfluence().getInfluence(-1));
        assertEquals(60, planet.getInfluence().getInfluence(0));
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, -10 })
    void conquestPointsAreAtLeastOne(int points) {
        planet.setConquestPoints(points);

        assertEquals(1, planet.getConquestPoints());
    }

    @Test
    void planetIsTheSameAfterSendingIt() throws IOException {
        UnitFactory factory = new UnitFactory();
        factory.setName("Achernar");
        factory.setSize("Heavy");
        factory.setFounder("Davion");
        factory.setBuildTableFolder("rare");
        factory.setID("f1");
        planet.getUnitFactories().add(factory);
        planet.setDescription("Capital");
        planet.setBaysProvided(3);
        planet.setConquerable(false);
        planet.setCompProduction(5);
        planet.setMinPlanetOwnerShip(30);
        planet.setHomeWorld(true);
        planet.setOriginalOwner("Davion");
        planet.setConquestPoints(200);
        planet.setPlanetFlags(new TreeMap<>(Map.of(Planet.CONNECTOR_FLAG, Planet.CONNECTOR_FLAG_NAME)));

        StringWriter text = new StringWriter();
        planet.binOut(new BinWriter(new PrintWriter(text, true)));
        Planet copy = new Planet();
        copy.binIn(new BinReader(new StringReader(text.toString())), campaign.data());

        assertEquals(7, copy.getId());
        assertEquals("New Avalon", copy.getName());
        assertEquals(3.0, copy.getPosition().x);
        assertEquals(4.0, copy.getPosition().y);
        assertEquals("Capital", copy.getDescription());
        assertEquals(3, copy.getBaysProvided());
        assertFalse(copy.isConquerable());
        assertEquals(5, copy.getCompProduction());
        assertEquals(30, copy.getMinPlanetOwnerShip());
        assertTrue(copy.isHomeWorld());
        assertEquals("Davion", copy.getOriginalOwner());
        assertEquals(200, copy.getConquestPoints());
        assertTrue(copy.isConnector());
        assertEquals(60, copy.getInfluence().getInfluence(0));
        assertEquals("Achernar", copy.getUnitFactories().getFirst().getName());
        assertEquals(planet.getUnitFactories().getFirst().getBuildTableFolder(),
              copy.getUnitFactories().getFirst().getBuildTableFolder());
    }

    @Test
    void descriptionNamesIndustryAndOwners() {
        planet.setCompProduction(5);

        String description = planet.getLongDescription(true).toString();

        assertTrue(description.contains("Planet: <b>New Avalon</b>"), description);
        assertTrue(description.contains("5 Light years"), description);
        assertTrue(description.contains("export of 5 parts"), description);
        assertTrue(description.contains("Davion</font> (60)"), description);
        assertFalse(planet.getAdvanceDescription(0).toString().contains("(ID: 7)"));
        assertTrue(planet.getAdvanceDescription(100).toString().contains("(ID: 7)"));
    }
}
