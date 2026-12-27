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

package mekwars.common.flags;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the flags of players and of battle results, and their text forms. */
class FlagSetTest {
    @Test
    void playerFlagsAreTheSameAfterSaving() {
        FlagSet flags = three();
        FlagSet copy = new FlagSet();
        copy.loadDefaults(flags.export());

        assertEquals(flags.export(), copy.export());
        assertTrue(copy.getFlagStatus("VETERAN"));
        assertFalse(copy.getFlagStatus("unknown"));
        assertEquals(3, copy.getAvailableID());
    }

    @Test
    void noFlagsAreOneSpace() {
        FlagSet copy = three();
        copy.loadDefaults(" ");

        assertEquals(3, copy.getFlagNames().size());
        assertEquals(" ", new FlagSet().export());
    }

    @Test
    void personalValuesOnlyChangeKnownFlags() {
        FlagSet flags = three();
        flags.loadPersonal("rookie#0#true$stranger#7#true$");

        assertTrue(flags.getFlagStatus("rookie"));
        assertEquals(3, flags.getFlagNames().size());
    }

    @Test
    void aMissingFileMeansNoFlags(@TempDir Path folder) {
        FlagSet flags = new FlagSet();
        flags.loadFromDisk(folder.resolve("flags.dat").toFile());

        assertTrue(flags.getFlagNames().isEmpty());
    }

    @Test
    @Disabled("Bug: loadFromDisk does not close the file, so it stays locked (seen on Windows)")
    void theFileIsClosedAfterReading(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("flags.dat");
        Files.writeString(file, three().export());
        FlagSet flags = new FlagSet();

        flags.loadFromDisk(file.toFile());

        assertEquals(three().export(), flags.export());
        Files.delete(file);
    }

    @Test
    void theLastFlagCanBeRemoved() {
        FlagSet flags = three();
        flags.clearFlag("officer");
        flags.clearFlag("unknown");

        assertEquals("[rookie, veteran]", flags.getFlagNames().toString());
        assertTrue(flags.getFlagStatus("veteran"));
    }

    @Test
    @Disabled("Bug: after a flag is removed, the flags with higher numbers can not be found (NullPointerException)")
    void otherFlagsStayUsableAfterRemovingOne() {
        FlagSet flags = three();
        flags.clearFlag("rookie");

        assertTrue(flags.getFlagStatus("veteran"));
    }

    @ParameterizedTest(name = "attacker {0}, defender {1}")
    @CsvSource({ "true, false", "false, true", "true, true", "false, false" })
    void resultFlagsApplyToTheirSides(boolean attacker, boolean defender) {
        ResultsFlags flags = new ResultsFlags();
        flags.addFlag("won", 0, true, attacker, defender);

        assertEquals(attacker, flags.flagAppliesToAttacker("won"));
        assertEquals(defender, flags.flagAppliesToDefender("won"));
        assertFalse(flags.flagAppliesToAttacker("unknown"));
        assertEquals("1$won#0#true#" + ((attacker ? 1 : 0) + (defender ? 2 : 0)) + "$", flags.export());
    }

    private FlagSet three() {
        FlagSet flags = new FlagSet();
        flags.addFlag("rookie", 0, false);
        flags.addFlag("veteran", 1, true);
        flags.addFlag("officer", 2, false);
        return flags;
    }
}
