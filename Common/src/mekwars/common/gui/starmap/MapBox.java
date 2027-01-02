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

package mekwars.common.gui.starmap;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.geom.Path2D;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;

import mekwars.common.gui.WindowParts;

/** A box over the galactic map with a title. The player can hide everything but the title. */
public class MapBox extends JPanel {
    protected static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.starmap.StarMap");

    protected static final int PADDING = 12;
    private static final int TITLE_PADDING = 5;

    private final JPanel content = new JPanel();
    private final JLabel title;
    private final JButton arrow = new JButton(new ArrowIcon());
    private final Consumer<Boolean> openListener;

    /**
     * @param title        the title
     * @param isOpen       whether everything is shown at first
     * @param openListener is told when the player shows or hides everything but the title
     */
    public MapBox(String title, boolean isOpen, Consumer<Boolean> openListener) {
        super(new BorderLayout());
        this.openListener = openListener;
        this.title = WindowParts.createHeading(title);
        setBorder(WindowParts.createFrame(0));
        JPanel header = new JPanel(new BorderLayout(PADDING, 0));
        header.setBorder(BorderFactory.createCompoundBorder(
              BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor("Component.borderColor")),
              BorderFactory.createEmptyBorder(TITLE_PADDING, PADDING, TITLE_PADDING, TITLE_PADDING)));
        header.add(this.title, BorderLayout.CENTER);
        header.add(arrow, BorderLayout.EAST);
        arrow.putClientProperty("JButton.buttonType", "toolBarButton");
        arrow.setFocusable(false);
        arrow.addActionListener(event -> setOpen(!content.isVisible()));
        add(header, BorderLayout.NORTH);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(PADDING - 2, PADDING, PADDING, PADDING));
        add(content, BorderLayout.CENTER);
        content.setVisible(isOpen);
        updateArrow();
        blockMouse(this);
    }

    /**
     * Keeps clicks and the mouse wheel from reaching the map behind a component.
     *
     * @param component the component
     */
    public static void blockMouse(Component component) {
        MouseAdapter blocker = new MouseAdapter() {};
        component.addMouseListener(blocker);
        component.addMouseMotionListener(blocker);
        component.addMouseWheelListener(blocker);
    }

    private void setOpen(boolean isOpen) {
        content.setVisible(isOpen);
        updateArrow();
        openListener.accept(isOpen);
        revalidate();
    }

    private void updateArrow() {
        arrow.setToolTipText(MESSAGES.getString(content.isVisible() ? "minimize.toolTip" : "maximize.toolTip"));
        arrow.repaint();
    }

    /** @param text the new title, written as all headings */
    protected void setTitle(String text) {
        title.setText(WindowParts.createHeading(text).getText());
    }

    /** @return the part below the title, with its components below each other */
    protected JPanel getContent() {
        return content;
    }

    /**
     * Adds a component below the others.
     *
     * @param component the component, at the left
     * @param distance  the space above it
     */
    protected void addRow(JComponent component, int distance) {
        component.setAlignmentX(LEFT_ALIGNMENT);
        content.add(Box.createVerticalStrut(distance));
        content.add(component);
    }

    /** An arrow that points up while everything is shown, and down while only the title is. */
    private class ArrowIcon implements Icon {
        private static final int WIDTH = 10;
        private static final int HEIGHT = 6;

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D copy = (Graphics2D) graphics.create();
            StarMapPainter.useSmoothLines(copy);
            copy.setColor(WindowParts.getAccentColor());
            boolean isUp = content.isVisible();
            Path2D arrowHead = new Path2D.Double();
            arrowHead.moveTo(x, isUp ? (y + HEIGHT) : y);
            arrowHead.lineTo(x + (WIDTH / 2.0), isUp ? y : (y + HEIGHT));
            arrowHead.lineTo(x + WIDTH, isUp ? (y + HEIGHT) : y);
            arrowHead.closePath();
            copy.fill(arrowHead);
            copy.dispose();
        }

        @Override
        public int getIconWidth() {
            return WIDTH;
        }

        @Override
        public int getIconHeight() {
            return HEIGHT;
        }
    }
}
