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
import static org.junit.jupiter.api.Assertions.assertSame;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

import megamek.common.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the damage on the pictures of units. */
class DamageScarsTest {
    private static final int UNIT = Color.GREEN.getRGB();
    private static final int SCAR = Color.BLACK.getRGB();

    private final File imagesFolder = Configuration.imagesDir();
    private final BufferedImage picture = new BufferedImage(84, 72, BufferedImage.TYPE_INT_ARGB);

    @TempDir
    private Path folder;

    @BeforeEach
    void createPictures() throws IOException {
        Configuration.setImagesDir(folder.toFile());
        BufferedImage scar = new BufferedImage(84, 72, BufferedImage.TYPE_INT_ARGB);
        scar.setRGB(10, 10, SCAR);
        scar.setRGB(20, 20, SCAR);
        Path scars = Files.createDirectories(folder.resolve("units/DamageDecals/Moderate"));
        ImageIO.write(scar, "png", scars.resolve("Decal1.png").toFile());
        picture.setRGB(10, 10, UNIT);
        picture.setRGB(11, 11, UNIT);
    }

    @AfterEach
    void restoreFolder() {
        Configuration.setImagesDir(imagesFolder);
    }

    @Test
    void scarsAreOnlyOnTheUnit() {
        BufferedImage damaged = (BufferedImage) DamageScars.draw(picture, DamageLevel.STRUCTURE, 7);
        assertEquals(SCAR, damaged.getRGB(10, 10));
        assertEquals(UNIT, damaged.getRGB(11, 11));
        assertEquals(0, damaged.getRGB(20, 20), "The background stays transparent");
    }

    @Test
    void undamagedUnitAndMissingFilesChangeNothing() {
        assertSame(picture, DamageScars.draw(picture, DamageLevel.NONE, 7));
        assertSame(picture, DamageScars.draw(picture, DamageLevel.DESTROYED, 7));
    }
}
