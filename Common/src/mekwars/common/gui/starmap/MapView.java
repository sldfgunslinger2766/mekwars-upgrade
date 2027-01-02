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

package mekwars.common.gui.starmap;

import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;

/**
 * The part of the galactic map that the player sees.
 *
 * @param width   the width of the map in pixels
 * @param height  the height of the map in pixels
 * @param scale   the pixels for each light year
 * @param offsetX how far the map is moved to the right, in pixels
 * @param offsetY how far the map is moved down, in pixels
 */
public record MapView(int width, int height, double scale, int offsetX, int offsetY) {
    /**
     * @param x a position in light years
     *
     * @return the position in pixels
     */
    public double toScreenX(double x) {
        return (width / 2.0) + (x * scale) + offsetX;
    }

    /**
     * @param y a position in light years
     *
     * @return the position in pixels
     */
    public double toScreenY(double y) {
        return ((height / 2.0) - (y * scale)) + offsetY;
    }

    /**
     * @param x a position in pixels
     * @param y a position in pixels
     *
     * @return the position in light years
     */
    public Point2D toMap(double x, double y) {
        return new Point2D.Double((x - (width / 2.0) - offsetX) / scale, (((height / 2.0) + offsetY) - y) / scale);
    }

    /** @return the change from light years to pixels */
    AffineTransform createTransform() {
        return new AffineTransform(scale, 0, 0, -scale, toScreenX(0), toScreenY(0));
    }
}
