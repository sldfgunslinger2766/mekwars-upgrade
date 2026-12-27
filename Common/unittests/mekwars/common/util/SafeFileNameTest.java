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

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests that names from other computers cannot lead out of a folder. */
class SafeFileNameTest {
    @ParameterizedTest
    @ValueSource(strings = { "127.0.0.1.2347", "play.example.org.2347", "Legends of the Inner Sphere v1.0",
                             "federated suns", "Clan Smoke Jaguar", "K'tar's Server", "Köln (2)" })
    void keepsUsualNames(String name) {
        assertEquals(name, SafeFileName.of(name));
    }

    @ParameterizedTest
    @ValueSource(strings = { "../../data/x", "..\\..\\data\\x", "..", ".", "", " ", "/etc/passwd", "C:\\Windows\\x",
                             "C:x", "a/../../b", "x\u0000y", "a\r\nb", "...", "....//x" })
    void staysInTheFolder(String name) {
        Path folder = Path.of("folder").toAbsolutePath().normalize();
        Path file = folder.resolve(SafeFileName.of(name) + ".dat").normalize();
        assertEquals(folder, file.getParent());
        assertEquals(folder, folder.resolve(SafeFileName.of(name)).normalize().getParent());
    }

    @Test
    void replacesUnsafeCharacters() {
        assertEquals("MekWars_ Test_", SafeFileName.of("MekWars: Test?"));
        assertEquals("______x", SafeFileName.of("../..\\x"));
    }
}
