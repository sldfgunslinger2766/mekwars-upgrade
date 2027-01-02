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

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;

import jakarta.annotation.Nullable;
import megamek.common.Configuration;
import megamek.logging.MMLogger;

/**
 * Draws the damage of a unit on its picture, with the images that MegaMek uses on its board. The {@link DamageLevel}
 * selects them, so that the picture and the gauge beside it agree.
 */
public final class DamageScars {
    /** The name of the setting of the client that switches the damage on the pictures. */
    public static final String SETTING = "SHOW_DAMAGE_SCARS";

    private static final MMLogger LOGGER = MMLogger.create(DamageScars.class);
    /** The images that have been read; only the window thread uses them. */
    private static final Map<DamageLevel, List<BufferedImage>> SCARS = new EnumMap<>(DamageLevel.class);

    private DamageScars() {}

    /**
     * @param picture the picture of a unit in its camouflage
     * @param damage  the damage of the unit
     * @param number  the number of the unit: it always has the same scars, but not the same as each other unit
     *
     * @return a picture with the damage, or the given one for an undamaged unit
     */
    static Image draw(Image picture, DamageLevel damage, int number) {
        List<BufferedImage> scars = SCARS.computeIfAbsent(damage, DamageScars::read);
        if (scars.isEmpty()) {
            return picture;
        }
        // the icon waits until the picture is complete
        ImageIcon complete = new ImageIcon(picture);
        int width = complete.getIconWidth();
        int height = complete.getIconHeight();
        if ((width <= 0) || (height <= 0)) {
            return picture;
        }
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(complete.getImage(), 0, 0, null);
        // only where the unit is, not on the background
        graphics.setComposite(AlphaComposite.SrcAtop);
        graphics.drawImage(scars.get(Math.floorMod(number, scars.size())), 0, 0, width, height, null);
        graphics.dispose();
        return result;
    }

    private static List<BufferedImage> read(DamageLevel damage) {
        String folder = switch (damage) {
            case NONE -> null;
            case ARMOR -> "Light";
            case STRUCTURE -> "Moderate";
            case CRIPPLED -> "Heavy";
            case DESTROYED -> "Crippled";
        };
        if (folder == null) {
            return List.of();
        }
        File[] files = new File(Configuration.imagesDir(), "units/DamageDecals/" + folder)
                             .listFiles((parent, name) -> name.endsWith(".png"));
        if (files == null) {
            return List.of();
        }
        Arrays.sort(files);
        return Arrays.stream(files).map(DamageScars::readImage).filter(Objects::nonNull).toList();
    }

    private static @Nullable BufferedImage readImage(File file) {
        try {
            return ImageIO.read(file);
        } catch (IOException exception) {
            LOGGER.error(exception, "Could not read {}", file);
            return null;
        }
    }
}
