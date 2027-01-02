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
import javax.swing.JMenu;
import javax.swing.UIManager;
import javax.swing.plaf.ComponentUI;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.ui.FlatMenuUI;
import com.formdev.flatlaf.ui.FlatUIUtils;

/** The menus of {@link ConsoleLaf}: those in the bar at the top of a window have the same outline as its tabs. */
public class ConsoleMenuUI extends FlatMenuUI {
    private static final int GAP_X = 2;
    private static final int GAP_Y = 3;

    /**
     * Swing calls this method by its name.
     *
     * @param menu the component that needs this look
     *
     * @return the look
     */
    public static ComponentUI createUI(JComponent menu) {
        return new ConsoleMenuUI();
    }

    @Override
    public void paint(Graphics graphics, JComponent component) {
        JMenu menu = (JMenu) component;
        if (!menu.isTopLevelMenu()) {
            super.paint(graphics, component);
            return;
        }
        boolean isChosen = menu.isSelected() || menu.getModel().isRollover();
        int width = menu.getWidth() - (2 * GAP_X);
        int height = menu.getHeight() - (2 * GAP_Y);
        graphics.setColor(UIManager.getColor(isChosen ? "TabbedPane.selectedBackground" : "TabbedPane.background"));
        graphics.fillRect(GAP_X, GAP_Y, width, height);
        graphics.setColor(UIManager.getColor(isChosen ? "TabbedPane.underlineColor" : "Component.borderColor"));
        graphics.drawRect(GAP_X, GAP_Y, width - 1, height - 1);
        int textWidth = graphics.getFontMetrics(menu.getFont()).stringWidth(menu.getText());
        graphics.setFont(menu.getFont());
        graphics.setColor(menu.isEnabled() ? menu.getForeground() : UIManager.getColor("Menu.disabledForeground"));
        int baseline = ((menu.getHeight() - graphics.getFontMetrics().getHeight()) / 2)
                             + graphics.getFontMetrics().getAscent();
        FlatUIUtils.drawStringUnderlineCharAt(menu, graphics, menu.getText(),
              FlatLaf.isShowMnemonics() ? menu.getDisplayedMnemonicIndex() : -1,
              (menu.getWidth() - textWidth) / 2, baseline);
    }
}
