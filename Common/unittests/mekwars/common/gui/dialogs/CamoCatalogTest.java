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

package mekwars.common.gui.dialogs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests how the window for the camouflage finds its pictures. */
class CamoCatalogTest {
    private static final String GUARDS = "Davion/Guards/1st Davion Guards.jpg";
    private static final String HUSSARS = "Davion/Hussars.PNG";
    private static final String RYUKEN = "Kurita/Ryuken.gif";
    private static final String OWN = "own.png";

    @TempDir
    private Path folder;
    private CamoCatalog catalog;

    @BeforeEach
    void createPictures() throws IOException {
        for (String name : List.of(RYUKEN, OWN, HUSSARS, GUARDS, "Davion/notes.txt")) {
            Files.createDirectories(folder.resolve(name).getParent());
            Files.createFile(folder.resolve(name));
        }
        catalog = CamoCatalog.read(folder);
    }

    @Test
    void onlyPicturesAreListed() {
        assertEquals(List.of(GUARDS, HUSSARS, RYUKEN, OWN), catalog.camos());
    }

    @Test
    void groupsHaveTheNumberOfTheirPictures() {
        assertEquals(Map.of("Davion", 2L, "Kurita", 1L), catalog.getGroups());
    }

    @Test
    void groupShowsItsPictures() {
        assertEquals(List.of(RYUKEN), catalog.find("Kurita", " "));
        assertEquals(4, catalog.find("", "").size());
    }

    @Test
    void searchNeedsAllWordsAndIgnoresTheGroup() {
        assertEquals(List.of(GUARDS), catalog.find("Kurita", "guards DAVION"));
        assertTrue(catalog.find("", "guards kurita").isEmpty());
    }

    @Test
    void titleIsTheNameOfTheFile() {
        assertEquals("1st Davion Guards", CamoCatalog.getTitle(GUARDS));
    }

    @Test
    void missingFolderHasNoPictures() {
        assertTrue(CamoCatalog.read(folder.resolve("missing")).camos().isEmpty());
    }
}
