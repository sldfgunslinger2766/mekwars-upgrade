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

import javax.swing.text.Element;
import javax.swing.text.StyleConstants;
import javax.swing.text.View;
import javax.swing.text.ViewFactory;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLEditorKit;

/**
 * A {@link ViewFactory} used by {@link MyHTMLEditorKit} to build the Swing {@link View} tree for HTML rendered in
 * MekWars client components (chat panes, tooltips, dialogs, etc.). It behaves exactly like the standard
 * {@link HTMLEditorKit.HTMLFactory}, except that it substitutes {@link MyImageView} for the view of any
 * {@code <img>} tag, which allows MekWars to customize how images are rendered/loaded inside HTML content (see
 * {@link MyImageView} for the actual customization).
 */
public class HTMLFactoryX extends HTMLEditorKit.HTMLFactory implements ViewFactory {

    /**
     * Creates the {@link View} for a given HTML {@link Element}. All tags are delegated to the superclass's default
     * behavior except {@code <img>}, which is rendered using {@link MyImageView}, and text, which is rendered using
     * {@link ReadableTextView}.
     *
     * @param elem the HTML element to build a view for
     *
     * @return the special view for images or text, otherwise whatever view the standard HTML factory would
     *       produce
     */
    @Override
    public View create(Element elem) {
        Object o = elem.getAttributes().getAttribute(StyleConstants.NameAttribute);
        if (o instanceof HTML.Tag kind) {
            if (kind == HTML.Tag.IMG) {
                return new MyImageView(elem);
            }
            if (kind == HTML.Tag.CONTENT) {
                return new ReadableTextView(elem);
            }
        }
        return super.create(elem);
    }
}
