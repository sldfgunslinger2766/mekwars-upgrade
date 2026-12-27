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

/*
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 * Original author Helge Richter (McWizard)
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */
package mekwars.common.gui.dialogs;

import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.util.HashMap;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import mekwars.common.I18N.I18NMessages;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.UnitDetails;
import mekwars.common.gui.dialogs.buildtableviewer.BuildTable;
import mekwars.common.gui.dialogs.buildtableviewer.BuildTableEntry;
import mekwars.common.gui.dialogs.buildtableviewer.BuildTableViewer;
import mekwars.common.gui.dialogs.buildtableviewer.SelectorPanel;
import mekwars.common.util.UnitUtils;

/**
 * A JPanel containing a table representing a BuildTable.
 * <p>
 * This panel is the display half of the "build table viewer" tool: it works together with a
 * {@link SelectorPanel} (which lets the user pick a faction/weight/type combination) and a
 * {@link BuildTableViewer} (the parent container) to show which units can be randomly rolled
 * for a given faction/weight/unit-type build table, and lets the user drill into an individual
 * unit's stats by double-clicking a row.
 * <p>
 * As on the server, the Common table is shown for a faction that has no table of its own. A table is read when it is
 * first shown, and kept in {@link #tables}.
 * <p>
 * Tables that do not belong to a faction, for example Contest_Light.txt, cannot be selected.
 *
 * @author Spork
 *
 */
public class TablePanel extends JPanel implements ActionListener {
    @Serial
    private static final long serialVersionUID = 1348587767892438630L;
    private static final I18NMessages MESSAGES = new I18NMessages(TablePanel.class);
    /** The name of the tables for factions without their own. */
    private static final String COMMON = "Common";
    /** Combo boxes for choosing faction/weight class/unit type; this panel listens to it. */
    private final SelectorPanel selector;
    /** The parent viewer, refreshed after the displayed table changes. */
    private final BuildTableViewer viewer;
    /** The client, used to look up known factions and to show unit-detail windows. */
    private final IClient client;

    /** Cache of every loaded build table, keyed by its generated file name (e.g. "Faction_Light.txt"). */
    private final HashMap<String, BuildTable> tables = new HashMap<>();

    /** Panel that currently holds the visible table/unit view; swapped out on each selection change. */
    private JPanel displayPanel = new JPanel();

    /**
     * Build a TablePanel containing a table representing a BuildTable
     *
     * @param buildTableViewer the BuildTableViewer itself
     * @param selectorPanel    the SelectorPanel containing the faction/type/weight JCombos
     * @param iClient          the client
     */
    public TablePanel(BuildTableViewer buildTableViewer, SelectorPanel selectorPanel, IClient iClient) {
        viewer = buildTableViewer;
        selector = selectorPanel;
        client = iClient;
        selector.addActionListener(this);

        add(displayPanel);
        selector.setDefaultSelectedFaction(client.getPlayer().getHouse());
    }

    /**
     * The Selector changed, so display the new table.
     * <p>
     * Looks up the currently selected faction/weight/type combination's cached
     * {@link BuildTable}, swaps out {@link #displayPanel} for a fresh panel containing that
     * table, or that of the Common table if the faction has none.
     * Finally asks the parent {@link BuildTableViewer} to refresh.
     */
    @Override
    public void actionPerformed(ActionEvent actionEvent) {
        String faction = selector.getSelectedFaction();
        BuildTable ownTable = getBuildTable(faction);
        // the server uses the Common table then
        BuildTable buildTable = ownTable.isUsed() ? ownTable : getBuildTable(COMMON);

        remove(displayPanel);

        displayPanel = new JPanel(new BorderLayout(0, 5));
        if (buildTable.isUsed()) {
            if (buildTable != ownTable) {
                displayPanel.add(new JLabel(MESSAGES.getString("usesCommon", faction)), BorderLayout.NORTH);
            }
            JScrollPane pane = new JScrollPane(buildTable.getTable());
            pane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            displayPanel.add(pane, BorderLayout.CENTER);
        } else {
            displayPanel.add(new JLabel(MESSAGES.getString("unused")), BorderLayout.CENTER);
        }

        add(displayPanel);
        this.revalidate();
        viewer.refresh();
    }

    /**
     * The user double-clicked an entry. Either display the selected table or the selected unit.
     * <p>
     * A table is selected in the {@link SelectorPanel}. A unit opens a
     * window with its values. A unit that does not exist shows the placeholder of
     * {@link UnitUtils#createEntity(String)}.
     *
     * @param tableEntry the entry
     */
    private void actOnEntry(BuildTableEntry tableEntry) {
        if (tableEntry.getType() == BuildTableEntry.ENTRY_TYPE_TABLE) {
            // Table
            selector.setSelectedFaction(tableEntry.getEntry());
        } else {
            // Unit
            // the file name also finds units whose name in the game is different
            UnitDetails.show(client.getMainFrame(), UnitUtils.createEntity(tableEntry.getEntry().trim()));
        }
    }

    /** @return the table of a faction for the selected weight class and type */
    private BuildTable getBuildTable(String faction) {
        return tables.computeIfAbsent(selector.getSelectionString(faction), fileName -> {
            BuildTable buildTable = new BuildTable(fileName);
            buildTable.loadTable();
            buildTable.getTable().addMouseListener(new EntryOpener(buildTable));
            return buildTable;
        });
    }

    /** Opens the entry of a table that is double-clicked. */
    private class EntryOpener extends MouseAdapter {
        private final BuildTable buildTable;

        private EntryOpener(BuildTable buildTable) {
            this.buildTable = buildTable;
        }

        @Override
        public void mouseClicked(MouseEvent mouseEvent) {
            int row = buildTable.getTable().getSelectedRow();
            if ((mouseEvent.getClickCount() == 2) && (row >= 0)) {
                actOnEntry(buildTable.getEntryAt(row));
            }
        }
    }
}
