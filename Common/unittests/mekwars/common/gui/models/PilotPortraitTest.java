/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.common.gui.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests which portrait a pilot gets, and that names cannot change the tooltip of a unit. */
class PilotPortraitTest {
    @TempDir
    private Path portraits;

    @Test
    void picturesOfAllSubfoldersAreFoundInAFixedOrder() throws IOException {
        Path male = addPicture("Male/Vehicle Crew/Ground/b.png");
        Path female = addPicture("Female/Vehicle Crew/Naval/a.png");
        addPicture("Male/Doctor/c.png");

        assertEquals(List.of(female, male), PilotPortrait.findPictures(portraits, "Vehicle Crew"));
    }

    @Test
    void missingFolderHasNoPictures() {
        assertTrue(PilotPortrait.findPictures(portraits, "Soldier").isEmpty());
    }

    @Test
    void samePilotKeepsThePortrait() {
        List<Path> pictures = List.of(Path.of("a"), Path.of("b"), Path.of("c"));

        // the hash code of this name is negative
        String name = "polygenelubricants";
        assertEquals(PilotPortrait.choose(pictures, name), PilotPortrait.choose(pictures, name));
    }

    @Test
    void namesCannotAddHtml() {
        assertEquals("&lt;img src=x&gt; &amp; Co", UnitToolTip.escape("<img src=x> & Co"));
    }

    private Path addPicture(String name) throws IOException {
        Path picture = portraits.resolve(name);
        Files.createDirectories(picture.getParent());
        return Files.createFile(picture);
    }
}
