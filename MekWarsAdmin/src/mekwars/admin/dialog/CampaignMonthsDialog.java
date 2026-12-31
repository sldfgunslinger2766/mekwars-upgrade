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

package mekwars.admin.dialog;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.text.MessageFormat;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

import mekwars.common.House;
import mekwars.common.campaign.CUser;
import mekwars.common.campaign.clientutils.protocol.IClient;

/**
 * Lets the staff change the campaign months of players. The server checks everything and answers in the chat. Users see
 * only what their access level allows.
 */
public class CampaignMonthsDialog extends JDialog {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.CampaignMonthsDialog");

    /**
     * Creates the dialog, which the caller has to show.
     *
     * @param client     the client
     * @param playerName the player to begin with, or {@code null}
     */
    public CampaignMonthsDialog(IClient client, String playerName) {
        super(client.getMainFrame(), MESSAGES.getString("title"), false);
        Content content = new Content(client, playerName);
        JButton close = new JButton(MESSAGES.getString("close"));
        close.addActionListener(event -> dispose());
        content.add(row(close));
        setContentPane(content);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setLocationRelativeTo(client.getMainFrame());
    }

    /**
     * @param client the client
     *
     * @return {@code true} if the server uses campaign months and the user may use this dialog
     */
    public static boolean isAvailable(IClient client) {
        return Boolean.parseBoolean(client.getServerConfigs("UseCampaignMonths"))
                     && isAllowed(client, "ModCampaignMonth");
    }

    private static boolean isAllowed(IClient client, String command) {
        return client.getUser(client.getUsername()).getUserLevel() >= client.getData().getAccessLevel(command);
    }

    private static JPanel row(JComponent... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEADING));
        for (JComponent component : components) {
            row.add(component);
        }
        return row;
    }

    /** The controls of the dialog, which work without a window. */
    static class Content extends JPanel {
        private static final int MAXIMUM_MONTHS = 12;
        private static final int MAXIMUM_NUMBER = 9999;

        private final transient IClient client;
        final JRadioButton playerButton = new JRadioButton(MESSAGES.getString("player"), true);
        final JRadioButton factionButton = new JRadioButton(MESSAGES.getString("faction"));
        final JRadioButton everyoneButton = new JRadioButton(MESSAGES.getString("everyone"));
        final JComboBox<String> players = new JComboBox<>();
        final JComboBox<String> factions = new JComboBox<>();
        final JSpinner months = new JSpinner(new SpinnerNumberModel(1, 1, MAXIMUM_MONTHS, 1));
        final JSpinner number = new JSpinner(new SpinnerNumberModel(1, 1, MAXIMUM_NUMBER, 1));
        final JButton advance = new JButton(MESSAGES.getString("advance"));
        final JButton openDowntime = new JButton(MESSAGES.getString("openDowntime"));
        final JButton setMonth = new JButton(MESSAGES.getString("setMonth"));
        final JButton show = new JButton(MESSAGES.getString("show"));
        final JButton showAll = new JButton(MESSAGES.getString("showAll"));

        Content(IClient client, String playerName) {
            this.client = client;
            setLayout(new BoxLayout(this, BoxLayout.PAGE_AXIS));
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            fillLists(playerName);

            ButtonGroup targets = new ButtonGroup();
            for (JRadioButton button : new JRadioButton[] { playerButton, factionButton, everyoneButton }) {
                targets.add(button);
                button.addActionListener(event -> enableControls());
            }
            advance.addActionListener(event -> sendAdvance());
            openDowntime.addActionListener(event -> sendForPlayer("openDowntime.question", "modopendowntime#", ""));
            setMonth.addActionListener(event -> sendForPlayer("setMonth.question", "adminsetmonth#",
                  "#" + number.getValue()));
            show.addActionListener(event -> sendShow());
            showAll.addActionListener(event -> send("modcampaignmonth"));

            add(row(playerButton, players));
            JPanel factionRow = row(factionButton, factions);
            factionRow.setVisible(isAllowed(client, "AdminAdvanceMonthFaction"));
            add(factionRow);
            everyoneButton.setVisible(isAllowed(client, "AdminAdvanceMonthAll"));
            add(row(everyoneButton));
            add(row(new JLabel(MESSAGES.getString("months")), months, advance));
            add(row(openDowntime, setMonth, number));
            add(row(show, showAll));
            JPanel note = new JPanel(new BorderLayout());
            note.add(new JLabel(MESSAGES.getString("note")), BorderLayout.LINE_START);
            add(note);
            add(Box.createVerticalStrut(4));
            boolean canSetMonth = isAllowed(client, "AdminSetMonth");
            setMonth.setVisible(canSetMonth);
            number.setVisible(canSetMonth);
            enableControls();
        }

        private void fillLists(String playerName) {
            // Players who are offline can be typed
            players.setEditable(true);
            int userLevel = client.getUser(client.getUsername()).getUserLevel();
            client.getUsers().stream()
                  .filter(user -> !user.isInvisible() || (user.getUserLevel() <= userLevel))
                  .map(CUser::getName)
                  .filter(name -> !name.startsWith("[Dedicated]"))
                  .sorted(String.CASE_INSENSITIVE_ORDER)
                  .forEach(players::addItem);
            players.setSelectedItem((playerName == null) ? "" : playerName);
            client.getData().getAllHouses().stream()
                  .map(House::getName)
                  .sorted(String.CASE_INSENSITIVE_ORDER)
                  .forEach(factions::addItem);
        }

        private void enableControls() {
            boolean isPlayer = playerButton.isSelected();
            players.setEnabled(isPlayer);
            factions.setEnabled(factionButton.isSelected());
            advance.setEnabled(!isPlayer || isAllowed(client, "ModAdvanceMonth"));
            openDowntime.setEnabled(isPlayer && isAllowed(client, "ModOpenDowntime"));
            setMonth.setEnabled(isPlayer);
            number.setEnabled(isPlayer);
            show.setEnabled(isPlayer);
        }

        private String getPlayerName() {
            Object name = players.isEditable() ? players.getEditor().getItem() : players.getSelectedItem();
            return (name == null) ? "" : name.toString().trim();
        }

        private void sendAdvance() {
            if (playerButton.isSelected()) {
                sendForPlayer("advance.question", "modadvancemonth#", "#" + months.getValue());
                return;
            }
            boolean isFaction = factionButton.isSelected();
            if (isFaction && (factions.getSelectedItem() == null)) {
                return;
            }
            String group = isFaction ? factions.getSelectedItem().toString() : MESSAGES.getString("allPlayers");
            if (isConfirmed(getQuestion("advanceGroup.question", group))) {
                send((isFaction ? "adminadvancemonthfaction#" + group : "adminadvancemonthall") + "#"
                           + months.getValue());
            }
        }

        private void sendForPlayer(String question, String command, String value) {
            String name = getPlayerName();
            if (!name.isEmpty() && isConfirmed(getQuestion(question, name))) {
                send(command + name + value);
            }
        }

        private void sendShow() {
            String name = getPlayerName();
            if (!name.isEmpty()) {
                send("modcampaignmonth#" + name);
            }
        }

        private String getQuestion(String key, String target) {
            return MessageFormat.format(MESSAGES.getString(key), target, String.valueOf(months.getValue()),
                  String.valueOf(number.getValue()));
        }

        private void send(String command) {
            client.sendChat(IClient.CAMPAIGN_PREFIX + "c " + command);
        }

        /** Asks the user before a change. */
        boolean isConfirmed(String question) {
            return JOptionPane.showConfirmDialog(this, question, MESSAGES.getString("title"),
                  JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
        }
    }
}
