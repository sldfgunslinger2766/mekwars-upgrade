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

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;

/**
 * The picture on the splash screen of the clients. Operators can replace it: the updater copies the files in
 * {@code client-files} to all players.
 */
final class SplashPicture {
    /** Where the picture is in the folder of the server. The clients prefer this file to the picture they come with. */
    static final Path FILE = Path.of("client-files", "data", "images", "mekwarssplash.png");
    /** Twice the largest size on the splash screen, for screens with a high resolution. */
    static final int MAX_WIDTH = 1280;
    static final int MAX_HEIGHT = 960;

    private SplashPicture() {}

    /**
     * Reads a picture, and makes it smaller if it is very large. It keeps its shape, and the splash screen adapts to it.
     *
     * @param file a picture in a format that Java can read, such as PNG, JPG or GIF
     *
     * @return the picture
     *
     * @throws IOException if the file cannot be read or is not a picture
     */
    static BufferedImage read(Path file) throws IOException {
        BufferedImage picture = ImageIO.read(file.toFile());
        if (picture == null) {
            throw new IOException(FactionGeneratorMessages.get("wizard.splash.noPicture", file.getFileName()));
        }
        double scale = Math.min(1,
              Math.min((double) MAX_WIDTH / picture.getWidth(), (double) MAX_HEIGHT / picture.getHeight()));
        int width = Math.max(1, (int) Math.round(picture.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(picture.getHeight() * scale));

        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = result.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.drawImage(picture, 0, 0, width, height, null);
        graphics.dispose();
        return result;
    }

    /**
     * Saves the picture for the clients, and replaces an earlier one.
     *
     * @param picture the picture from {@link #read(Path)}
     * @param server  the folder of the server
     *
     * @throws IOException if the picture cannot be saved
     */
    static void save(BufferedImage picture, Path server) throws IOException {
        Path target = server.resolve(FILE);
        Files.createDirectories(target.getParent());
        // not in client-files, where a running server would offer the unfinished file
        Path unfinished = Files.createTempFile(server, "splash", ".tmp");
        try {
            ImageIO.write(picture, "png", unfinished.toFile());
            Files.move(unfinished, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(unfinished);
        }
    }
}
