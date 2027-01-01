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
package mekwars.admin.dialog.serverConfigDialogs;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.Serial;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import mekwars.common.Unit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.pilot.PilotUpgradeCost;
import mekwars.common.campaign.pilot.skills.PilotAbility;

/**
 * The table with the chance, or the price, of the abilities that only MegaMek has rules for, for every unit type, and
 * what they add to the battle value. The older skills are on the page "Pilot Skills".
 * The name of each field is that of its setting, so that the dialogs with
 * the table can fill and save it.
 */
public class PilotSkillChancesPanel extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;

    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.PilotSkillChancesPanel");
    private static final List<Integer> UNIT_TYPES = List.of(Unit.MEK, Unit.VEHICLE, Unit.INFANTRY, Unit.PROTOMEK,
          Unit.BATTLEARMOR, Unit.AERO);
    private static final List<String> UNIT_TYPE_KEYS = List.of("mek", "vehicle", "infantry", "protoMek", "battleArmor",
          "aero");
    /** The abilities, the unit types and the battle value. */
    private static final int COLUMNS = UNIT_TYPES.size() + 2;
    private static final int HEIGHT = 430;

    private final boolean areAbilitiesForSale;
    private final boolean isPaidWithSupportPoints;

    /**
     * @param client gives the settings of the server. If players buy abilities there, the numbers are prices.
     */
    public PilotSkillChancesPanel(IClient client) {
        super(new GridBagLayout());
        areAbilitiesForSale = Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"));
        isPaidWithSupportPoints = PilotUpgradeCost.isPaidWithSupportPoints(client::getServerConfigs);

        List<JComponent[]> rows = new ArrayList<>();
        for (PilotAbility ability : PilotAbility.sortedByName()) {
            if (ability.hasFlatBattleValue()) {
                rows.add(createRow(ability));
            }
        }

        // the header is a panel of its own so that it stays visible, thus its columns need the widths of the table
        JComponent[] header = createHeader();
        int[] widths = new int[COLUMNS];
        addWidths(widths, header);
        rows.forEach(row -> addWidths(widths, row));

        JPanel table = new JPanel(new GridBagLayout());
        for (int i = 0; i < rows.size(); i++) {
            addRow(table, i, rows.get(i), widths);
        }
        JPanel headerPanel = new JPanel(new GridBagLayout());
        addRow(headerPanel, 0, header, widths);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setColumnHeaderView(headerPanel);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        int scrollBarWidth = scrollPane.getVerticalScrollBar().getPreferredSize().width;
        scrollPane.setPreferredSize(new Dimension(table.getPreferredSize().width + (2 * scrollBarWidth), HEIGHT));
        scrollPane.setMinimumSize(scrollPane.getPreferredSize());
        // the table uses the whole height of the window
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.weighty = 1;
        constraints.fill = GridBagConstraints.VERTICAL;
        constraints.insets = new Insets(5, 5, 5, 5);
        add(scrollPane, constraints);
    }

    private String chooseKey(String chance, String experience, String supportPoints) {
        if (!areAbilitiesForSale) {
            return chance;
        }
        return isPaidWithSupportPoints ? supportPoints : experience;
    }

    private JComponent[] createHeader() {
        JComponent[] header = new JComponent[COLUMNS];
        header[0] = new JLabel(MESSAGES.getString(chooseKey("abilityChance", "abilityPrice", "abilityForSale")));
        for (int i = 0; i < UNIT_TYPES.size(); i++) {
            header[i + 1] = new JLabel(MESSAGES.getString(UNIT_TYPE_KEYS.get(i)), SwingConstants.CENTER);
        }
        header[COLUMNS - 1] = new JLabel(MESSAGES.getString("battleValue"), SwingConstants.CENTER);
        return header;
    }

    /** @return the cells of the row, with {@code null} where the ability has no setting */
    private JComponent[] createRow(PilotAbility ability) {
        String description = ability.getDescription().replace("\n", "<br>");
        JComponent[] row = new JComponent[COLUMNS];
        row[0] = new JLabel(ability.getDisplayName() + " (" + ability.getAbbreviation() + ")");
        row[0].setToolTipText("<html>" + description + "</html>");

        String hint = MESSAGES.getString(chooseKey("chance.toolTip", "price.toolTip", "forSale.toolTip"));
        for (int i = 0; i < UNIT_TYPES.size(); i++) {
            if (ability.getUnitTypes().contains(UNIT_TYPES.get(i))) {
                row[i + 1] = createField(ability.getChanceSetting(UNIT_TYPES.get(i)), hint, ability, description);
            }
        }
        row[COLUMNS - 1] = createField(ability.getBattleValueSetting(),
              MESSAGES.getString("battleValue.toolTip"), ability, description);
        return row;
    }

    private static JTextField createField(String setting, String hint, PilotAbility ability, String description) {
        JTextField field = new JTextField(4);
        field.setName(setting);
        field.setToolTipText("<html>" + MessageFormat.format(hint, ability.getDisplayName()) + "<br><br>" + description
                                   + "</html>");
        return field;
    }

    private static void addWidths(int[] widths, JComponent[] row) {
        for (int column = 0; column < row.length; column++) {
            if (row[column] != null) {
                widths[column] = Math.max(widths[column], row[column].getPreferredSize().width);
            }
        }
    }

    private static void addRow(JPanel panel, int rowIndex, JComponent[] row, int[] widths) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = rowIndex;
        constraints.insets = new Insets(2, 6, 2, 6);
        for (int column = 0; column < row.length; column++) {
            if (row[column] != null) {
                Dimension size = new Dimension(widths[column], row[column].getPreferredSize().height);
                row[column].setPreferredSize(size);
                row[column].setMinimumSize(size);
                constraints.gridx = column;
                panel.add(row[column], constraints);
            }
        }
    }
}
