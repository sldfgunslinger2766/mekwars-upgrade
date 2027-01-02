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

package mekwars.common.gui.panels;

import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableColumnModel;

import megamek.codeUtilities.MathUtility;
import megamek.common.units.Entity;
import mekwars.common.Unit;
import mekwars.common.campaign.CPersonalPilotQueues.QueuedPilot;
import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.PlayerContractInfo;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.gui.SupportPrices;

/**
 * The tab that shows the player's pilots, with their skills, special abilities, experience and current unit: those in the
 * personal queue, who wait for a unit, and those in the units that take pilots from this queue. Crews of vehicles and
 * infantry are not listed, because they stay with their unit. The player can sort the table by each column.
 */
public class PersonnelPanel extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;

    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.gui.panels.PersonnelPanel");

    private static final int GAP = 4;
    private static final int ABILITIES_WIDTH = 300;
    private static final int NAME_WIDTH = 160;
    private static final int ASSIGNED_TO_WIDTH = 200;
    private static final int WEIGHT_CLASS_WIDTH = 100;

    private final transient IClient client;
    private final PilotTableModel pilotTableModel = new PilotTableModel();
    private final JLabel summary = new JLabel();

    /**
     * Creates the panel with the pilots that the client knows now. Call {@link #refresh()} when they change.
     *
     * @param client the client whose player owns the pilots
     */
    public PersonnelPanel(IClient client) {
        super(new BorderLayout());
        this.client = client;

        JTable pilotTable = new JTable(pilotTableModel);
        pilotTable.setAutoCreateRowSorter(true);
        pilotTable.setFillsViewportHeight(true);
        DefaultTableCellRenderer numberRenderer = new DefaultTableCellRenderer();
        numberRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        pilotTable.setDefaultRenderer(Integer.class, numberRenderer);
        TableColumnModel columns = pilotTable.getColumnModel();
        columns.getColumn(Column.NAME.ordinal()).setPreferredWidth(NAME_WIDTH);
        columns.getColumn(Column.ASSIGNED_TO.ordinal()).setPreferredWidth(ASSIGNED_TO_WIDTH);
        columns.getColumn(Column.WEIGHT_CLASS.ordinal()).setPreferredWidth(WEIGHT_CLASS_WIDTH);
        columns.getColumn(Column.WEIGHT_CLASS.ordinal()).setCellRenderer(new WeightClassRenderer());
        columns.getColumn(Column.ABILITIES.ordinal()).setPreferredWidth(ABILITIES_WIDTH);
        columns.getColumn(Column.ABILITIES.ordinal()).setCellRenderer(new AbilitiesRenderer());

        summary.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        pilotTable.addMouseListener(new HealingMenu(pilotTable));
        add(summary, BorderLayout.NORTH);
        add(new JScrollPane(pilotTable), BorderLayout.CENTER);
        refresh();
    }

    /**
     * @param mnemonic the letter that selects the tab together with Alt
     *
     * @return the tooltip of the tab
     */
    static String getTabTooltip(String mnemonic) {
        return MessageFormat.format(MESSAGES.getString("tab.tooltip"), mnemonic);
    }

    /**
     * Shows the pilots whom the player has now. Must be called in the event thread of Swing.
     */
    public final void refresh() {
        CPlayer player = client.getPlayer();
        List<QueuedPilot> queuedPilots = player.getPersonalPilotQueue().getAllPilots();
        List<PilotRow> rows = createRows(queuedPilots, new ArrayList<>(player.getHangar()));
        pilotTableModel.setPilots(rows);

        boolean usesQueues = Boolean.parseBoolean(client.getServerConfigs("AllowPersonalPilotQueues"));
        int queued = queuedPilots.size();
        String messageKey = ((queued == 0) && !usesQueues) ? "summary.disabled" : "summary.pilots";
        summary.setText(MessageFormat.format(MESSAGES.getString(messageKey), queued, rows.size() - queued));
    }

    /**
     * @param queuedPilots the pilots who wait for a unit
     * @param units        all units of the player
     *
     * @return the rows of the table: first the waiting pilots, then those in units
     */
    static List<PilotRow> createRows(List<QueuedPilot> queuedPilots, List<CUnit> units) {
        List<PilotRow> rows = new ArrayList<>();
        int position = 0;
        QueuedPilot previous = null;
        for (QueuedPilot queued : queuedPilots) {
            boolean isSameQueue = (previous != null) && (previous.unitType() == queued.unitType())
                                        && (previous.weightClass() == queued.weightClass());
            position = isSameQueue ? (position + 1) : 0;
            rows.add(new PilotRow(queued.pilot(),
                  queued.unitType(),
                  queued.weightClass(),
                  MESSAGES.getString("assignedTo.none"),
                  String.join("#", "barracks", String.valueOf(queued.unitType()), String.valueOf(queued.weightClass()),
                        String.valueOf(position))));
            previous = queued;
        }
        for (CUnit unit : units) {
            if (unit.isSinglePilotUnit() && !unit.hasVacantPilot()) {
                rows.add(new PilotRow(unit.getPilot(), unit.getType(), unit.getWeightClass(), describe(unit),
                      "unit#" + unit.getId()));
            }
        }
        return rows;
    }

    /** Names a unit with its ID, because a player can have several of the same model. */
    private static String describe(CUnit unit) {
        Entity entity = unit.getEntity();
        String name = (entity == null) ? "" : String.format("%s %s", entity.getChassis(), entity.getModel()).trim();
        return MessageFormat.format(MESSAGES.getString("assignedTo.unit"), name, Integer.toString(unit.getId()));
    }

    /** Offers to heal the pilot under the mouse if players pay for it. */
    private final class HealingMenu extends MouseAdapter {
        private final JTable table;

        HealingMenu(JTable table) {
            this.table = table;
        }

        @Override
        public void mousePressed(MouseEvent event) {
            show(event);
        }

        @Override
        public void mouseReleased(MouseEvent event) {
            show(event);
        }

        private void show(MouseEvent event) {
            int row = table.rowAtPoint(event.getPoint());
            if (!event.isPopupTrigger() || (row < 0)) {
                return;
            }
            PilotRow selected = pilotTableModel.getPilot(table.convertRowIndexToModel(row));
            SupportPrices prices = SupportPrices.find(client);
            int wounds = selected.pilot().getHits();
            if (!prices.hasPrices() || (wounds <= 0)) {
                return;
            }
            JPopupMenu menu = new JPopupMenu();
            JMenuItem item = new JMenuItem(prices.getHealingText(Crew.MEK_PILOT, wounds, selected.unitId()));
            // without a price: the queue can have changed, so the server names the pilot first
            item.addActionListener(action -> client.sendChat(
                  IClient.CAMPAIGN_PREFIX + "c healpilot#" + selected.place()));
            menu.add(item);
            menu.show(table, event.getX(), event.getY());
        }
    }

    /**
     * One pilot of the player.
     *
     * @param pilot       the pilot
     * @param unitType    the type of the unit, or the type that the pilot waits for
     * @param weightClass the weight class of the unit, or the one that the pilot waits for
     * @param assignedTo  the unit of the pilot, as the player sees it
     * @param place       where the command for healing finds the pilot
     */
    record PilotRow(Pilot pilot, int unitType, int weightClass, String assignedTo, String place) {
        /** @return the number of the unit, or {@link PlayerContractInfo#NO_UNIT} for a pilot in the barracks */
        private int unitId() {
            String prefix = "unit#";
            return place.startsWith(prefix) ? MathUtility.parseInt(place.substring(prefix.length()), PlayerContractInfo.NO_UNIT)
                         : PlayerContractInfo.NO_UNIT;
        }
    }

    /** The columns of the table, in their order. */
    enum Column {
        NAME("column.name", String.class),
        ASSIGNED_TO("column.assignedTo", String.class),
        UNIT_TYPE("column.unitType", String.class),
        WEIGHT_CLASS("column.weightClass", Integer.class),
        GUNNERY("column.gunnery", Integer.class),
        PILOTING("column.piloting", Integer.class),
        ABILITIES("column.abilities", String.class),
        EXPERIENCE("column.experience", Integer.class),
        WOUNDS("column.wounds", Integer.class);

        private final String titleKey;
        private final Class<?> valueClass;

        Column(String titleKey, Class<?> valueClass) {
            this.titleKey = titleKey;
            this.valueClass = valueClass;
        }
    }

    /** The pilots as a table with one row for each. */
    static class PilotTableModel extends AbstractTableModel {
        @Serial
        private static final long serialVersionUID = 1L;

        private transient List<PilotRow> pilots = List.of();

        /**
         * @param pilots the pilots to show from now on
         */
        void setPilots(List<PilotRow> pilots) {
            this.pilots = List.copyOf(pilots);
            fireTableDataChanged();
        }

        PilotRow getPilot(int row) {
            return pilots.get(row);
        }

        @Override
        public int getRowCount() {
            return pilots.size();
        }

        @Override
        public int getColumnCount() {
            return Column.values().length;
        }

        @Override
        public String getColumnName(int column) {
            return MESSAGES.getString(Column.values()[column].titleKey);
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return Column.values()[column].valueClass;
        }

        @Override
        public Object getValueAt(int row, int column) {
            PilotRow pilotRow = pilots.get(row);
            Pilot pilot = pilotRow.pilot();
            return switch (Column.values()[column]) {
                case NAME -> pilot.getName();
                case ASSIGNED_TO -> pilotRow.assignedTo();
                case UNIT_TYPE -> Unit.getTypeClassDesc(pilotRow.unitType());
                case WEIGHT_CLASS -> pilotRow.weightClass();
                case GUNNERY -> pilot.getGunnery();
                case PILOTING -> pilot.getPiloting();
                case ABILITIES -> pilot.getSkillString(false);
                case EXPERIENCE -> pilot.getExperience();
                case WOUNDS -> pilot.getHits();
            };
        }
    }

    /** Shows the name of a weight class. The table has its number, so that light sorts before medium. */
    private static class WeightClassRenderer extends DefaultTableCellRenderer {
        @Serial
        private static final long serialVersionUID = 1L;

        @Override
        protected void setValue(Object value) {
            setText((value instanceof Integer weightClass) ? Unit.getWeightClassDesc(weightClass) : "");
        }
    }

    /** Shows all abilities in the tooltip too, because a long list does not fit into the column. */
    private static class AbilitiesRenderer extends DefaultTableCellRenderer {
        @Serial
        private static final long serialVersionUID = 1L;

        @Override
        protected void setValue(Object value) {
            String abilities = (value == null) ? "" : value.toString();
            setText(abilities);
            setToolTipText(abilities.isEmpty() ? null : abilities);
        }
    }
}
