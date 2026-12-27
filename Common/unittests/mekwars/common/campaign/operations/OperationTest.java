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

package mekwars.common.campaign.operations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import mekwars.common.util.MMNetXStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the values of operations: defaults, wrong values, and sending them as XML. */
class OperationTest {
    private final Properties values = new Properties();
    private final Operation operation = new Operation("Raid", new DefaultOperation(), values);

    @Test
    void ownValuesReplaceTheDefaults() {
        assertEquals("30", operation.getValue("OperationRange"));
        values.setProperty("OperationRange", "90");

        assertEquals(90, operation.getIntValue("OperationRange"));
        assertNull(operation.getValue("NoSuchValue", false));
    }

    @Test
    void wrongValuesGiveFallbacks() {
        values.setProperty("OperationRange", "far");

        assertEquals(-1, operation.getIntValue("OperationRange"));
        assertEquals(-1.0, operation.getDoubleValue("OperationRange"));
        assertEquals(1.0f, operation.getFloatValue("OperationRange"));
        assertFalse(operation.getBooleanValue("OperationRange"));
        values.setProperty("DebugOp", "TRUE");
        assertTrue(operation.getBooleanValue("DebugOp"));
    }

    @Test
    void addingAModifierAllowsModifiers() {
        assertEquals(0, operation.getModsIndicator());

        operation.addModifyingOperation(new ModifyingOperation("Night", new Properties()));

        assertEquals(Operation.MODS_ACCEPTED, operation.getModsIndicator());
    }

    @Test
    void valuesAreTheSameAfterSendingThem() {
        values.setProperty("OperationColor", "#ff0000");
        values.setProperty("Text", "a|b <c> & d\nsecond line");

        assertEquals(values, new MMNetXStream().fromXML(operation.getXmlString()));
    }

    @Test
    void valuesAreTheSameAfterWritingAFile(@TempDir Path folder) throws IOException {
        values.setProperty("OperationRange", "45");

        operation.writeToXmlFile(folder.resolve("xml").toString(), "Raid.xml");

        try (Reader reader = Files.newBufferedReader(folder.resolve("xml/Raid.xml"))) {
            assertEquals(values, new MMNetXStream().fromXML(reader));
        }
    }
}
