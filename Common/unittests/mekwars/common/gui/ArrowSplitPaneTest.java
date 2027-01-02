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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.util.Arrays;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicSplitPaneUI;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the arrows that hide a part of a window and show it again. */
class ArrowSplitPaneTest {
    private static final int LENGTH = 1000;

    @BeforeEach
    void useTheme() {
        ClientTheme.apply("com.formdev.flatlaf.FlatLightLaf");
    }

    @ParameterizedTest
    @ValueSource(ints = { JSplitPane.HORIZONTAL_SPLIT, JSplitPane.VERTICAL_SPLIT })
    void hiddenPartReturnsWithItsSize(int orientation) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ArrowSplitPane parts = create(orientation, LENGTH);
            parts.setDividerLocation(760);
            parts.setCanHideFirstPart(false);
            click(parts);
            assertTrue(parts.isSecondPartHidden());

            // the window places the divider again, such as for another place of the logo
            parts.setDividerLocation(100);
            parts.setDividerLocation(LENGTH - parts.getDividerSize());
            click(parts);
            assertEquals(760, parts.getDividerLocation());
        });
    }

    @Test
    void partKeepsItsSizeInALargerWindow() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ArrowSplitPane parts = create(JSplitPane.HORIZONTAL_SPLIT, LENGTH);
            parts.setDividerLocation(760);
            parts.setCanHideFirstPart(false);
            click(parts);
            parts.setSize(1400, 1400);
            parts.setDividerLocation(1400 - parts.getDividerSize());
            click(parts);
            assertEquals(1160, parts.getDividerLocation());
        });
    }

    /** A new window size can leave the divider a few pixels before the edge. */
    @ParameterizedTest
    @ValueSource(ints = { 1, 5, 12 })
    void partReturnsIfTheDividerIsNotExactlyAtTheEdge(int distance) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ArrowSplitPane parts = create(JSplitPane.VERTICAL_SPLIT, LENGTH);
            parts.setDividerLocation(760);
            parts.setCanHideFirstPart(false);
            parts.setTexts("Show Chat", "Hide Chat");
            click(parts);
            parts.setSize(1050, 1050);
            parts.setDividerLocation(1050 - parts.getDividerSize() - distance);
            assertTrue(parts.isSecondPartHidden());
            click(parts);
            assertEquals(810, parts.getDividerLocation());
        });
    }

    private static ArrowSplitPane create(int orientation, int length) {
        ArrowSplitPane parts = new ArrowSplitPane(orientation, new JPanel(), new JPanel());
        parts.setSize(length, length);
        parts.doLayout();
        return parts;
    }

    /** Clicks the only visible arrow. */
    private static void click(ArrowSplitPane parts) {
        parts.doLayout();
        Component divider = ((BasicSplitPaneUI) parts.getUI()).getDivider();
        divider.doLayout();
        List<JButton> arrows = Arrays.stream(((java.awt.Container) divider).getComponents())
                                     .filter(Component::isVisible).map(JButton.class::cast).toList();
        assertEquals(1, arrows.size());
        arrows.getFirst().doClick(0);
    }
}
