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

package mekwars.common.gui.starmap;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.AbstractAction;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import com.formdev.flatlaf.FlatClientProperties;

/** A field that finds worlds by a part of their name. The list below it has the best matches. */
public class WorldSearchField extends JPanel {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.starmap.StarMap");
    private static final int COLUMNS = 20;
    private static final int MOST_MATCHES = 50;
    private static final int VISIBLE_MATCHES = 8;

    private final JTextField field = new JTextField(COLUMNS);
    private final JList<String> matches = new JList<>();
    private final JScrollPane matchesPane = new JScrollPane(matches);
    private final Supplier<List<String>> names;
    private final Consumer<String> listener;

    /**
     * @param names    finds the names of all worlds
     * @param listener is told the name of the world that the player chooses
     */
    public WorldSearchField(Supplier<List<String>> names, Consumer<String> listener) {
        super(new BorderLayout());
        this.names = names;
        this.listener = listener;
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, MESSAGES.getString("search"));
        field.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        matches.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        matches.setVisibleRowCount(VISIBLE_MATCHES);
        matches.setFocusable(false);
        matchesPane.setVisible(false);
        add(field, BorderLayout.NORTH);
        add(matchesPane, BorderLayout.CENTER);
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                updateMatches();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                updateMatches();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                updateMatches();
            }
        });
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent event) {
                showMatches(false);
            }
        });
        matches.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                choose();
            }
        });
        addKey("DOWN", () -> moveSelection(1));
        addKey("UP", () -> moveSelection(-1));
        addKey("ENTER", this::choose);
        addKey("ESCAPE", () -> field.setText(""));
        MapBox.blockMouse(this);
    }

    private void addKey(String key, Runnable action) {
        field.getInputMap().put(KeyStroke.getKeyStroke(key), key);
        field.getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    /**
     * @param names the names of worlds
     * @param text  what the player has entered
     *
     * @return the names with the text, first those that start with it
     */
    static List<String> findMatches(List<String> names, String text) {
        String wanted = text.strip().toLowerCase(Locale.ROOT);
        if (wanted.isEmpty()) {
            return List.of();
        }
        return names.stream()
                     .filter(name -> name.toLowerCase(Locale.ROOT).contains(wanted))
                     .sorted(Comparator
                                   .comparing((String name) -> !name.toLowerCase(Locale.ROOT).startsWith(wanted))
                                   .thenComparing(Comparator.naturalOrder()))
                     .limit(MOST_MATCHES)
                     .toList();
    }

    private void updateMatches() {
        List<String> found = findMatches(names.get(), field.getText());
        matches.setListData(found.toArray(String[]::new));
        matches.setSelectedIndex(0);
        showMatches(!found.isEmpty());
    }

    private void showMatches(boolean isVisible) {
        matchesPane.setVisible(isVisible);
        revalidate();
        repaint();
    }

    private void moveSelection(int distance) {
        int index = Math.clamp(matches.getSelectedIndex() + distance, 0, Math.max(0, matches.getModel().getSize() - 1));
        matches.setSelectedIndex(index);
        matches.ensureIndexIsVisible(index);
    }

    private void choose() {
        String name = matches.getSelectedValue();
        if (name != null) {
            field.setText("");
            listener.accept(name);
        }
    }
}
