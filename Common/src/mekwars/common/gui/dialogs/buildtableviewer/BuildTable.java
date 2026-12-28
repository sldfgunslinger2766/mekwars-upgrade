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
package mekwars.common.gui.dialogs.buildtableviewer;

import java.awt.Component;
import java.io.Serial;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;

import mekwars.common.util.BuildTableFile;
import mekwars.common.util.BuildTableLine;

/**
 * A representation of a server-side BuildTable, used to generate the tables shown to users
 *
 * @author Spork
 */
public class BuildTable {
    /** Scroll pane wrapper that the rendered {@link #table} is added into (see {@link #buildPanel()}). */
    private final JScrollPane pane = new JScrollPane();
    /** The standard tables that the server has, or {@code null} if it has not said so. The client keeps old files. */
    private static volatile Set<String> serverTables = null;
    /** Relative weighting of this table's contents when combined with other tables (not yet used — see {@link #setWeight}). */
    private double weight = 0.0;
    /** The table's contents, keyed by entry text (unit/table name); see {@link BuildTableEntry}. */
    private HashMap<String, BuildTableEntry> entries = new HashMap<>();
    /** The entries in the order of the rows of {@link #table}. */
    private List<BuildTableEntry> sortedEntries = List.of();
    /** The build table's file name (e.g. "House_Assault.txt"), also used as its on-disk lookup key. */
    private String name = "";
    /** The rendered Swing table, built lazily by {@link #buildPanel()} once {@link #loadTable()} succeeds. */
    private JTable table = new JTable();
    /** Whether {@link #loadTable()} successfully found and loaded a build table file for {@link #name}. */
    private boolean isUsed;

    /**
     * Constructor with no arguments.  Everything must be set after the fact
     */
    public BuildTable() {

    }

    /**
     * Constructor with only the name
     *
     * @param name the name to set
     */
    public BuildTable(String name) {
        this.name = name;
    }

    /**
     * Sets which standard tables the server has. Other files are left over from earlier and not shown.
     *
     * @param fileNames the file names
     */
    public static void setServerTables(Collection<String> fileNames) {
        // the server can run on Windows, where the case of file names does not matter
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        names.addAll(fileNames);
        serverTables = names;
    }

    /**
     * Get the name of the build table
     *
     * @return the name of the build table
     */
    public String getName() {
        return name;
    }

    /**
     * Set the name of the build table
     *
     * @param name the name to set
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Get the table weight
     *
     * @return the table weight (double)
     */
    public double getWeight() {
        return weight;
    }

    /**
     * Set the build table weight.  Not used yet, but when I do recursed build tables, it will
     *
     * @param weight How strongly the contents play into overall percentages
     */
    public void setWeight(double weight) {
        this.weight = weight;
    }

    /**
     * @return {@code true} if the server has this table
     */
    public boolean isUsed() {
        return isUsed;
    }

    /**
     * Get the actual table.
     *
     * @return the table; empty if {@link #isUsed()} is {@code false}
     */
    public JTable getTable() {
        return table;
    }

    /**
     * Get the BuildTableEntries
     *
     * @return the entries
     */
    public java.util.HashMap<String, BuildTableEntry> getEntries() {
        return entries;
    }

    /**
     * Get the entry in a row of the table
     *
     * @param row the row of the table that {@link #getTable()} returns
     *
     * @return the entry
     */
    public BuildTableEntry getEntryAt(int row) {
        return sortedEntries.get(row);
    }

    /**
     * Manually set the lines of the build table
     *
     * @param entries the BuildTableEntries
     */
    public void setEntries(java.util.HashMap<String, BuildTableEntry> entries) {
        this.entries = entries;
    }

    /**
     * Load the table from disk.  Please note this currently only does standard, not reward or rare
     */
    public void loadTable() {
        //TODO: Make it read from reward and rare

        if (name.isEmpty()) {
            return;
        }
        if (!name.endsWith(".txt")) {
            return;
        }

        Set<String> knownTables = serverTables;
        if ((knownTables != null) && !knownTables.contains(name)) {
            return;
        }

        String fileName = String.format("./data/buildtables/standard/%s", name);

        try {
            for (BuildTableLine line : BuildTableFile.read(Path.of(fileName)).lines()) {
                int type = line.isTable() ? BuildTableEntry.ENTRY_TYPE_TABLE : BuildTableEntry.ENTRY_TYPE_UNIT;
                addEntry(new BuildTableEntry(type, line.weight(), line.name()));
            }
            buildPanel();
            isUsed = true;
        } catch (java.io.IOException e) {
            isUsed = false;
        }
    }

    /**
     * Add an entry to the Map
     *
     * @param entry the BuildTableEntry to add
     */
    public void addEntry(BuildTableEntry entry) {
        if (!entries.containsKey(entry.getEntry())) {
            entries.put(entry.getEntry(), entry);
        } else {
            int chance = entry.getChance();
            chance += entries.get(entry.getEntry()).getChance();
            entries.get(entry.getEntry()).setChance(chance);
        }
    }

    /**
     * Builds the JPanel containing the table
     */
    private void buildPanel() {
        String[] columns = new String[] { "Chance", "Entry" };

        sortedEntries = List.copyOf(getSortedTable().values());

        Object[][] data = new Object[sortedEntries.size()][2];

        int row = 0;
        for (BuildTableEntry entry : sortedEntries) {
            data[row][0] = entry.getChance();
            data[row][1] = entry.getDescription();
            row++;
        }

        table = new JTable(data, columns) {
            @Serial
            private static final long serialVersionUID = 6521858792316925120L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        TableColumn column = table.getColumnModel().getColumn(0);
        column.setPreferredWidth(25);

        column = table.getColumnModel().getColumn(1);

        int maxWidth = 0;
        for (int trow = 0; trow < table.getRowCount(); trow++) {
            TableCellRenderer cellRenderer = table.getCellRenderer(row, 1);
            Component component = table.prepareRenderer(cellRenderer, trow, 1);
            int width = component.getPreferredSize().width + table.getIntercellSpacing().width;
            maxWidth = Math.max(maxWidth, width);
        }
        column.setPreferredWidth(maxWidth + 25);
        pane.add(table);
    }

    /**
     * Get a Map of the table entries, sorted first by type (table, then unit), then by frequency
     *
     * @return the sorted entries
     */
    private Map<String, BuildTableEntry> getSortedTable() {
        return entries.entrySet().stream()
                     .sorted(Map.Entry.comparingByValue())
                     .collect(Collectors.toMap(Map.Entry::getKey,
                           Map.Entry::getValue,
                           (oldValue, ignored) -> oldValue,
                           LinkedHashMap::new));
    }
}
