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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Dimension;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;

import org.junit.jupiter.api.Test;

/** Tests that windows with many settings fit on the screen. */
class ScrollingPagesTest {
    private static final Dimension SCREEN = new Dimension(1536, 824);

    private static Dimension fit(int width, int height) {
        return ScrollingPages.fit(new Dimension(width - 20, height - 100), new Dimension(width, height), SCREEN, 12);
    }

    @Test
    void aSmallWindowKeepsItsSize() {
        assertEquals(new Dimension(480, 500), fit(500, 600));
    }

    @Test
    void aHighWindowLeavesSpaceForItsButtonsAndTheScrollBar() {
        assertEquals(new Dimension(492, 724), fit(500, 1000));
    }

    @Test
    void aWideWindowIsNotWiderThanTheScreen() {
        assertEquals(new Dimension(1516, 724), fit(1741, 1473));
    }

    @Test
    void everyPageScrollsOnce() {
        JTabbedPane pages = new JTabbedPane();
        JPanel page = new JPanel();
        pages.addTab("First", page);
        JPanel second = new JPanel();
        pages.addTab("Second", second);
        ScrollingPages.makeScrollable(pages);
        ScrollingPages.makeScrollable(pages);
        assertSame(page, ((JScrollPane) pages.getComponentAt(0)).getViewport().getView());
        assertEquals("First", pages.getTitleAt(0));
        assertEquals(2, pages.getTabCount());

        pages.setSelectedIndex(1);
        assertTrue(second.isVisible());
    }
}
