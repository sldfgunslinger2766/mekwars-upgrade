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
package mekwars.common.gui.panels;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.StartForceRules;
import mekwars.common.chaos.StartForceRules.Line;
import mekwars.common.chaos.StartForceRules.StartUnit;
import mekwars.common.chaos.StartForceState;
import mekwars.common.chaos.StartForceText;

/**
 * Shows the force that a player chooses for the start of the Chaos Campaign, next to the units that are possible: its limits
 * with what is used of them, the units that the player has taken, and the button that ends the choice. The server decides.
 */
public final class StartForcePanel extends JPanel {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.panels.StartForcePanel");
    private static final int UPDATE_MILLISECONDS = 400;

    private final transient IClient client;
    private final transient Runnable closing;
    private final transient Timer timer = new Timer(UPDATE_MILLISECONDS, event -> update());
    private final DefaultTableModel limits = new DefaultTableModel(0, 2) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final DefaultListModel<Choice> units = new DefaultListModel<>();
    private final JList<Choice> unitList = new JList<>(units);
    private transient List<Line> lines = List.of();
    private transient List<Integer> shownUnits = List.of();
    private transient StartForceState shownState;

    /** A unit in the list. */
    private record Choice(int id, String name, int battleValue) {}

    /**
     * @param client  the client
     * @param closing closes the window after the choice has ended
     */
    public StartForcePanel(IClient client, Runnable closing) {
        super(new BorderLayout(0, 8));
        this.client = client;
        this.closing = closing;
        setBorder(BorderFactory.createEmptyBorder(20, 0, 20, 20));
        setPreferredSize(new Dimension(370, 500));

        limits.setColumnIdentifiers(new Object[] { MESSAGES.getString("limit"), MESSAGES.getString("used") });
        JTable table = new JTable(limits);
        table.setDefaultRenderer(Object.class, new LimitRenderer());
        table.setRowSelectionAllowed(false);
        JScrollPane limitPane = new JScrollPane(table);
        limitPane.setPreferredSize(new Dimension(350, 190));
        add(limitPane, BorderLayout.NORTH);

        unitList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        unitList.setCellRenderer(new ChoiceRenderer());
        JScrollPane unitPane = new JScrollPane(unitList);
        unitPane.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("yourForce")));
        add(unitPane, BorderLayout.CENTER);

        JButton giveBack = new JButton(MESSAGES.getString("giveBack"));
        giveBack.addActionListener(event -> giveBack());
        JButton ready = new JButton(MESSAGES.getString("ready"));
        ready.addActionListener(event -> finish());
        JPanel buttons = new JPanel(new FlowLayout());
        buttons.add(giveBack);
        buttons.add(ready);
        add(buttons, BorderLayout.SOUTH);
        update();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        timer.start();
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    /** Shows the units and limits again if the server has changed them. */
    void update() {
        StartForceState state = client.getPlayer().getStartForce();
        if (!state.isOpen()) {
            if (shownState != null) {
                timer.stop();
                closing.run();
            }
            return;
        }
        List<CUnit> hangar = List.copyOf(client.getPlayer().getHangar());
        List<Integer> ids = hangar.stream().map(CUnit::getId).toList();
        if (state.equals(shownState) && ids.equals(shownUnits)) {
            return;
        }
        shownState = state;
        shownUnits = ids;

        StartForceRules rules = new ChaosRules(client::getServerConfigs)
                                      .getStartForceRules(client.getPlayer().getMyHouse().isClan());
        Set<Integer> fromOthers = state.fromOthers();
        List<StartUnit> force = new ArrayList<>();
        units.clear();
        for (CUnit unit : hangar) {
            StartUnit assessed = rules.assess(unit.getEntity(), fromOthers.contains(unit.getId()));
            force.add(assessed);
            units.addElement(new Choice(unit.getId(), (assessed.chassis() + " " + assessed.model()).strip(),
                  assessed.battleValue()));
        }
        lines = rules.getLines(force);
        limits.setRowCount(0);
        lines.forEach(line -> limits.addRow(new Object[] { StartForceText.getName(line), StartForceText.getNumbers(line) }));
    }

    private void giveBack() {
        Choice choice = unitList.getSelectedValue();
        if (choice != null) {
            client.sendChat(IClient.CAMPAIGN_PREFIX + "c soldeleteunit#" + choice.id());
        }
    }

    private void finish() {
        String question = MessageFormat.format(MESSAGES.getString("ready.question"), units.size());
        int answer = JOptionPane.showConfirmDialog(this, question, MESSAGES.getString("ready"), JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            client.sendChat(IClient.CAMPAIGN_PREFIX + "c startforce#ready");
        }
    }

    /** Shows what the force does not reach or exceeds in bold, so that it does not depend on colors. */
    private final class LimitRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
              int row, int column) {
            Component cell = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            boolean isKept = (row >= lines.size()) || lines.get(row).isKept();
            cell.setFont(table.getFont().deriveFont(isKept ? Font.PLAIN : Font.BOLD));
            return cell;
        }
    }

    /** Shows the name and BV of a unit. */
    private static final class ChoiceRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
              boolean hasFocus) {
            Choice choice = (Choice) value;
            String text = MessageFormat.format(MESSAGES.getString("unit"), choice.name(), choice.battleValue());
            return super.getListCellRendererComponent(list, text, index, isSelected, hasFocus);
        }
    }
}
