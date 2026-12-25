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

package mekwars.common.gui.panels;

import java.awt.Rectangle;
import java.io.Serial;
import javax.swing.text.DefaultCaret;

/**
 * A {@link DefaultCaret} for text components (e.g. chat/log panes) that can be told to stop auto-scrolling the
 * viewport into view. Normally Swing scrolls a text component so the caret stays visible whenever the document
 * changes; setting {@link #showCaret} to {@code false} suppresses that so a user who has scrolled up to read older
 * text isn't yanked back to the bottom every time new text arrives.
 */
class ScrollCaret extends javax.swing.text.DefaultCaret {
    /** Serialization version identifier. */
    @Serial
    private static final long serialVersionUID = 7038682935535985621L;

    /** When {@code false}, {@link #adjustVisibility(Rectangle)} is a no-op and the view will not auto-scroll. */
    public boolean showCaret = true;

    /**
     * Scrolls the caret into view, unless {@link #showCaret} is {@code false}, in which case scrolling is
     * suppressed entirely.
     *
     * @see DefaultCaret#adjustVisibility(Rectangle)
     */
    @Override
    protected void adjustVisibility(Rectangle nloc) {
        if (showCaret) {super.adjustVisibility(nloc);}
    }
}
