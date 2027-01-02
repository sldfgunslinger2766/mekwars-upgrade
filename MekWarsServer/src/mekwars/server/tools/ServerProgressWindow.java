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
package mekwars.server.tools;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.Serial;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;

import jakarta.annotation.Nullable;
import mekwars.common.gui.ClientTheme;
import mekwars.common.gui.WindowParts;

/**
 * Shows that the wizard creates the server or that the server starts, which both take a while. It looks like the splash
 * screen of the clients, with the picture that the operator has chosen. Only use it in the thread of the windows.
 */
final class ServerProgressWindow extends JFrame {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int CONTENT_WIDTH = 460;
    private static final int PROGRESS_HEIGHT = 6;
    private static final int GAP = 10;
    /** The largest picture, so that the window fits on small screens */
    private static final int MAX_PICTURE_WIDTH = 640;
    private static final int MAX_PICTURE_HEIGHT = 360;

    private final JLabel headingLabel;
    /** One line for each step: a tick if it is done, and an arrow if the program works on it */
    private final JPanel steps = new JPanel(new GridLayout(0, 1, 0, 4));
    private final JLabel resultLabel = new JLabel("", SwingConstants.CENTER);
    private final JButton reportButton = new JButton(FactionGeneratorMessages.get("wizard.report.show"));
    private final JProgressBar progressBar = new JProgressBar();
    private final JButton button = new JButton();
    private transient Runnable onCancel;
    private String report = "";

    /**
     * @param name     the name of the server
     * @param picture  the picture on the splash screen of the clients, or {@code null} for none
     * @param onCancel is called if the operator wants to cancel
     */
    ServerProgressWindow(String name, @Nullable BufferedImage picture, Runnable onCancel) {
        super(FactionGeneratorMessages.get("wizard.creating"));
        this.onCancel = onCancel;
        setUndecorated(true);
        // otherwise it is easy to miss behind other windows, and nothing else shows that the program works
        setAlwaysOnTop(true);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                if (button.isVisible() && button.isEnabled()) {
                    button.doClick(0);
                }
            }
        });

        JPanel heading = new JPanel(new BorderLayout(2 * GAP, 0));
        headingLabel = WindowParts.createHeading(getTitle());
        heading.add(headingLabel, BorderLayout.WEST);
        heading.add(WindowParts.createNote(name), BorderLayout.EAST);

        progressBar.setIndeterminate(true);
        progressBar.setPreferredSize(new Dimension(CONTENT_WIDTH, PROGRESS_HEIGHT));
        button.setText(FactionGeneratorMessages.get("wizard.cancel"));
        button.addActionListener(event -> cancelOrClose());
        reportButton.setVisible(false);
        reportButton.addActionListener(event -> showReport());
        resultLabel.setVisible(false);
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, GAP, 0));
        buttonPanel.add(reportButton);
        buttonPanel.add(button);
        JPanel footer = new JPanel(new BorderLayout(0, GAP));
        footer.add(progressBar, BorderLayout.NORTH);
        footer.add(steps, BorderLayout.CENTER);
        JPanel end = new JPanel(new BorderLayout(0, GAP));
        end.add(resultLabel, BorderLayout.CENTER);
        end.add(buttonPanel, BorderLayout.SOUTH);
        footer.add(end, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, GAP));
        content.setBorder(BorderFactory.createCompoundBorder(ClientTheme.createLineBorder(),
              BorderFactory.createEmptyBorder(14, 16, 12, 16)));
        content.add(heading, BorderLayout.NORTH);
        if (picture != null) {
            JLabel pictureLabel = new JLabel(createIcon(picture), SwingConstants.CENTER);
            pictureLabel.setBorder(WindowParts.createFrame(GAP));
            content.add(pictureLabel, BorderLayout.CENTER);
        }
        content.add(footer, BorderLayout.SOUTH);
        setContentPane(content);
        fitToContent();
    }

    private static ImageIcon createIcon(BufferedImage picture) {
        double scale = Math.min(1, Math.min((double) MAX_PICTURE_WIDTH / picture.getWidth(),
              (double) MAX_PICTURE_HEIGHT / picture.getHeight()));
        return new ImageIcon(picture.getScaledInstance(Math.max(1, (int) Math.round(picture.getWidth() * scale)),
              Math.max(1, (int) Math.round(picture.getHeight() * scale)), Image.SCALE_SMOOTH));
    }

    private void fitToContent() {
        pack();
        setLocationRelativeTo(null);
    }

    private void cancelOrClose() {
        if (isWorking() && (onCancel != null)) {
            onCancel.run();
        } else {
            dispose();
        }
    }

    boolean isWorking() {
        return progressBar.isIndeterminate();
    }

    /**
     * Adds a step to the list. The one before is done.
     *
     * @param text what happens now
     */
    void showStep(String text) {
        finishStep(true);
        JLabel step = new JLabel(text, new StepIcon(StepState.WORKING), SwingConstants.LEADING);
        step.setIconTextGap(GAP);
        step.setFont(step.getFont().deriveFont(Font.BOLD));
        steps.add(step);
        fitToContent();
    }

    private void finishStep(boolean isSuccess) {
        if (steps.getComponentCount() == 0) {
            return;
        }
        JLabel step = (JLabel) steps.getComponent(steps.getComponentCount() - 1);
        step.setIcon(new StepIcon(isSuccess ? StepState.DONE : StepState.FAILED));
        step.setFont(step.getFont().deriveFont(Font.PLAIN));
    }

    /**
     * The server is created, and starts now. This cannot be cancelled.
     *
     * @param newReport what the wizard has done
     */
    void showStart(String newReport) {
        report = newReport;
        onCancel = null;
        button.setVisible(false);
        showTitle("wizard.starting");
    }

    private void showTitle(String key) {
        setTitle(FactionGeneratorMessages.get(key));
        headingLabel.setText(WindowParts.createHeading(getTitle()).getText());
    }

    private void showReport() {
        JTextArea text = new JTextArea(report, 18, 70);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, new JScrollPane(text), reportButton.getText(), JOptionPane.PLAIN_MESSAGE);
    }

    /** The operator has cancelled, but the current step has to end first. */
    void showCancelling() {
        button.setEnabled(false);
        showStep(FactionGeneratorMessages.get("wizard.cancel.waiting"));
    }

    /**
     * Shows the end of the work, and a button that closes this window.
     *
     * @param text      the result, which can have several lines
     * @param isSuccess {@code true} if all went well
     */
    void showResult(String text, boolean isSuccess) {
        progressBar.setIndeterminate(false);
        setAlwaysOnTop(false);
        progressBar.setValue(isSuccess ? progressBar.getMaximum() : progressBar.getMinimum());
        button.setText(FactionGeneratorMessages.get("wizard.close"));
        button.setEnabled(true);
        button.setVisible(true);
        reportButton.setVisible(!report.isEmpty());
        finishStep(isSuccess);
        showTitle(isSuccess ? "wizard.running.title" : "wizard.notRunning.title");
        resultLabel.setText("<html><center>" + text.replace("\n", "<br>") + "</center></html>");
        resultLabel.setVisible(true);
        fitToContent();
    }

    JPanel getSteps() {
        return steps;
    }

    String getResult() {
        return resultLabel.getText();
    }

    JButton getButton() {
        return button;
    }

    private enum StepState { WORKING, DONE, FAILED }

    /** A small drawn sign, because not every font has signs for this. */
    private record StepIcon(StepState state) implements Icon {
        private static final int SIZE = 12;

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D sign = (Graphics2D) graphics.create();
            sign.translate(x, y);
            sign.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            sign.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            sign.setColor(WindowParts.getAccentColor());
            switch (state) {
                case WORKING -> sign.fillPolygon(new int[] { 3, 10, 3 }, new int[] { 1, 6, 11 }, 3);
                case DONE -> sign.drawPolyline(new int[] { 1, 5, 11 }, new int[] { 6, 10, 2 }, 3);
                case FAILED -> {
                    sign.drawLine(2, 2, 10, 10);
                    sign.drawLine(2, 10, 10, 2);
                }
            }
            sign.dispose();
        }

        @Override
        public int getIconWidth() {
            return SIZE;
        }

        @Override
        public int getIconHeight() {
            return SIZE;
        }
    }
}
