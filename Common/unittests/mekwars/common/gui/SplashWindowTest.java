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

package mekwars.common.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Dimension;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SplashWindowTest {
    @Test
    void windowAdaptsToThePictureOfTheOperator() {
        assertEquals(new Dimension(500, 200), SplashWindow.getPictureSize(false, 500, 200));
        assertEquals(new Dimension(640, 160), SplashWindow.getPictureSize(false, 1280, 320));
        assertEquals(new Dimension(240, 480), SplashWindow.getPictureSize(false, 480, 960));
        assertEquals(new Dimension(330, 330), SplashWindow.getPictureSize(true, 660, 660));
    }

    @Test
    void picturesOfTheOperatorReplaceTheStandardOne(@TempDir Path folder) throws IOException {
        File images = folder.toFile();
        assertEquals("mekwarssplash.gif", SplashWindow.findPicture(images).getName());

        Files.createFile(folder.resolve("mekwarssplash-standard.png"));
        assertEquals("mekwarssplash-standard.png", SplashWindow.findPicture(images).getName());

        Files.createFile(folder.resolve("mekwarssplash.jpg"));
        assertEquals("mekwarssplash.jpg", SplashWindow.findPicture(images).getName());

        Files.createFile(folder.resolve("mekwarssplash.png"));
        assertEquals("mekwarssplash.png", SplashWindow.findPicture(images).getName());
    }
}
