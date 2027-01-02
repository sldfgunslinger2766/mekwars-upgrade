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
package mekwars.connection;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Window;
import java.text.MessageFormat;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Asks the player whether to connect to a server whose certificate is new or has changed. The client and the updater show
 * the same window. Players can paste the fingerprint that the operator has given them; here it is called security code.
 */
public final class ServerQuestion {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.connection.ServerQuestion");
    private static final int TEXT_WIDTH = 330;
    private static final int SPACING = 8;
    private static final float HEADING_SIZE = 16f;

    /** What the code that the player has entered says about the server. */
    enum CodeCheck {
        NONE,
        INCOMPLETE,
        MATCH,
        MISMATCH
    }

    private final UntrustedServerException server;
    private final String prefix;
    private final JButton btnConnect;
    private final JButton btnCancel;
    private final JTextField txtCode = new JTextField(1);
    private final JLabel lblResult = new JLabel();
    private final JPanel pnlCode = createColumn();
    private final JPanel content = createColumn();

    ServerQuestion(UntrustedServerException server) {
        this.server = server;
        prefix = server.isChanged() ? "changed." : "new.";
        btnConnect = new JButton(MESSAGES.getString(prefix + "connect"));
        btnCancel = new JButton(MESSAGES.getString(prefix + "cancel"));
        createContent();
    }

    /**
     * Asks the player. A server on the same computer is trusted without a question, because nobody can get between it and
     * the client.
     *
     * @param server the server
     *
     * @return {@code true} if the client may connect and remember the certificate
     */
    public static boolean ask(UntrustedServerException server) {
        return isThisComputer(server.getHost()) || new ServerQuestion(server).show();
    }

    /**
     * Only looks at the text of the address. Other names are not looked up, because the answer could be forged.
     *
     * @param host the address of a server
     *
     * @return {@code true} if it means this computer
     */
    static boolean isThisComputer(String host) {
        String address = host.trim();
        return address.equalsIgnoreCase("localhost") || address.equals("::1") || address.equals("[::1]")
                     || address.matches("127(\\.\\d{1,3}){3}");
    }

    /**
     * @param server the server
     * @param code   the code that the player has entered
     *
     * @return what the code says about the server
     */
    static CodeCheck check(UntrustedServerException server, String code) {
        if (code.isBlank()) {
            return CodeCheck.NONE;
        }
        try {
            return Fingerprint.parse(code).equals(Fingerprint.parse(server.getFingerprint())) ? CodeCheck.MATCH
                         : CodeCheck.MISMATCH;
        } catch (IllegalArgumentException ex) {
            return CodeCheck.INCOMPLETE;
        }
    }

    private static JPanel createColumn() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setAlignmentX(Component.LEFT_ALIGNMENT);
        return panel;
    }

    private void createContent() {
        JLabel heading = new JLabel(MESSAGES.getString(prefix + "heading"));
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, HEADING_SIZE));
        // drawn text can be wider than Swing expects
        heading.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, SPACING));
        Color accent = UIManager.getColor("MekWars.accentColor");
        if (accent != null) {
            heading.setForeground(accent);
        }
        addTo(content, heading);
        addTo(content, createText(MessageFormat.format(MESSAGES.getString(prefix + "text"), escape(server.getHost()))));

        JButton btnCheck = new JButton();
        btnCheck.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, SPACING));
        btnCheck.setContentAreaFilled(false);
        btnCheck.setHorizontalAlignment(SwingConstants.LEADING);
        btnCheck.addActionListener(event -> showCode(btnCheck, !pnlCode.isVisible()));
        addTo(content, btnCheck);

        txtCode.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                checkCode();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                checkCode();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                checkCode();
            }
        });
        addTo(pnlCode, createText(MESSAGES.getString("code.text")));
        addTo(pnlCode, txtCode);
        addTo(pnlCode, lblResult);
        content.add(pnlCode);
        showCode(btnCheck, false);
        checkCode();
    }

    private static void addTo(JPanel column, JComponent part) {
        part.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.add(part);
        column.add(Box.createVerticalStrut(SPACING));
    }

    private static JLabel createText(String text) {
        return new JLabel(toHtml(text));
    }

    private static String toHtml(String text) {
        return "<html><div style='width:" + TEXT_WIDTH + "px'>" + text + "</div></html>";
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void showCode(JButton btnCheck, boolean isShown) {
        btnCheck.setText((isShown ? "\u25BE " : "\u25B8 ") + MESSAGES.getString(prefix + "check"));
        pnlCode.setVisible(isShown);
        packWindow();
        if (isShown) {
            txtCode.requestFocusInWindow();
        }
    }

    /** With a code that is wrong, the player cannot connect by mistake. */
    private void checkCode() {
        CodeCheck result = check(server, txtCode.getText());
        lblResult.setText(toHtml(MESSAGES.getString("code." + result)));
        btnConnect.setEnabled((result == CodeCheck.NONE) || (result == CodeCheck.MATCH));
        packWindow();
    }

    private void packWindow() {
        Window window = SwingUtilities.getWindowAncestor(content);
        if (window != null) {
            window.pack();
        }
    }

    JPanel getContent() {
        return content;
    }

    JTextField getCodeField() {
        return txtCode;
    }

    JButton getConnectButton() {
        return btnConnect;
    }

    /** @return the window content with the safe button as default if the server has changed */
    JOptionPane createPane() {
        int type = server.isChanged() ? JOptionPane.WARNING_MESSAGE : JOptionPane.QUESTION_MESSAGE;
        Object[] buttons = server.isChanged() ? new Object[] { btnCancel, btnConnect }
              : new Object[] { btnConnect, btnCancel };
        JOptionPane pane = new JOptionPane(content, type, JOptionPane.DEFAULT_OPTION, null, buttons, buttons[0]);
        btnConnect.addActionListener(event -> pane.setValue(btnConnect));
        btnCancel.addActionListener(event -> pane.setValue(btnCancel));
        return pane;
    }

    private boolean show() {
        JOptionPane pane = createPane();
        JDialog dialog = pane.createDialog(null, MESSAGES.getString(prefix + "title"));
        dialog.setVisible(true);
        dialog.dispose();
        return pane.getValue() == btnConnect;
    }
}
