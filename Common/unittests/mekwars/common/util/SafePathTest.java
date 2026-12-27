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
package mekwars.common.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SafePathTest {
    @TempDir
    Path folder;

    @Test
    void confinesRelativeNamesToBaseDirectory() throws IOException {
        assertEquals(folder.resolve("sub/file.txt").normalize(),
              SafePath.resolveChild(folder, "sub/file.txt").normalize());
    }

    @Test
    void rejectsTraversal() {
        assertThrows(IOException.class, () -> SafePath.resolveChild(folder, "../file.txt"));
        assertThrows(IOException.class, () -> SafePath.resolveChild(folder, "/etc/passwd"));
    }

    @Test
    void rejectsPathsWithARootOfTheirOwn() {
        assumeTrue(File.separatorChar == '\\', "Only Windows has these");
        for (String name : new String[] { "C:file.txt", "\\file.txt", "\\\\server\\share\\file.txt", "..\\file.txt" }) {
            assertThrows(IOException.class, () -> SafePath.resolveChild(folder, name), name);
        }
    }

    @Test
    void rejectsNamesThatAreNoPath() {
        for (String name : new String[] { null, "", " ", "a\0b" }) {
            assertThrows(IOException.class, () -> SafePath.resolveChild(folder, name));
        }
    }
}
