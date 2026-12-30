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
package mekwars.OperationsEditor.dialog;

import java.awt.Component;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ResourceBundle;
import java.util.StringTokenizer;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import mekwars.common.flags.FlagSet;
import mekwars.common.flags.PlayerFlags;
import mekwars.common.flags.ResultsFlags;
import mekwars.common.gui.ClientTheme;

/**
 * Table with the player flags that an operation sets or requires.
 */
public class FlagTable extends JTable implements ActionListener {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.OperationsEditor.dialog.FlagTable");

    /**
     *
     */
    private static final long serialVersionUID = 1674365115046546502L;
    private PlayerFlags flags;
    private PlayerFlags availableFlags = new PlayerFlags();

    private JPopupMenu popup;

    private Component parent;

    private int flagType = 0;

    /**
     * A Table to store PlayerFlag settings for the operation
     *
     * @param parentObject
     */
    public FlagTable(Component parentObject, int flagType) {
        if (flagType == FlagSet.FLAG_TYPE_PLAYER) {
            flags = new PlayerFlags();
        } else if (flagType == FlagSet.FLAG_TYPE_RESULTS) {
            flags = new ResultsFlags();
        }
        parent = parentObject;
        availableFlags.loadFromDisk();
        this.flagType = flagType;

        String[] cNames = { "Bad FlagType" };
        if (flagType == FlagSet.FLAG_TYPE_PLAYER) {
            cNames = new String[] { "Flag Name", "Value" };
        } else if (flagType == FlagSet.FLAG_TYPE_RESULTS) {
            cNames = new String[] { "Flag Name", "Value", "Apply To Attacker", "Apply To Defender" };
        }

        PFTableModel model = new PFTableModel(cNames);
        this.setModel(model);
        if (flagType == FlagSet.FLAG_TYPE_PLAYER) {
            model.addRow(new Object[] { " ", false });
        } else if (flagType == FlagSet.FLAG_TYPE_RESULTS) {
            model.addRow(new Object[] { " ", false, false, false });
        }

        this.getColumnModel().getColumn(0).setPreferredWidth(200);
        this.getColumnModel().getColumn(1).setPreferredWidth(40);

        if (flagType == FlagSet.FLAG_TYPE_RESULTS) {
            //this.getColumnModel().getColumn(2).setPreferredWidth(40);
            //this.getColumnModel().getColumn(3).setPreferredWidth(40);
        }

        this.setBorder(ClientTheme.createLineBorder());
        this.setVisible(true);

        this.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                maybeShowPopup(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                maybeShowPopup(e);
            }
        });

        popup = new JPopupMenu();
        JMenuItem addItem = new JMenuItem(MESSAGES.getString("add"));
        addItem.setActionCommand("Add");
        addItem.addActionListener(this);
        popup.add(addItem);
        JMenuItem delItem = new JMenuItem(MESSAGES.getString("delete"));
        delItem.setActionCommand("Del");
        delItem.addActionListener(this);
        popup.add(delItem);

    }

    /**
     * Swing does not know the popup menu, so it needs the new theme too.
     */
    @Override
    public void updateUI() {
        super.updateUI();
        // the constructor of the table calls this before there is a menu
        if (popup != null) {
            SwingUtilities.updateComponentTreeUI(popup);
        }
    }

    private void maybeShowPopup(MouseEvent e) {
        if (e.isPopupTrigger()) {
            Point p = e.getPoint();
            int row = this.rowAtPoint(p);
            ListSelectionModel model = this.getSelectionModel();
            model.setSelectionInterval(row, row);
            popup.show(e.getComponent(), e.getX(), e.getY());
        }
    }

    /**
     * Populates the table and the Flag Settings for the operation
     *
     * @param flagSettings
     */
    public void importFlagString(String flagSettings) {
        if (flagSettings == null || flagSettings.trim().length() == 0) {
            return;
        }
        StringTokenizer st = new StringTokenizer(flagSettings, "$");
        while (st.hasMoreTokens()) {
            String el = st.nextToken();
            StringTokenizer element = new StringTokenizer(el, "#");
            String flagName = element.nextToken();
            boolean value = Boolean.parseBoolean(element.nextToken());
            boolean appliesToDefender = false;
            boolean appliesToAttacker = false;
            if (element.hasMoreTokens()) {
                int appliesTo = Integer.parseInt(element.nextToken());
                if (appliesTo >= ResultsFlags.APPLIES_TO_DEFENDER) {
                    appliesToDefender = true;
                    appliesTo -= ResultsFlags.APPLIES_TO_DEFENDER;
                }
                if (appliesTo >= ResultsFlags.APPLIES_TO_ATTACKER) {
                    appliesToAttacker = true;
                }
            }
            if (flagType == FlagSet.FLAG_TYPE_PLAYER) {
                flags.addFlag(flagName, flags.getAvailableID(), value);
            } else if (flagType == FlagSet.FLAG_TYPE_RESULTS) {
                ((ResultsFlags) flags).addFlag(flagName,
                      flags.getAvailableID(),
                      value,
                      appliesToAttacker,
                      appliesToDefender);
            }
            DefaultTableModel model = (DefaultTableModel) this.getModel();
            if (flagType == FlagSet.FLAG_TYPE_PLAYER) {
                model.addRow(new Object[] { flagName, value });
            } else if (flagType == FlagSet.FLAG_TYPE_RESULTS) {
                model.addRow(new Object[] { flagName, value, appliesToAttacker, appliesToDefender });
            }
        }
    }

    /**
     * Returns the operations Flag string
     *
     * @return
     */
    public String exportFlagString() {
        StringBuilder toReturn = new StringBuilder();

        replaceFlagsFromTable();

        for (String flag : flags.getFlagNames()) {
            if (flag.equalsIgnoreCase(" ")) {
                continue;
            }
            toReturn.append(flag);
            toReturn.append("#");
            toReturn.append(Boolean.toString(flags.getFlagStatus(flag)));
            if (flagType == FlagSet.FLAG_TYPE_RESULTS) {
                int appliesTo = 0;
                if (((ResultsFlags) flags).flagAppliesToDefender(flag)) {
                    appliesTo += ResultsFlags.APPLIES_TO_DEFENDER;
                }
                if (((ResultsFlags) flags).flagAppliesToAttacker(flag)) {
                    appliesTo += ResultsFlags.APPLIES_TO_ATTACKER;
                }
                toReturn.append("#");
                toReturn.append(Integer.toString(appliesTo));
                toReturn.append("#");
            }
            toReturn.append("$");
        }
        if (toReturn.toString().trim().length() == 0) {
            return "";
        }
        return toReturn.toString();
    }

    private void replaceFlagsFromTable() {
        if (flagType == FlagSet.FLAG_TYPE_PLAYER) {
            flags = new PlayerFlags();

            for (int i = 0; i < this.getRowCount(); i++) {
                String flagName = (String) this.getValueAt(i, 0);
                if (!flagName.equalsIgnoreCase(" ")) {
                    flags.addFlag(flagName, flags.getAvailableID(), (Boolean) getValueAt(i, 1));
                }
            }
        } else if (flagType == FlagSet.FLAG_TYPE_RESULTS) {
            flags = new ResultsFlags();
            for (int i = 0; i < this.getRowCount(); i++) {
                String flagName = (String) this.getValueAt(i, 0);
                if (!flagName.equalsIgnoreCase(" ")) {
                    ((ResultsFlags) flags).addFlag(flagName,
                          flags.getAvailableID(),
                          (Boolean) getValueAt(i, 1),
                          (Boolean) getValueAt(i, 2),
                          (Boolean) getValueAt(i, 3));
                }
            }
        }
    }

    public void clear() {
        flags.empty();
        PFTableModel model = (PFTableModel) this.getModel();
        for (int i = this.getRowCount() - 1; i >= 0; i--) {
            String flagName = (String) this.getValueAt(i, 0);
            if (!flagName.equalsIgnoreCase(" ")) {
                model.removeRow(i);
            }
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        String command = e.getActionCommand();

        if (command.equalsIgnoreCase("Del")) {
            int row = this.getSelectedRow();
            PFTableModel tableModel = (PFTableModel) getModel();
            tableModel.removeRow(row);
        } else if (command.equalsIgnoreCase("Add")) {
            DefaultTableModel tableModel = (DefaultTableModel) getModel();
            String flagName = (String) JOptionPane.showInputDialog(parent,
                  MESSAGES.getString("addWhichFlag"),
                  MESSAGES.getString("selectAFlag"),
                  JOptionPane.PLAIN_MESSAGE,
                  null,
                  availableFlags.getFlagNames().toArray(),
                  "");
            if (flagName != null) {
                tableModel.addRow(new Object[] { flagName, false, false, false });
            }
        }
    }

    private static class PFTableModel extends DefaultTableModel {

        /**
         *
         */
        private static final long serialVersionUID = -4242279250379540474L;

        public PFTableModel(String[] columnNames) {
            setColumnCount(columnNames.length);
            setColumnIdentifiers(columnNames);
        }

        @SuppressWarnings("unchecked")
        @Override
        public Class getColumnClass(int c) {
            if (c == 0) {
                return String.class;
            }
            if (c >= 1) {
                return Boolean.class;
            }
            return null;
        }

        @Override
        public void addRow(Object[] rowData) {
            if (this.getRowCount() == 1 && this.getValueAt(0, 0).equals(" ")) {
                this.removeInitialRow();
            }
            super.addRow(rowData);
        }

        private void removeInitialRow() {
            super.removeRow(0);
        }

        @Override
        public void removeRow(int row) {
            super.removeRow(row);
            if (this.getRowCount() == 0) {
                this.addRow(new Object[] { " ", false });
            }
        }

        @Override
        public boolean isCellEditable(int row, int col) {
            if (col == 0) {
                return false;
            } else {
                return true;
            }
        }


    }
}
