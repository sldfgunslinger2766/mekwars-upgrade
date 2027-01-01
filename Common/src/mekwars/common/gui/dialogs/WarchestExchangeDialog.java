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

package mekwars.common.gui.dialogs;

import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.Serial;
import java.text.MessageFormat;
import java.util.ResourceBundle;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import mekwars.common.campaign.WarchestInfo;
import mekwars.common.campaign.clientutils.protocol.IClient;

/** The form in which a player exchanges warchest points (WP) for support points (SP), or back if the server allows it. */
public class WarchestExchangeDialog extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;

    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.gui.dialogs.WarchestExchangeDialog");

    private final transient WarchestInfo warchest;
    private final int supportPoints;
    private final JRadioButton toSupportButton = new JRadioButton(MESSAGES.getString("toSupport"), true);
    private final JRadioButton toWarchestButton = new JRadioButton(MESSAGES.getString("toWarchest"));
    private final JSpinner pointsSpinner = new JSpinner();
    private final JLabel resultLabel = new JLabel();

    /**
     * @param warchest      the WP of the player and the rates
     * @param supportPoints the SP of the player
     */
    public WarchestExchangeDialog(WarchestInfo warchest, int supportPoints) {
        super(new GridBagLayout());
        this.warchest = warchest;
        this.supportPoints = supportPoints;

        ButtonGroup group = new ButtonGroup();
        group.add(toSupportButton);
        group.add(toWarchestButton);
        toSupportButton.addActionListener(event -> updateLimit());
        toWarchestButton.addActionListener(event -> updateLimit());
        pointsSpinner.addChangeListener(event -> updateResult());

        addRow(0, new JLabel(format("balance", warchest.warchestPoints(), supportPoints)), null);
        addRow(1, new JLabel(format("rate", warchest.ratePercent())), null);
        addRow(2, new JLabel(format("left", warchest.left())), null);
        if (warchest.returnRatePercent() > 0) {
            addRow(3, toSupportButton, null);
            addRow(4, toWarchestButton, null);
        }
        addRow(5, new JLabel(MESSAGES.getString("points")), pointsSpinner);
        addRow(6, resultLabel, null);
        updateLimit();
    }

    private void addRow(int row, JComponent first, JComponent second) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = row;
        constraints.anchor = GridBagConstraints.LINE_START;
        constraints.insets = new Insets(3, 3, 3, 3);
        constraints.gridwidth = (second == null) ? 2 : 1;
        add(first, constraints);
        if (second != null) {
            constraints.weightx = 1;
            add(second, constraints);
        }
    }

    private static String format(String key, Object... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), arguments);
    }

    private void updateLimit() {
        int most = toSupportButton.isSelected() ? warchest.getMostToSupport() : warchest.getMostToWarchest(supportPoints);
        pointsSpinner.setModel(new SpinnerNumberModel(most, Math.min(1, most), most, 1));
        pointsSpinner.setEnabled(most > 0);
        updateResult();
    }

    private void updateResult() {
        resultLabel.setText(format(toSupportButton.isSelected() ? "get" : "pay", getSupportPoints()));
    }

    private int getPoints() {
        return (Integer) pointsSpinner.getValue();
    }

    private int getSupportPoints() {
        return toSupportButton.isSelected() ? warchest.toSupportPoints(getPoints()) : warchest.getReturnPrice(getPoints());
    }

    /**
     * @return the command for the server without the prefix, or an empty text if there is nothing to exchange
     */
    String getCommand() {
        if (getPoints() < 1) {
            return "";
        }
        return "exchangepoints#" + (toSupportButton.isSelected() ? "support" : "warchest") + "#" + getPoints() + "#"
                     + getSupportPoints();
    }

    /**
     * Asks the player what to exchange and sends it to the server.
     *
     * @param parent the component in front of which the dialog appears
     * @param client the client
     */
    public static void open(Component parent, IClient client) {
        WarchestExchangeDialog form = new WarchestExchangeDialog(client.getPlayer().getWarchest(),
              client.getPlayer().getSupportPoints());
        int answer = JOptionPane.showConfirmDialog(parent, form, MESSAGES.getString("title"),
              JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        String command = form.getCommand();
        if ((answer == JOptionPane.OK_OPTION) && !command.isEmpty()) {
            client.sendChat(IClient.CAMPAIGN_PREFIX + "c " + command);
        }
    }
}
