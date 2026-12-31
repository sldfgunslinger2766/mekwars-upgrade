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

package mekwars.common.util.unitdamage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import java.io.File;

import megamek.common.CriticalSlot;
import megamek.common.battleArmor.BattleArmor;
import megamek.common.equipment.EquipmentType;
import megamek.common.loaders.MekFileParser;
import megamek.common.units.Entity;
import megamek.common.units.Infantry;
import megamek.common.units.Mek;
import megamek.common.units.Tank;
import mekwars.common.util.UnitUtils;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Tests that the damage of a unit, sent as text, gives the same damage on a new unit. */
class UnitDamageHandlerTest {
    private static final File ATLAS_FILE = new File("data/mekfiles/meks/3039u/Atlas AS7-D.mtf");

    @BeforeAll
    static void initializeEquipment() {
        EquipmentType.initializeTypes();
    }

    @Test
    void damageOfAMekIsTheSameAfterSending() throws Exception {
        Entity damaged = atlas();
        damaged.setArmor(2, Mek.LOC_HEAD);
        damaged.setArmor(0, Mek.LOC_LEFT_ARM);
        damaged.setArmor(3, Mek.LOC_CENTER_TORSO, true);
        damaged.setArmor(4, Mek.LOC_LEFT_TORSO, true);
        damaged.setArmor(5, Mek.LOC_RIGHT_TORSO, true);
        damaged.setInternal(1, Mek.LOC_LEFT_ARM);
        damaged.getCritical(Mek.LOC_HEAD, 0).setDestroyed(true);
        damaged.getAmmo().get(1).setShotsLeft(3);
        MekDamageHandler handler = new MekDamageHandler();
        String report = handler.buildDamageString(damaged, true);

        Entity copy = atlas();
        handler.applyDamageString(copy, report, false);

        assertEquals(report, handler.buildDamageString(copy, true));
        assertEquals(2, copy.getArmor(Mek.LOC_HEAD));
        assertEquals(0, copy.getArmor(Mek.LOC_LEFT_ARM));
        assertEquals(3, copy.getArmor(Mek.LOC_CENTER_TORSO, true));
        assertEquals(4, copy.getArmor(Mek.LOC_LEFT_TORSO, true));
        assertEquals(5, copy.getArmor(Mek.LOC_RIGHT_TORSO, true));
        assertEquals(1, copy.getInternal(Mek.LOC_LEFT_ARM));
        assertTrue(copy.getCritical(Mek.LOC_HEAD, 0).isDestroyed());
        assertEquals(3, copy.getAmmo().get(1).getUsableShotsLeft());
    }

    /** The slots of systems, such as the shoulder, have no equipment, and stand in the same locations. */
    @Test
    void aHitOnAnyEquipmentKeepsTheReport() throws Exception {
        MekDamageHandler handler = new MekDamageHandler();
        int hits = 0;
        for (int location = 0; location < Mek.LOC_LEFT_LEG + 1; location++) {
            for (int slot = 0; slot < atlas().getNumberOfCriticalSlots(location); slot++) {
                Entity damaged = atlas();
                CriticalSlot hit = damaged.getCritical(location, slot);
                if ((hit == null) || (hit.getMount() == null)) {
                    continue;
                }
                hits++;
                damaged.setArmor(1, Mek.LOC_CENTER_TORSO);
                hit.setDestroyed(true);
                String place = "slot " + slot + " of " + damaged.getLocationAbbr(location);

                String report = handler.buildDamageString(damaged, true);

                assertTrue(report.contains("-" + location + "%" + slot + "%^%"), place + ": " + report);
                Entity copy = atlas();
                handler.applyDamageString(copy, report, false);
                assertEquals(1, copy.getArmor(Mek.LOC_CENTER_TORSO), place);
                assertTrue(copy.getCritical(location, slot).isDamaged(), place);
                assertEquals(1, UnitUtils.getNumberOfDamagedCrits(copy, slot, location, false), place);
            }
        }
        assertTrue(hits > 0);
    }

    @Test
    void aLostArmKeepsTheReport() throws Exception {
        Entity damaged = atlas();
        damaged.destroyLocation(Mek.LOC_LEFT_ARM);
        MekDamageHandler handler = new MekDamageHandler();

        String report = handler.buildDamageString(damaged, true);

        Entity copy = atlas();
        handler.applyDamageString(copy, report, false);
        assertTrue(copy.getInternal(Mek.LOC_LEFT_ARM) <= 0, report);
    }

    @Test
    void anUndamagedMekHasEmptyParts() throws Exception {
        assertEquals("%%-%%-%%-%%-", new MekDamageHandler().buildDamageString(atlas(), false));
    }

    @Test
    void damageOfAVehicleIsTheSameAfterSending() {
        Tank damaged = tank();
        damaged.setArmor(4, Tank.LOC_FRONT);
        damaged.setInternal(2, Tank.LOC_REAR);
        VehicleDamageHandler handler = new VehicleDamageHandler();
        String report = handler.buildDamageString(damaged, false);

        Tank copy = tank();
        handler.applyDamageString(copy, report, false);

        assertEquals(4, copy.getArmor(Tank.LOC_FRONT));
        assertEquals(2, copy.getInternal(Tank.LOC_REAR));
        assertEquals(report, handler.buildDamageString(copy, false));
    }

    @Test
    void eachKindOfUnitHasItsHandler() throws Exception {
        assertInstanceOf(MekDamageHandler.class, UnitDamageHandlerFactory.getHandler(atlas()));
        assertInstanceOf(VehicleDamageHandler.class, UnitDamageHandlerFactory.getHandler(mock(Tank.class)));
        assertInstanceOf(BattleArmorDamageHandler.class,
              UnitDamageHandlerFactory.getHandler(mock(BattleArmor.class)));
        assertInstanceOf(InfantryDamageHandler.class, UnitDamageHandlerFactory.getHandler(mock(Infantry.class)));
    }

    private Entity atlas() throws Exception {
        return new MekFileParser(ATLAS_FILE).getEntity();
    }

    private Tank tank() {
        Tank tank = new Tank();
        for (int location = Tank.LOC_FRONT; location <= Tank.LOC_REAR; location++) {
            tank.initializeArmor(10, location);
            tank.initializeInternal(5, location);
        }
        return tank;
    }
}
