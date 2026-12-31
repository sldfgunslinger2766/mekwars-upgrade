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
package mekwars.livetest;

import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/** Saves pictures of windows. */
final class Pictures {
    private static final int LONGEST_WAIT = 10;

    private Pictures() {
    }

    /**
     * Saves a picture of one window.
     *
     * @throws IOException if it cannot be saved, for example because the window does not react
     */
    static void save(Window window, Path file) throws IOException, InterruptedException {
        BufferedImage picture = new BufferedImage(Math.max(1, window.getWidth()), Math.max(1, window.getHeight()),
              BufferedImage.TYPE_INT_RGB);
        CompletableFuture<Void> painted = CompletableFuture.runAsync(() -> window.printAll(picture.getGraphics()),
              SwingUtilities::invokeLater);
        try {
            painted.get(LONGEST_WAIT, TimeUnit.SECONDS);
        } catch (ExecutionException | TimeoutException ex) {
            throw new IOException("The window does not react: " + window.getName(), ex);
        }
        ImageIO.write(picture, "png", file.toFile());
    }
}
