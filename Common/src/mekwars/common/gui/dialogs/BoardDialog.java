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

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import jakarta.annotation.Nullable;
import mekwars.common.StaticMap;
import mekwars.common.campaign.clientutils.protocol.IClient;

/**
 * Lets the user pick a finished board. It shows the {@code data/boards} folder of the server, because the server has to
 * know the board. Without a connection, for example in an operation editor that was started alone, it shows the folder
 * of this computer.
 */
public final class BoardDialog extends JDialog {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.gui.dialogs.BoardDialog");

    private static final int VISIBLE_ROWS = 18;
    private static final int LIST_WIDTH = 480;
    private static final int GAP = 8;

    private final List<String> allBoards;
    private final JComboBox<String> folders = new JComboBox<>();
    private final JTextField filter = new JTextField();
    private final JList<String> boards = new JList<>();
    private String selectedBoard = null;

    /**
     * @param parent     the window that opens the dialog, or a component in it
     * @param allBoards  the boards to choose from
     * @param sourceText says where the boards are from
     */
    BoardDialog(Component parent, List<String> allBoards, String sourceText) {
        super(SwingUtilities.getWindowAncestor(parent), MESSAGES.getString("title"),
              Dialog.ModalityType.APPLICATION_MODAL);
        this.allBoards = allBoards;

        folders.addItem(MESSAGES.getString("allFolders"));
        allBoards.stream().map(BoardDialog::getFolder).distinct().sorted(String.CASE_INSENSITIVE_ORDER)
              .forEach(folders::addItem);

        JPanel top = new JPanel(new GridLayout(0, 1, GAP, GAP));
        top.add(new JLabel(sourceText));
        top.add(createRow("folder.text", folders));
        top.add(createRow("filter.text", filter));

        JButton okayButton = new JButton(MESSAGES.getString("okay.text"));
        okayButton.setEnabled(false);
        okayButton.addActionListener(event -> accept());
        JButton cancelButton = new JButton(MESSAGES.getString("cancel.text"));
        cancelButton.addActionListener(event -> dispose());
        JPanel buttons = new JPanel();
        buttons.add(okayButton);
        buttons.add(cancelButton);

        boards.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        boards.setVisibleRowCount(VISIBLE_ROWS);
        boards.setFixedCellWidth(LIST_WIDTH);
        boards.addListSelectionListener(event -> okayButton.setEnabled(!boards.isSelectionEmpty()));
        boards.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if ((event.getClickCount() == 2) && !boards.isSelectionEmpty()) {
                    accept();
                }
            }
        });
        folders.addActionListener(event -> showMatchingBoards());
        filter.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                showMatchingBoards();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                showMatchingBoards();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                showMatchingBoards();
            }
        });
        showMatchingBoards();

        JPanel content = new JPanel(new BorderLayout(GAP, GAP));
        content.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        content.add(top, BorderLayout.NORTH);
        content.add(new JScrollPane(boards), BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(okayButton);
        pack();
        setLocationRelativeTo(parent);
    }

    /**
     * Shows the dialog and waits for the user.
     *
     * @param parent  the window that opens the dialog, or a component in it
     * @param client  the client that is connected to the server, or {@code null} without a server
     * @param current the board that is selected at first, if there is one with this name
     *
     * @return the path of the board in {@code data/boards}, or {@code null} if the user cancelled
     */
    public static @Nullable String chooseBoard(Component parent, @Nullable IClient client, String current) {
        List<String> serverBoards = (client == null) ? List.of() : client.getServerBoards();
        boolean isFromServer = !serverBoards.isEmpty();
        String sourceKey = isFromServer ? "source.server" : ((client == null) ? "source.local" : "source.noServer");
        BoardDialog dialog = new BoardDialog(parent, isFromServer ? serverBoards : StaticMap.findBoards(),
              MESSAGES.getString(sourceKey));
        dialog.boards.setSelectedValue(current, true);
        dialog.setVisible(true);
        return dialog.selectedBoard;
    }

    private static JPanel createRow(String labelKey, Component field) {
        JPanel row = new JPanel(new BorderLayout(GAP, 0));
        JLabel label = new JLabel(MESSAGES.getString(labelKey));
        label.setLabelFor(field);
        row.add(label, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    private static String getFolder(String board) {
        return board.substring(0, board.lastIndexOf('/') + 1);
    }

    private void showMatchingBoards() {
        String text = filter.getText().trim().toLowerCase(Locale.ROOT);
        // the first item stands for all folders
        String folder = (folders.getSelectedIndex() <= 0) ? "" : folders.getItemAt(folders.getSelectedIndex());
        boards.setListData(allBoards.stream()
                                 .filter(board -> board.startsWith(folder))
                                 .filter(board -> board.toLowerCase(Locale.ROOT).contains(text))
                                 .toArray(String[]::new));
    }

    private void accept() {
        selectedBoard = boards.getSelectedValue();
        dispose();
    }
}
