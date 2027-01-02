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

import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

import jakarta.annotation.Nullable;
import megamek.common.Configuration;
import megamek.common.util.ImageUtil;
import megamek.logging.MMLogger;
import mekwars.common.Unit;
import mekwars.common.campaign.CUnit;

/**
 * Finds a portrait for a pilot. Pilots have no portrait of their own, so this client chooses one of MegaMek's pictures by
 * the name of the pilot: the same pilot always has the same face.
 */
final class PilotPortrait {
    private static final MMLogger LOGGER = MMLogger.create(PilotPortrait.class);
    static final int WIDTH = 64;
    static final int HEIGHT = 80;
    private static final List<String> GROUPS = List.of("Female", "Male");

    /** The pictures by the folder with the kind of pilot; read only once */
    private static final Map<String, List<Path>> PICTURES = new HashMap<>();
    /** The pictures in the size of the tooltip, or an empty text for those that cannot be read */
    private static final Map<Path, String> SMALL_PICTURES = new HashMap<>();

    private PilotPortrait() {}

    /**
     * @param unit a unit with a pilot
     *
     * @return the address of a picture with {@link #WIDTH} and {@link #HEIGHT}, or {@code null} if there is none
     */
    static @Nullable String find(CUnit unit) {
        List<Path> pictures = PICTURES.computeIfAbsent(getFolder(unit.getType()),
              folder -> findPictures(Configuration.portraitImagesDir().toPath(), folder));
        if (pictures.isEmpty()) {
            return null;
        }
        Path picture = choose(pictures, unit.getPilot().getName());
        String address = SMALL_PICTURES.computeIfAbsent(picture, PilotPortrait::shrink);
        return address.isEmpty() ? null : address;
    }

    /**
     * @param pictures the pictures from which to choose, at least one
     * @param name     the name of the pilot
     *
     * @return the picture for this name, always the same one
     */
    static Path choose(List<Path> pictures, String name) {
        return pictures.get(Math.floorMod(name.hashCode(), pictures.size()));
    }

    /**
     * @param portraits the folder with all portraits
     * @param folder    the folder with the kind of pilot
     *
     * @return the pictures for this kind of pilot in a fixed order
     */
    static List<Path> findPictures(Path portraits, String folder) {
        List<Path> pictures = new ArrayList<>();
        for (String group : GROUPS) {
            Path start = portraits.resolve(group).resolve(folder);
            if (!Files.isDirectory(start)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(start)) {
                files.filter(file -> file.toString().endsWith(".png")).sorted().forEach(pictures::add);
            } catch (IOException ex) {
                LOGGER.warn(ex, "Cannot read the portraits in {}", start);
            }
        }
        return pictures;
    }

    private static String getFolder(int unitType) {
        return switch (unitType) {
            case Unit.VEHICLE -> "Vehicle Crew";
            case Unit.INFANTRY -> "Soldier";
            case Unit.BATTLEARMOR -> "Elemental";
            case Unit.PROTOMEK -> "ProtoMek Pilot";
            case Unit.AERO -> "Aerospace Pilot";
            default -> "MekWarrior";
        };
    }

    /** HTML scales pictures badly, so the tooltip gets one that has the pixels of the screen already. */
    private static String shrink(Path picture) {
        GraphicsConfiguration screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
                                             .getDefaultConfiguration();
        double scale = screen.getDefaultTransform().getScaleX();
        int width = (int) Math.round(WIDTH * scale);
        int height = (int) Math.round(HEIGHT * scale);
        try {
            BufferedImage portrait = ImageIO.read(picture.toFile());
            if (portrait == null) {
                return "";
            }
            Image scaled = ImageUtil.getScaledImage(portrait, width, height);
            BufferedImage small = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = small.createGraphics();
            graphics.drawImage(scaled, 0, 0, null);
            graphics.dispose();
            File file = Files.createTempFile("mekwars-portrait", ".png").toFile();
            file.deleteOnExit();
            ImageIO.write(small, "png", file);
            return file.toURI().toString();
        } catch (IOException ex) {
            LOGGER.warn(ex, "Cannot read the portrait {}", picture);
            return "";
        }
    }
}
