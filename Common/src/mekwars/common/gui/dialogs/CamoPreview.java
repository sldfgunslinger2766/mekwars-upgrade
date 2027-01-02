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

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.Serial;
import java.util.List;
import javax.swing.ImageIcon;
import javax.swing.JComponent;

import jakarta.annotation.Nullable;
import megamek.common.units.Entity;
import mekwars.common.gui.MekInfo;

/** Shows some units of the player in one camouflage, among each other. */
class CamoPreview extends JComponent {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final double SCALE = 1.5;
    private static final int UNIT_WIDTH = (int) (CamoPictures.WIDTH * SCALE);
    private static final int UNIT_HEIGHT = (int) (CamoPictures.HEIGHT * SCALE);

    private final transient List<Entity> units;
    private transient List<Image> pictures = List.of();

    CamoPreview(List<Entity> units) {
        this.units = units;
        setPreferredSize(new Dimension(UNIT_WIDTH, UNIT_HEIGHT * units.size()));
    }

    /** @param camo the camouflage of the units, or {@code null} for none */
    void setCamo(@Nullable BufferedImage camo) {
        pictures = units.stream().map(unit -> {
            MekInfo picture = new MekInfo((camo == null) ? null : new ImageIcon(camo));
            picture.setUnit(unit);
            return picture.getEmbeddedImage();
        }).toList();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D scaled = (Graphics2D) graphics.create();
        scaled.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        int top = 0;
        for (Image picture : pictures) {
            scaled.drawImage(picture, (getWidth() - UNIT_WIDTH) / 2, top, UNIT_WIDTH, UNIT_HEIGHT, this);
            top += UNIT_HEIGHT;
        }
        scaled.dispose();
    }
}
