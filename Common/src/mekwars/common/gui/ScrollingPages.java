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
package mekwars.common.gui;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;

/** Lets the pages of a window with tabs scroll, so that its buttons stay on the screen. */
public final class ScrollingPages {
    /** How far one step of the mouse wheel moves a page, in pixels. */
    private static final int STEP = 16;

    private ScrollingPages() {}

    /**
     * Puts each page into a scroll pane. Code that looks for the pages among the components of the tabs must do so before.
     *
     * @param pages the tabs
     */
    public static void makeScrollable(JTabbedPane pages) {
        for (int index = 0; index < pages.getTabCount(); index++) {
            Component page = pages.getComponentAt(index);
            if (!(page instanceof JScrollPane)) {
                JScrollPane scrollPane = new JScrollPane();
                scrollPane.setBorder(BorderFactory.createEmptyBorder());
                scrollPane.getVerticalScrollBar().setUnitIncrement(STEP);
                scrollPane.getHorizontalScrollBar().setUnitIncrement(STEP);
                // in this order, because a page that gets another parent loses its tab
                pages.setComponentAt(index, scrollPane);
                scrollPane.setViewportView(page);
                // the tabs hide the pages that are not selected, and from now on they only show the scroll pane again
                page.setVisible(true);
            }
        }
    }

    /**
     * Packs a window, and makes its pages smaller if it is larger than the screen without the taskbar.
     *
     * @param window the window
     * @param pages  the tabs in this window
     */
    public static void pack(Window window, JTabbedPane pages) {
        window.pack();
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        Dimension size = fit(pages.getSize(), window.getSize(), screen.getSize(), new JScrollBar().getPreferredSize().width);
        if (!size.equals(pages.getSize())) {
            pages.setPreferredSize(size);
            // otherwise the window uses the sizes that it has measured before
            pages.invalidate();
            window.pack();
        }
    }

    /**
     * @param pages     the size of the tabs
     * @param window    the size of the window with them
     * @param screen    the space on the screen
     * @param scrollBar the thickness of a scroll bar
     *
     * @return the size that the tabs need for the window to fit on the screen
     */
    static Dimension fit(Dimension pages, Dimension window, Dimension screen, int scrollBar) {
        int width = pages.width;
        int height = pages.height;
        if (window.height > screen.height) {
            height -= window.height - screen.height;
            width += scrollBar;
        }
        int widest = screen.width - (window.width - pages.width);
        return new Dimension(Math.min(width, widest), height);
    }
}
