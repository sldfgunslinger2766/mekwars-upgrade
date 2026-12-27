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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;

import mekwars.common.campaign.operations.Operation;
import mekwars.common.persistence.BinReader;
import mekwars.common.persistence.BinWriter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests what factories build, their waiting time, and sending them to the client. */
class UnitFactoryTest {
    private final UnitFactory factory = new UnitFactory();

    @ParameterizedTest(name = "type {0} builds {1}")
    @CsvSource({ "0, MVIPBA", "1, M", "2, V", "3, MV", "4, I", "8, P", "16, B", "31, MVIPB", "33, A", "-1, M",
                 "34, M" })
    void typeSaysWhatIsBuilt(int type, String units) {
        factory.setType(type);

        assertEquals(units, factory.getTypeString());
    }

    @ParameterizedTest(name = "{0}: weight {1}")
    @CsvSource({ "Light, 0", "medium, 1", "HEAVY, 2", "Assault, 3", "Huge, 0" })
    void sizeIsTheWeightClass(String size, int weight) {
        factory.setSize(size);

        assertEquals(weight, factory.getWeightclass());
    }

    @Test
    void lockedFactoryNeverRefreshes() {
        factory.setTicksUntilRefresh(-4);
        assertEquals(0, factory.getTicksUntilRefresh());

        factory.setLock(true);
        assertEquals(Integer.MAX_VALUE, factory.getTicksUntilRefresh());
    }

    @ParameterizedTest(name = "folder {0} is {1}")
    @CsvSource({ "rare, rare", "standard/rare, rare", "standard, ''", "0, ''" })
    void buildTableFolderIsBelowStandard(String folder, String below) {
        factory.setBuildTableFolder("");
        factory.setBuildTableFolder(folder);

        String expected = below.isEmpty() ? "standard" : "standard" + File.separatorChar + below;
        assertEquals(expected, factory.getBuildTableFolder());
    }

    @Test
    void onlyWhatTheOperationCapturesCanBeRaided() {
        Operation operation = mock(Operation.class);
        factory.setType(UnitFactory.BUILD_MEK_AND_VEHICLES);
        assertFalse(factory.canBeRaided(Unit.MEK, operation));

        when(operation.getBooleanValue("ForceProduceAndCaptureMeks")).thenReturn(true);
        assertTrue(factory.canBeRaided(Unit.MEK, operation));
        assertFalse(factory.canBeRaided(Unit.VEHICLE, operation));
        assertFalse(factory.canBeRaided(Unit.AERO, operation));
    }

    @Test
    void factoryIsTheSameAfterSendingIt() throws IOException {
        factory.setName("Achernar");
        factory.setSize("Heavy");
        factory.setFounder("Davion");
        factory.setTicksUntilRefresh(12);
        factory.setRefreshSpeed(50);
        factory.setType(UnitFactory.BUILD_AERO);
        factory.setLock(true);
        factory.setAccessLevel(2);
        factory.setBuildTableFolder("rare");
        factory.setID("f1");

        StringWriter first = write(factory);
        UnitFactory copy = new UnitFactory();
        copy.binIn(new BinReader(new StringReader(first.toString())));

        assertEquals(first.toString(), write(copy).toString());
        assertEquals("Achernar", copy.getName());
        assertEquals(50, copy.getRefreshSpeed());
        assertTrue(copy.isLocked());
    }

    private StringWriter write(UnitFactory source) {
        StringWriter text = new StringWriter();
        source.binOut(new BinWriter(new PrintWriter(text, true)));
        return text;
    }
}
