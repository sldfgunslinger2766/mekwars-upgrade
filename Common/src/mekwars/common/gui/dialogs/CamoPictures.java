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

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;

/**
 * Loads camouflage pictures in the size of a unit, so that the window stays fast with thousands of them. Only the thread of
 * the window may use this class; the files are read by another one.
 */
class CamoPictures {
    private static final MMLogger LOGGER = MMLogger.create(CamoPictures.class);
    static final int WIDTH = 84;
    static final int HEIGHT = 72;
    private static final int MAX_PICTURES = 800;
    /** More than fit on the screen; those that wait longer are out of sight already. */
    private static final int MAX_WAITING = 120;

    private final Path folder;
    private final Runnable listener;
    /** An empty value stands for a file that cannot be read. */
    private final Map<String, Optional<BufferedImage>> pictures = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Optional<BufferedImage>> eldest) {
            return size() > MAX_PICTURES;
        }
    };
    private final Deque<String> waiting = new ArrayDeque<>();
    private final Map<String, Boolean> loading = new HashMap<>();
    private final ExecutorService reader = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Camouflage Pictures");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * @param folder   the folder with the pictures
     * @param listener is called in the thread of the window when another picture is ready
     */
    CamoPictures(Path folder, Runnable listener) {
        this.folder = folder;
        this.listener = listener;
    }

    /** @return the picture if it is loaded already; if not, it is loaded in the background */
    @Nullable BufferedImage get(String camo) {
        Optional<BufferedImage> picture = pictures.get(camo);
        if (picture != null) {
            return picture.orElse(null);
        }
        if (!loading.containsKey(camo)) {
            waiting.remove(camo);
            waiting.addFirst(camo);
            if (waiting.size() > MAX_WAITING) {
                waiting.removeLast();
            }
            loadNext();
        }
        return null;
    }

    /** @return the picture, for which the window waits if necessary, or {@code null} if it cannot be read */
    @Nullable BufferedImage load(String camo) {
        return pictures.computeIfAbsent(camo, name -> Optional.ofNullable(read(folder.resolve(name)))).orElse(null);
    }

    /** Reads no more pictures. */
    void close() {
        waiting.clear();
        reader.shutdownNow();
    }

    /** The newest request is the first one, because the player sees that picture now. */
    private void loadNext() {
        if (!loading.isEmpty() || waiting.isEmpty() || reader.isShutdown()) {
            return;
        }
        String camo = waiting.removeFirst();
        loading.put(camo, true);
        reader.execute(() -> {
            BufferedImage picture = read(folder.resolve(camo));
            SwingUtilities.invokeLater(() -> {
                loading.remove(camo);
                pictures.put(camo, Optional.ofNullable(picture));
                listener.run();
                loadNext();
            });
        });
    }

    private static @Nullable BufferedImage read(Path file) {
        try {
            BufferedImage source = ImageIO.read(file.toFile());
            if (source == null) {
                return null;
            }
            BufferedImage picture = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = picture.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.drawImage(source, 0, 0, WIDTH, HEIGHT, null);
            graphics.dispose();
            return picture;
        } catch (IOException | IllegalArgumentException ex) {
            LOGGER.debug(ex, "Cannot read the camo {}", file);
            return null;
        }
    }
}
