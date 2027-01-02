/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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

/*
 * MekWars - Copyright (C) 2004
 *
 * original author - nmorris (urgru@users.sourceforge.net)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

package mekwars.common.gui.dialogs;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.Serial;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import jakarta.annotation.Nullable;
import megamek.common.icons.Camouflage;
import megamek.common.units.Entity;
import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.GUIClientConfig;
import mekwars.common.gui.WindowParts;
import mekwars.common.util.UnitUtils;

/**
 * The window in which players choose the camouflage of their units (setting {@code UNIT_CAMO}). At the left are the
 * factions, in the middle the pictures, and at the right units of the player in the camouflage of today and in the new
 * one. The player can also search all pictures.
 */
public class CamoSelectionDialog extends JDialog {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.gui.dialogs.CamoSelectionDialog");
    @Serial
    private static final long serialVersionUID = 491308053668750747L;
    private static final Dimension SIZE = new Dimension(1000, 640);
    private static final Dimension CELL = new Dimension(108, 102);
    private static final int GAP = 8;
    private static final int GROUPS_WIDTH = 210;
    private static final int PREVIEW_UNITS = 3;
    private static final Path FOLDER = Path.of(GUIClientConfig.CAMO_PATH);

    /** One line of the list of factions; the name is empty for all pictures. */
    private record Group(String name, long count) {
        @Override
        public String toString() {
            return MessageFormat.format(MESSAGES.getString("group"), name.isEmpty() ? MESSAGES.getString("all") : name, count);
        }
    }

    private final transient IClient client;
    private final String originalCamo;
    private final transient CamoCatalog catalog = CamoCatalog.read(FOLDER);
    private final transient CamoPictures pictures;
    private final JList<Group> groupList = new JList<>();
    private final JList<String> camoList = new JList<>();
    private final JTextField searchField = new JTextField();
    private final JLabel countLabel = WindowParts.createNote(" ");
    private final JLabel titleLabel = new JLabel(" ");
    private final JLabel groupLabel = WindowParts.createNote(" ");
    private final JButton applyButton = new JButton(MESSAGES.getString("apply"));
    private final transient CamoPreview newPreview;
    private String chosenCamo;

    /**
     * @param parent the window in front of which this one opens
     * @param client the client with the units and the settings of the player
     */
    public CamoSelectionDialog(JFrame parent, IClient client) {
        super(parent, MESSAGES.getString("title"), true);
        this.client = client;
        originalCamo = client.getConfig().getParam("UNIT_CAMO");
        chosenCamo = originalCamo;
        pictures = new CamoPictures(FOLDER, camoList::repaint);

        List<Entity> units = findUnits();
        newPreview = new CamoPreview(units);
        CamoPreview oldPreview = new CamoPreview(units);
        oldPreview.setCamo(loadPicture(originalCamo));

        setUpGroups();
        setUpCamos();
        JPanel content = new JPanel(new BorderLayout(GAP, GAP));
        content.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        content.add(createSearchPanel(), BorderLayout.NORTH);
        JScrollPane groupPane = new JScrollPane(groupList);
        groupPane.setPreferredSize(new Dimension(GROUPS_WIDTH, 0));
        content.add(groupPane, BorderLayout.WEST);
        JScrollPane camoPane = new JScrollPane(camoList, ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS,
              ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        camoPane.getVerticalScrollBar().setUnitIncrement(CELL.height / 2);
        content.add(camoPane, BorderLayout.CENTER);
        content.add(createPreviewPanel(oldPreview), BorderLayout.EAST);
        content.add(createButtons(), BorderLayout.SOUTH);
        setContentPane(content);

        // closes the window with the Escape key
        getRootPane().registerKeyboardAction(event -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
              JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().setDefaultButton(applyButton);
        setSize(SIZE);
        setLocationRelativeTo(parent);
        // the scroll pane needs its size before it can show the camouflage of today
        validate();
        showCamo(originalCamo);
    }

    @Override
    public void dispose() {
        pictures.close();
        super.dispose();
    }

    /** @return some units of the player with different pictures, or a default unit for an empty hangar */
    private List<Entity> findUnits() {
        Map<String, Entity> units = new LinkedHashMap<>();
        for (CUnit unit : new ArrayList<>(client.getPlayer().getHangar())) {
            if ((unit.getEntity() != null) && (units.size() < PREVIEW_UNITS)) {
                units.putIfAbsent(unit.getEntity().getChassis(), unit.getEntity());
            }
        }
        return units.isEmpty() ? List.of(UnitUtils.createOMG()) : List.copyOf(units.values());
    }

    private void setUpGroups() {
        DefaultListModel<Group> groups = new DefaultListModel<>();
        groups.addElement(new Group("", catalog.camos().size()));
        catalog.getGroups().forEach((name, count) -> groups.addElement(new Group(name, count)));
        groupList.setModel(groups);
        groupList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        String group = CamoCatalog.getGroup(originalCamo);
        groupList.setSelectedIndex(0);
        for (int index = 0; index < groups.size(); index++) {
            if (groups.get(index).name().equals(group)) {
                groupList.setSelectedIndex(index);
            }
        }
        groupList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !groupList.isSelectionEmpty()) {
                // the search looks into all groups, so a click on a group ends it
                searchField.setText("");
                showCamos();
            }
        });
    }

    private void setUpCamos() {
        camoList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        camoList.setLayoutOrientation(JList.HORIZONTAL_WRAP);
        camoList.setVisibleRowCount(-1);
        camoList.setFixedCellWidth(CELL.width);
        camoList.setFixedCellHeight(CELL.height);
        camoList.setCellRenderer(new CamoRenderer());
        camoList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && (camoList.getSelectedValue() != null)) {
                choose(camoList.getSelectedValue());
            }
        });
        camoList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                int index = camoList.locationToIndex(event.getPoint());
                if ((event.getClickCount() == 2) && SwingUtilities.isLeftMouseButton(event) && (index >= 0)
                          && camoList.getCellBounds(index, index).contains(event.getPoint())) {
                    apply();
                }
            }
        });
        showCamos();
    }

    private JPanel createSearchPanel() {
        searchField.putClientProperty("JTextField.placeholderText", MESSAGES.getString("search"));
        searchField.putClientProperty("JTextField.showClearButton", true);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                showCamos();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                showCamos();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                showCamos();
            }
        });
        JPanel panel = new JPanel(new BorderLayout(GAP, 0));
        panel.add(searchField, BorderLayout.CENTER);
        panel.add(countLabel, BorderLayout.EAST);
        return panel;
    }

    private JPanel createPreviewPanel(CamoPreview oldPreview) {
        JPanel headings = new JPanel(new GridLayout(1, 2, GAP, 0));
        headings.add(WindowParts.createHeading(MESSAGES.getString("oldCamo")));
        headings.add(WindowParts.createHeading(MESSAGES.getString("newCamo")));
        JPanel units = new JPanel(new GridLayout(1, 2, GAP, 0));
        units.add(oldPreview);
        units.add(newPreview);
        JPanel names = new JPanel(new GridLayout(2, 1));
        titleLabel.putClientProperty("FlatLaf.styleClass", "h4");
        names.add(titleLabel);
        names.add(groupLabel);

        JPanel panel = new JPanel(new BorderLayout(0, GAP));
        panel.setBorder(WindowParts.createFrame(GAP));
        panel.add(headings, BorderLayout.NORTH);
        panel.add(units, BorderLayout.CENTER);
        panel.add(names, BorderLayout.SOUTH);
        // long names must not change the width
        panel.setPreferredSize(new Dimension((2 * oldPreview.getPreferredSize().width) + (4 * GAP), 0));
        return panel;
    }

    private JPanel createButtons() {
        JButton noneButton = new JButton(MESSAGES.getString("none"));
        noneButton.addActionListener(event -> {
            camoList.clearSelection();
            choose(Camouflage.NO_CAMOUFLAGE);
        });
        applyButton.addActionListener(event -> apply());
        JButton cancelButton = new JButton(MESSAGES.getString("cancel"));
        cancelButton.addActionListener(event -> dispose());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, GAP, 0));
        right.add(applyButton);
        right.add(cancelButton);
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(noneButton, BorderLayout.WEST);
        panel.add(right, BorderLayout.EAST);
        return panel;
    }

    /** Shows the pictures of the chosen group, or those that the player looks for. */
    private void showCamos() {
        Group group = groupList.getSelectedValue();
        List<String> found = catalog.find((group == null) ? "" : group.name(), searchField.getText());
        DefaultListModel<String> model = new DefaultListModel<>();
        model.addAll(found);
        camoList.setModel(model);
        camoList.setSelectedValue(chosenCamo, false);
        countLabel.setText(MessageFormat.format(MESSAGES.getString("count"), found.size()));
    }

    private void showCamo(String camo) {
        camoList.setSelectedValue(camo, true);
        groupList.ensureIndexIsVisible(groupList.getSelectedIndex());
        choose(camo);
    }

    private void choose(String camo) {
        chosenCamo = camo;
        boolean isNone = camo.equals(Camouflage.NO_CAMOUFLAGE);
        titleLabel.setText(isNone ? MESSAGES.getString("none") : CamoCatalog.getTitle(camo));
        titleLabel.setToolTipText(titleLabel.getText());
        int end = camo.lastIndexOf('/');
        groupLabel.setText((end < 0) ? " " : camo.substring(0, end).replace("/", " / "));
        newPreview.setCamo(loadPicture(camo));
        applyButton.setEnabled(!camo.equals(originalCamo));
    }

    private @Nullable BufferedImage loadPicture(String camo) {
        return (camo.isBlank() || camo.equals(Camouflage.NO_CAMOUFLAGE)) ? null : pictures.load(camo);
    }

    /** Saves the chosen camouflage and shows the units in it. */
    private void apply() {
        if (!chosenCamo.equals(originalCamo)) {
            client.getConfig().setParam("UNIT_CAMO", chosenCamo);
            client.getConfig().saveConfig();
            client.setConfig();

            client.getConfig().loadImage(GUIClientConfig.CAMO_PATH + chosenCamo, "CAMO", CamoPictures.WIDTH,
                  CamoPictures.HEIGHT);
            client.getMainFrame().getMainPanel().selectFirstTab();
            client.getMainFrame().getMainPanel().getHQPanel().reinitialize();
        }
        dispose();
    }

    /** Draws one camouflage with its name below it. */
    private class CamoRenderer extends DefaultListCellRenderer {
        @Serial
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
              boolean cellHasFocus) {
            String camo = (String) value;
            super.getListCellRendererComponent(list, CamoCatalog.getTitle(camo), index, isSelected, cellHasFocus);
            BufferedImage picture = pictures.get(camo);
            // an empty picture keeps the place of one that is not loaded yet
            setIcon(new ImageIcon((picture == null)
                                        ? new BufferedImage(CamoPictures.WIDTH, CamoPictures.HEIGHT, BufferedImage.TYPE_INT_ARGB)
                                        : picture));
            setHorizontalAlignment(CENTER);
            setHorizontalTextPosition(CENTER);
            setVerticalTextPosition(BOTTOM);
            setToolTipText(camo);
            return this;
        }
    }
}
