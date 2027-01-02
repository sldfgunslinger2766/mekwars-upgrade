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

import java.awt.Graphics;
import javax.swing.JComponent;
import javax.swing.UIManager;
import javax.swing.plaf.ComponentUI;

import com.formdev.flatlaf.ui.FlatTabbedPaneUI;

/** The tabs of {@link ConsoleLaf}: each has an outline, so that it can be told from the background. */
public class ConsoleTabsUI extends FlatTabbedPaneUI {
    private static final int GAP = 2;
    /** With a scaled screen the first line of a component can lie outside of it, and the outline would lose its top. */
    private static final int TOP_GAP = 2;

    /** @return the height of the outline of a tab, for buttons that are in rows near the tabs */
    public static int getVisibleTabHeight() {
        return UIManager.getInt("TabbedPane.tabHeight") - TOP_GAP;
    }

    /**
     * Swing calls this method by its name.
     *
     * @param tabs the component that needs this look
     *
     * @return the look
     */
    public static ComponentUI createUI(JComponent tabs) {
        return new ConsoleTabsUI();
    }

    @Override
    protected void paintTabBackground(Graphics graphics, int tabPlacement, int tabIndex, int x, int y, int width,
          int height, boolean isSelected) {
        super.paintTabBackground(graphics, tabPlacement, tabIndex, x + GAP, y + TOP_GAP, width - (2 * GAP),
              height - TOP_GAP, isSelected);
    }

    @Override
    protected void paintTabBorder(Graphics graphics, int tabPlacement, int tabIndex, int x, int y, int width, int height,
          boolean isSelected) {
        graphics.setColor(UIManager.getColor(isSelected ? "TabbedPane.underlineColor" : "Component.borderColor"));
        graphics.drawRect(x + GAP, y + TOP_GAP, width - (2 * GAP) - 1, height - TOP_GAP - 1);
    }

    @Override
    protected void paintTabSelection(Graphics graphics, int tabPlacement, int tabIndex, int x, int y, int width,
          int height) {
        super.paintTabSelection(graphics, tabPlacement, tabIndex, x + GAP, y + TOP_GAP, width - (2 * GAP),
              height - TOP_GAP);
    }
}
