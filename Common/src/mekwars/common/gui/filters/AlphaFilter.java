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

package mekwars.common.gui.filters;

/*
 * Original source: http://docs.rinet.ru/J21/ch25.htm#AnAlphaImageFilter Original author: Michael Morrison
 */

/**
 * An {@link java.awt.image.RGBImageFilter} that scales down the alpha (opacity) channel of every pixel in an
 * image, used to render images semi-transparently (e.g. disabled/greyed-out icons) in Swing UI.
 */
public class AlphaFilter extends java.awt.image.RGBImageFilter {
    /** Target opacity out of 255; each pixel's existing alpha is scaled proportionally to this maximum. */
    int alphaLevel;

    /**
     * @param alpha the maximum opacity (0-255) pixels should be scaled down to
     */
    public AlphaFilter(int alpha) {
        alphaLevel = alpha;
        canFilterIndexColorModel = true;
    }

    /** Scales the alpha channel of a single ARGB pixel by {@link #alphaLevel}/255, leaving RGB untouched. */
    @Override
    public int filterRGB(int x, int y, int rgb) {
        // Adjust the alpha value
        int alpha = (rgb >> 24) & 0xff;
        alpha = (alpha * alphaLevel) / 255;

        // Return the result
        return ((rgb & 0x00ffffff) | (alpha << 24));
    }
}
