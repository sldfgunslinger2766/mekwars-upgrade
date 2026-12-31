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
package mekwars.livetest;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.Window;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;

/**
 * Answers the questions of the programs like a player: trusts the server, takes the update, and wants nothing else.
 * Every question is in the log, with a picture.
 */
final class DialogAnswers implements Runnable {
    private static final int PAUSE = 500;
    /** The first of these buttons that a dialog has is pressed. "Yes" is only for the update. */
    private static final List<String> ANSWERS = List.of("Connect", "No", "OK", "Okay", "Close");
    private static final String UPDATE_TITLE = "MekWars Update";

    private final Path folder;
    private final String player;
    private final Log log;
    private final Set<Window> answered = Collections.newSetFromMap(new IdentityHashMap<>());
    private int pictures = 0;

    DialogAnswers(Path folder, String player, Log log) {
        this.folder = folder;
        this.player = player;
        this.log = log;
    }

    @Override
    public void run() {
        while (true) {
            try {
                Thread.sleep(PAUSE);
                for (Window window : Window.getWindows()) {
                    if ((window instanceof Dialog dialog) && dialog.isShowing()) {
                        // others are only additional windows, like the player list of MegaMek
                        if (dialog.isModal()) {
                            answer(dialog);
                        }
                    } else {
                        // the same window can be shown again
                        answered.remove(window);
                    }
                }
            } catch (InterruptedException ex) {
                return;
            } catch (Exception ex) {
                log.add("ERROR in a dialog: " + ex);
            }
        }
    }

    private void answer(Dialog dialog) throws Exception {
        List<AbstractButton> buttons = new ArrayList<>();
        StringBuilder text = new StringBuilder();
        // Not in the thread of the window: a window that blocks it is what this must notice
        read(dialog, buttons, text);
        AbstractButton button = findAnswer(dialog.getTitle(), buttons);
        if ((button == null) || !answered.add(dialog)) {
            return;
        }
        pictures++;
        Pictures.save(dialog, folder.resolve(player + "-dialog-" + ProcessHandle.current().pid() + '-' + pictures
                                                   + ".png"));
        log.add("DIALOG '" + dialog.getTitle() + "': " + text + "-> " + button.getText());
        SwingUtilities.invokeLater(button::doClick);
    }

    private static AbstractButton findAnswer(String title, List<AbstractButton> buttons) {
        if (UPDATE_TITLE.equals(title)) {
            AbstractButton yes = findButton("Yes", buttons);
            if (yes != null) {
                return yes;
            }
        }
        for (String answer : ANSWERS) {
            AbstractButton button = findButton(answer, buttons);
            if (button != null) {
                return button;
            }
        }
        return null;
    }

    private static AbstractButton findButton(String text, List<AbstractButton> buttons) {
        for (AbstractButton button : buttons) {
            if (text.equals(button.getText()) && button.isShowing()) {
                return button;
            }
        }
        return null;
    }

    private static void read(Container container, List<AbstractButton> buttons, StringBuilder text) {
        for (Component component : container.getComponents()) {
            if (component instanceof JButton button) {
                buttons.add(button);
            } else if ((component instanceof JLabel label) && (label.getText() != null)) {
                text.append(label.getText()).append(' ');
            } else if (component instanceof JTextComponent textComponent) {
                text.append(textComponent.getText()).append(' ');
            }
            if (component instanceof Container inner) {
                read(inner, buttons, text);
            }
        }
    }
}
