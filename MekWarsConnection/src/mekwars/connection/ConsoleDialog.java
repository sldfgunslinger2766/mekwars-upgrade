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

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.font.TextAttribute;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.WindowConstants;

/**
 * The frame of the small windows of the updater, in the console style of the client. The updater does not have the theme
 * of the client, so Windows would draw a white title bar. Programs that do not switch it on, such as the client, keep the
 * windows of their own theme.
 */
public final class ConsoleDialog {
    /** The setting of Swing that switches this frame on. */
    public static final String SETTING = "MekWars.consoleDialogs";
    private static final String ACCENT = "MekWars.accentColor";
    private static final String LINE = "controlShadow";
    private static final float LETTER_SPACING = 0.12f;
    private static final int ICON_SIZE = 32;

    private ConsoleDialog() {}

    /**
     * Opens a window and waits until it is closed. The answer is in the pane.
     *
     * @param pane  the content
     * @param title the title
     */
    public static void show(JOptionPane pane, String title) {
        JDialog dialog = create(pane, title);
        dialog.setVisible(true);
        dialog.dispose();
    }

    /**
     * @param pane  the content
     * @param title the title
     *
     * @return the window, which closes when the pane has an answer
     */
    static JDialog create(JOptionPane pane, String title) {
        boolean isConsole = UIManager.getBoolean(SETTING);
        if (isConsole && (pane.getIcon() == null)) {
            pane.setIcon(new SignIcon(pane.getMessageType()));
        }
        if (!isConsole) {
            return pane.createDialog(null, title);
        }

        // Not JOptionPane.createDialog: its window has the frame of the system. Taking that away would close the window
        // for a moment, and then the buttons of the pane no longer close it.
        JDialog dialog = new JDialog((Frame) null, title, true);
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        pane.addPropertyChangeListener(JOptionPane.VALUE_PROPERTY, event -> {
            if (!JOptionPane.UNINITIALIZED_VALUE.equals(event.getNewValue())) {
                dialog.dispose();
            }
        });
        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent event) {
                pane.selectInitialValue();
            }
        });
        Color line = UIManager.getColor(LINE);
        pane.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        JPanel content = new JPanel(new BorderLayout());
        content.setBorder(BorderFactory.createLineBorder(line));
        content.add(createTitleBar(dialog, title), BorderLayout.NORTH);
        content.add(pane, BorderLayout.CENTER);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(null);
        return dialog;
    }

    private static JPanel createTitleBar(JDialog dialog, String title) {
        JLabel heading = new JLabel(title.toUpperCase(Locale.getDefault()));
        heading.setFont(heading.getFont().deriveFont(Font.BOLD)
              .deriveFont(Map.of(TextAttribute.TRACKING, LETTER_SPACING)));
        heading.setForeground(UIManager.getColor(ACCENT));
        // drawn text can be wider than Swing expects
        heading.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 16));

        JButton closeButton = new JButton(new CloseIcon());
        closeButton.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        closeButton.setContentAreaFilled(false);
        closeButton.setFocusable(false);
        closeButton.addActionListener(event -> dialog.dispose());

        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(UIManager.getColor("TextArea.background"));
        bar.setBorder(BorderFactory.createCompoundBorder(
              BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor(LINE)),
              BorderFactory.createEmptyBorder(6, 16, 6, 8)));
        bar.add(heading, BorderLayout.WEST);
        bar.add(closeButton, BorderLayout.EAST);
        MouseAdapter mover = new MouseAdapter() {
            private Point start = new Point();

            @Override
            public void mousePressed(MouseEvent event) {
                start = event.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                dialog.setLocation(event.getXOnScreen() - start.x, event.getYOnScreen() - start.y);
            }
        };
        bar.addMouseListener(mover);
        bar.addMouseMotionListener(mover);
        return bar;
    }

    private static Graphics2D prepare(Graphics graphics, int x, int y) {
        Graphics2D sign = (Graphics2D) graphics.create();
        sign.translate(x, y);
        sign.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        sign.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        sign.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        sign.setColor(UIManager.getColor(ACCENT));
        return sign;
    }

    /** A letter in a circle, which says what kind of message this is. */
    private record SignIcon(int type) implements Icon {
        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D sign = prepare(graphics, x, y);
            sign.drawOval(1, 1, ICON_SIZE - 3, ICON_SIZE - 3);
            String letter = switch (type) {
                case JOptionPane.QUESTION_MESSAGE -> "?";
                case JOptionPane.INFORMATION_MESSAGE, JOptionPane.PLAIN_MESSAGE -> "i";
                default -> "!";
            };
            sign.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            sign.setFont(component.getFont().deriveFont(Font.BOLD, 18f));
            FontMetrics metrics = sign.getFontMetrics();
            sign.drawString(letter, (ICON_SIZE - 1 - metrics.stringWidth(letter)) / 2f,
                  (ICON_SIZE - 1 - metrics.getHeight()) / 2f + metrics.getAscent());
            sign.dispose();
        }

        @Override
        public int getIconWidth() {
            return ICON_SIZE;
        }

        @Override
        public int getIconHeight() {
            return ICON_SIZE;
        }
    }

    private static final class CloseIcon implements Icon {
        private static final Dimension SIZE = new Dimension(12, 12);

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D sign = prepare(graphics, x, y);
            sign.drawLine(1, 1, 10, 10);
            sign.drawLine(1, 10, 10, 1);
            sign.dispose();
        }

        @Override
        public int getIconWidth() {
            return SIZE.width;
        }

        @Override
        public int getIconHeight() {
            return SIZE.height;
        }
    }
}
