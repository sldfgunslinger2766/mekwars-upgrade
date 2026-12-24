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

package mekwars.common.gui;

import java.awt.Color;
import java.awt.Container;
import javax.swing.text.AttributeSet;
import javax.swing.text.Element;
import javax.swing.text.View;
import javax.swing.text.html.HTMLDocument;
import javax.swing.text.html.InlineView;
import javax.swing.text.html.StyleSheet;

/**
 * Shows a piece of HTML text and keeps its color readable. The colors in chat messages and in the faction status come
 * from the server and from other players, who do not know which theme this client uses.
 */
class ReadableTextView extends InlineView {

    /**
     * @param element the piece of text to show
     */
    ReadableTextView(Element element) {
        super(element);
    }

    /**
     * @return the color from the HTML text, made lighter or darker if it is hard to read on its background
     */
    @Override
    public Color getForeground() {
        Color foreground = super.getForeground();
        Color background = findBackground();
        boolean isUnknown = (foreground == null) || (background == null);
        return isUnknown ? foreground : ClientTheme.readable(foreground, background);
    }

    /** Looks for the color behind this text: that of the text itself, a table cell or the page, or of the component. */
    private Color findBackground() {
        if (getDocument() instanceof HTMLDocument document) {
            StyleSheet styleSheet = document.getStyleSheet();
            for (View view = this; view != null; view = view.getParent()) {
                AttributeSet attributes = view.getAttributes();
                Color background = (attributes == null) ? null : styleSheet.getBackground(attributes);
                if (background != null) {
                    return background;
                }
            }
        }

        Container container = getContainer();
        return (container == null) ? null : container.getBackground();
    }
}
