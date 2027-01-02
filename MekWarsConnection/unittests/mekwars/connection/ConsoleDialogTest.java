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

package mekwars.connection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.UIManager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Opens windows, so it needs a screen. */
class ConsoleDialogTest {
    @AfterEach
    void resetStyle() {
        UIManager.put(ConsoleDialog.SETTING, null);
    }

    @ParameterizedTest
    @CsvSource({ "true, 0", "true, 1", "false, 0", "false, 1" })
    void theButtonsCloseTheWindowAndGiveTheAnswer(boolean isConsole, int button) throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        UIManager.put(ConsoleDialog.SETTING, isConsole);
        JOptionPane pane = new JOptionPane("?", JOptionPane.QUESTION_MESSAGE, JOptionPane.YES_NO_OPTION);
        JDialog[] dialog = new JDialog[1];
        EventQueue.invokeAndWait(() -> dialog[0] = ConsoleDialog.create(pane, "Test"));
        // events of the creation must not disconnect the buttons
        EventQueue.invokeAndWait(() -> {});
        EventQueue.invokeAndWait(() -> {
            dialog[0].setModal(false);
            dialog[0].setVisible(true);
        });

        EventQueue.invokeAndWait(() -> findButtons(pane).get(button).doClick(0));

        assertFalse(dialog[0].isVisible());
        assertEquals((button == 0) ? JOptionPane.YES_OPTION : JOptionPane.NO_OPTION, pane.getValue());
        EventQueue.invokeAndWait(dialog[0]::dispose);
    }

    private static List<JButton> findButtons(Container container) {
        List<JButton> buttons = new ArrayList<>();
        for (Component part : container.getComponents()) {
            if (part instanceof JButton button) {
                buttons.add(button);
            } else if (part instanceof Container inner) {
                buttons.addAll(findButtons(inner));
            }
        }
        return buttons;
    }
}
