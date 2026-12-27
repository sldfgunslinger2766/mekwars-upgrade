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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;

import megamek.common.TechConstants;
import megamek.common.equipment.AmmoType;
import mekwars.common.persistence.BinReader;
import mekwars.common.persistence.BinWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests factions: their supported units and sending them to the client. */
class HouseTest {
    @Test
    void factionIsTheSameAfterSendingIt() throws IOException {
        House house = new House(3);
        house.setName("Davion");
        house.setLogo("logo.png");
        house.setBaseGunner(3);
        house.setBasePilot(4);
        house.setHouseColor("#ff0000");
        house.setHousePlayerColors("00ff00");
        house.setAbbreviation("FS");
        house.setConquerable(false);
        house.setHouseUnitComponentMod(Unit.AERO, Unit.ASSAULT, 11);
        house.setHouseUnitPriceMod(Unit.MEK, Unit.LIGHT, -12);
        house.setHouseUnitFluMod(Unit.VEHICLE, Unit.HEAVY, 13);
        house.getBannedAmmo().add(AmmoType.Munitions.M_CLUSTER);
        house.setBasePilotSkill("DM", Unit.PROTOMEK);
        house.setTechLevel(TechConstants.T_CLAN_TW);
        house.setHouseDefectionFrom(true);
        house.setHouseDefectionTo(false);
        house.setUsedMekBayMultiplier(1.5f);
        SubFaction guards = new SubFaction("Guards", "2");
        guards.setConfig("CanBuyUsedLightAero", "false");
        guards.setConfig("MinELO", "1600");
        house.getSubFactionList().put("Guards", guards);

        StringWriter text = new StringWriter();
        house.binOut(new BinWriter(new PrintWriter(text, true)));
        House copy = new House(new BinReader(new StringReader(text.toString())));

        assertEquals(3, copy.getId());
        assertEquals("Davion", copy.getName());
        assertEquals("logo.png", copy.getLogo());
        assertEquals(3, copy.getBaseGunner());
        assertEquals(4, copy.getBasePilot());
        assertEquals("#ff0000", copy.getHouseColor());
        assertEquals("#00ff00", copy.getHousePlayerColor());
        assertEquals("FS", copy.getAbbreviation());
        assertFalse(copy.isConquerable());
        assertEquals(11, copy.getHouseUnitComponentMod(Unit.AERO, Unit.ASSAULT));
        assertEquals(-12, copy.getHouseUnitPriceMod(Unit.MEK, Unit.LIGHT));
        assertEquals(13, copy.getHouseUnitFluMod(Unit.VEHICLE, Unit.HEAVY));
        assertEquals(house.getBannedAmmo(), copy.getBannedAmmo());
        assertEquals("DM", copy.getBasePilotSkill(Unit.PROTOMEK));
        assertEquals(TechConstants.T_CLAN_TW, copy.getTechLevel());
        assertTrue(copy.getHouseDefectionFrom());
        assertFalse(copy.getHouseDefectionTo());
        assertEquals(1.5f, copy.getUsedMekBayMultiplier());
        SubFaction subFaction = copy.getSubFactionList().get("Guards");
        assertEquals("2", subFaction.getConfig("AccessLevel"));
        assertEquals("false", subFaction.getConfig("CanBuyUsedLightAero"));
        assertEquals("true", subFaction.getConfig("CanBuyNewLightAero"));
        assertEquals("1600", subFaction.getConfig("MinELO"));
    }

    @Test
    void supportedUnitsAreCounted() {
        House house = new House(1);
        house.addUnitSupported(" atlas.mtf ");
        house.addUnitSupported("atlas.mtf");
        house.addUnitSupported("  ");

        assertEquals(1, house.getSupportedUnits().size());
        house.removeUnitSupported("atlas.mtf");
        assertTrue(house.houseSupportsUnit("atlas.mtf"));
        house.removeUnitSupported("atlas.mtf");
        assertFalse(house.houseSupportsUnit("atlas.mtf"));
        house.removeUnitSupported("atlas.mtf");
        assertTrue(house.getSupportedUnits().isEmpty());
    }

    @ParameterizedTest(name = "{0} becomes {1}")
    @CsvSource({ "-1, 13", "-5, 13", "0, 0", "2, 2" })
    void techLevelBelowTheFirstMeansAll(int level, int expected) {
        House house = new House(1);
        house.setTechLevel(level);

        assertEquals(expected == 13 ? TechConstants.T_ALL : expected, house.getTechLevel());
    }
}
