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

package mekwars.server.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

import mekwars.server.dataProvider.ClientFiles;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SplashPictureTest {
    @TempDir
    private Path server;

    private Path createPicture(String name, String format, int width, int height) throws IOException {
        BufferedImage picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = picture.createGraphics();
        graphics.setColor(Color.RED);
        graphics.fillRect(0, 0, width, height);
        graphics.dispose();
        Path file = server.resolve(name);
        ImageIO.write(picture, format, file.toFile());
        return file;
    }

    @Test
    void widePictureKeepsItsShape() throws IOException {
        BufferedImage picture = SplashPicture.read(createPicture("wide.png", "png", 200, 100));

        assertEquals(200, picture.getWidth());
        assertEquals(100, picture.getHeight());
        assertEquals(Color.RED.getRGB(), picture.getRGB(0, 0), "There is no empty space around the picture");
    }

    @Test
    void largePictureBecomesSmaller() throws IOException {
        BufferedImage picture = SplashPicture.read(createPicture("large.png", "png", 4000, 1000));

        assertEquals(SplashPicture.MAX_WIDTH, picture.getWidth());
        assertEquals(SplashPicture.MAX_WIDTH / 4, picture.getHeight());
    }

    @Test
    void clientsGetTheSavedPicture() throws IOException {
        BufferedImage picture = SplashPicture.read(createPicture("own.gif", "gif", 50, 50));
        SplashPicture.save(picture, server);
        // the second time replaces the first picture
        SplashPicture.save(picture, server);

        ClientFiles.Snapshot snapshot = new ClientFiles(server.resolve("client-files"), "1").getSnapshot();
        assertEquals(1, snapshot.files().size());
        Path file = snapshot.files().get("data/images/mekwarssplash.png");
        assertEquals(50, ImageIO.read(file.toFile()).getWidth());
        try (Stream<Path> files = Files.list(server)) {
            assertEquals(2, files.count(), "Only the picture of the operator and client-files may be there");
        }
    }

    @Test
    void otherFilesAreRefused() throws IOException {
        Path file = Files.writeString(server.resolve("text.png"), "no picture");
        assertThrows(IOException.class, () -> SplashPicture.read(file));
    }
}
