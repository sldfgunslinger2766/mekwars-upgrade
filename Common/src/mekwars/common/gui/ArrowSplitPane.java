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

package mekwars.common.gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import javax.swing.JButton;
import javax.swing.JSplitPane;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicGraphicsUtils;
import javax.swing.plaf.basic.BasicSplitPaneDivider;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.ui.FlatSplitPaneUI;

/**
 * Two parts of a window with a divider that has large arrows in its middle. They hide one of the parts, and show it again.
 */
public class ArrowSplitPane extends JSplitPane {
    private static final int DIVIDER_SIZE = 16;
    private static final int DIVIDER_SIZE_WITH_TEXT = 22;
    private static final int BUTTON_LENGTH = 64;
    private static final int BUTTON_GAP = 4;
    private static final int ARROW_LENGTH = 7;
    private static final int TEXT_MARGIN = 10;
    /** A part with no more space than this counts as hidden, because nobody can use it. */
    private static final int HIDDEN_SIZE = 12;

    private String showText = "";
    private String hideText = "";
    private boolean canHideFirstPart = true;
    /** The size of the lower or right part before one of the parts was hidden, or 0 if that has not happened yet. */
    private int shownSize;

    /**
     * @param orientation {@link JSplitPane#HORIZONTAL_SPLIT} or {@link JSplitPane#VERTICAL_SPLIT}
     * @param first       the left or upper part
     * @param second      the right or lower part
     */
    public ArrowSplitPane(int orientation, Component first, Component second) {
        super(orientation, first, second);
        setDividerSize(DIVIDER_SIZE);
        setOneTouchExpandable(true);
    }

    /**
     * Writes on the arrows what they do with the lower part. Use it only if the parts are above each other.
     *
     * @param showText the text while the lower part is hidden
     * @param hideText the text while both parts are visible
     */
    public void setTexts(String showText, String hideText) {
        this.showText = showText;
        this.hideText = hideText;
        setDividerSize(DIVIDER_SIZE_WITH_TEXT);
        if (getUI() instanceof ArrowSplitPaneUI look) {
            look.getDivider().revalidate();
            look.getDivider().repaint();
        }
    }

    /** @param canHideFirstPart {@code false} if no arrow gives the whole space to the lower or right part */
    public void setCanHideFirstPart(boolean canHideFirstPart) {
        this.canHideFirstPart = canHideFirstPart;
        revalidate();
    }

    private int getLength() {
        return (getOrientation() == VERTICAL_SPLIT) ? getHeight() : getWidth();
    }

    /** @return the place of the divider that leaves no space for the upper or left part */
    private int getStart() {
        return (getOrientation() == VERTICAL_SPLIT) ? getInsets().top : getInsets().left;
    }

    /** @return the place of the divider that leaves no space for the lower or right part */
    private int getEnd() {
        int edge = (getOrientation() == VERTICAL_SPLIT) ? getInsets().bottom : getInsets().right;
        return getLength() - edge - getDividerSize();
    }

    /** Swing only shows a hidden part again if the divider is exactly at the edge, which a new window size can change. */
    private void moveToEdge() {
        int edge = isSecondPartHidden() ? getEnd() : getStart();
        if (getDividerLocation() != edge) {
            setDividerLocation(edge);
            doLayout();
        }
    }

    private boolean isFirstPartHidden() {
        return getDividerLocation() <= (getStart() + HIDDEN_SIZE);
    }

    /** Remembers the sizes, if both parts are visible. */
    private void keepSizes() {
        if (!isFirstPartHidden() && !isSecondPartHidden()) {
            shownSize = getLength() - getDividerLocation();
        }
    }

    /** Gives both parts the sizes that they had before one of them was hidden. */
    private void restoreSizes() {
        int size = shownSize;
        if (size <= 0) {
            Dimension preferred = getRightComponent().getPreferredSize();
            size = getDividerSize() + ((getOrientation() == VERTICAL_SPLIT) ? preferred.height : preferred.width);
        }
        // the window can be smaller now
        setDividerLocation(Math.max(getLength() / 4, getLength() - size));
    }

    /** @return {@code true} if the player has moved the divider so far that the lower or right part has no space */
    public boolean isSecondPartHidden() {
        return (getLength() > 0) && (getDividerLocation() >= (getEnd() - HIDDEN_SIZE));
    }

    @Override
    public void updateUI() {
        if (UIManager.getLookAndFeel() instanceof FlatLaf) {
            setUI(new ArrowSplitPaneUI());
            revalidate();
        } else {
            super.updateUI();
        }
    }

    private static final class ArrowSplitPaneUI extends FlatSplitPaneUI {
        @Override
        public BasicSplitPaneDivider createDefaultDivider() {
            return new ArrowDivider(this);
        }

        private final class ArrowDivider extends FlatSplitPaneDivider {
            ArrowDivider(ArrowSplitPaneUI look) {
                super(look);
                setLayout(new ArrowLayout());
            }

            @Override
            protected JButton createLeftOneTouchButton() {
                return new ArrowButton(splitPane, isVertical() ? SwingConstants.NORTH : SwingConstants.WEST);
            }

            @Override
            protected JButton createRightOneTouchButton() {
                return new ArrowButton(splitPane, isVertical() ? SwingConstants.SOUTH : SwingConstants.EAST);
            }

            @Override
            protected void prepareForDragging() {
                if (splitPane instanceof ArrowSplitPane pane) {
                    pane.keepSizes();
                }
                super.prepareForDragging();
            }

            /** The arrows are in the place of the dots. */
            @Override
            protected void paintGrip(Graphics graphics, int x, int y, int width, int height) {}

            private boolean isVertical() {
                return splitPane.getOrientation() == VERTICAL_SPLIT;
            }

            /** Places the arrows in the middle. If a part is hidden, only the arrow that shows it again is visible. */
            private final class ArrowLayout extends DividerLayout {
                @Override
                public void layoutContainer(Container divider) {
                    if ((leftButton == null) || (rightButton == null)) {
                        return;
                    }
                    boolean isLeftVisible = splitPane.isOneTouchExpandable() && !isLeftCollapsed();
                    boolean isRightVisible = splitPane.isOneTouchExpandable() && !isRightCollapsed();
                    if (splitPane instanceof ArrowSplitPane pane) {
                        isLeftVisible &= pane.canHideFirstPart || !isRightVisible;
                        leftButton.setText(isRightVisible ? "" : pane.showText);
                        rightButton.setText(isLeftCollapsed() ? "" : pane.hideText);
                    }
                    int leftLength = isLeftVisible ? getLength(leftButton) : 0;
                    int rightLength = isRightVisible ? getLength(rightButton) : 0;
                    int gap = (isLeftVisible && isRightVisible) ? BUTTON_GAP : 0;
                    int start = ((isVertical() ? getWidth() : getHeight()) - leftLength - gap - rightLength) / 2;
                    place(leftButton, isLeftVisible, start, leftLength);
                    place(rightButton, isRightVisible, start + leftLength + gap, rightLength);
                }

                private int getLength(JButton button) {
                    if (button.getText().isEmpty()) {
                        return BUTTON_LENGTH;
                    }
                    int textWidth = button.getFontMetrics(button.getFont()).stringWidth(button.getText());
                    return (2 * ARROW_LENGTH) + textWidth + (3 * TEXT_MARGIN);
                }

                private void place(JButton button, boolean isVisible, int start, int length) {
                    button.setVisible(isVisible);
                    if (isVertical()) {
                        button.setBounds(start, 0, length, getHeight());
                    } else {
                        button.setBounds(0, start, getWidth(), length);
                    }
                }
            }
        }
    }

    /** A framed button with a filled arrow. */
    private static final class ArrowButton extends JButton {
        private final transient JSplitPane parts;
        private final int direction;

        ArrowButton(JSplitPane parts, int direction) {
            this.parts = parts;
            this.direction = direction;
            setText("");
            setFont(UIManager.getFont("Label.font"));
            setFocusable(false);
            setRequestFocusEnabled(false);
            setCursor(java.awt.Cursor.getDefaultCursor());
        }

        @Override
        protected void fireActionPerformed(ActionEvent event) {
            if (!(parts instanceof ArrowSplitPane pane)) {
                super.fireActionPerformed(event);
                return;
            }
            boolean isHidden = pane.isFirstPartHidden() || pane.isSecondPartHidden();
            if (isHidden) {
                pane.moveToEdge();
            } else {
                pane.keepSizes();
            }
            super.fireActionPerformed(event);
            if (isHidden) {
                // Swing only knows the last place of the divider, which can be that of a drag or of another window size
                pane.restoreSizes();
            }
        }

        @Override
        public Dimension getMinimumSize() {
            return new Dimension(0, 0);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            boolean isMarked = getModel().isRollover() || getModel().isPressed();
            Color line = isMarked ? WindowParts.getAccentColor() : UIManager.getColor("Component.borderColor");
            Graphics2D button = (Graphics2D) graphics.create();
            button.setColor(UIManager.getColor(isMarked ? "TabbedPane.selectedBackground" : "TableHeader.background"));
            button.fillRect(0, 0, getWidth(), getHeight());
            // not on the outermost pixels, which a scaled screen can cut off
            button.setColor(line);
            button.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
            button.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            button.setColor(WindowParts.getAccentColor());
            int middle = getHeight() / 2;
            if (getText().isEmpty()) {
                button.fill(createArrow(getWidth() / 2, middle));
            } else {
                button.fill(createArrow(TEXT_MARGIN + ARROW_LENGTH, middle));
                button.setFont(getFont());
                button.setColor(ClientTheme.getTextColor());
                FontMetrics metrics = button.getFontMetrics();
                int baseline = ((getHeight() - metrics.getHeight()) / 2) + metrics.getAscent();
                BasicGraphicsUtils.drawString(this, button, getText(), (2 * (TEXT_MARGIN + ARROW_LENGTH)), baseline);
            }
            button.dispose();
        }

        private Polygon createArrow(int x, int y) {
            int tip = ((direction == SwingConstants.NORTH) || (direction == SwingConstants.WEST)) ? -3 : 3;
            int[] across = { -ARROW_LENGTH, ARROW_LENGTH, 0 };
            int[] along = { -tip, -tip, tip };
            boolean isUpOrDown = (direction == SwingConstants.NORTH) || (direction == SwingConstants.SOUTH);
            Polygon arrow = isUpOrDown ? new Polygon(across, along, 3) : new Polygon(along, across, 3);
            arrow.translate(x, y);
            return arrow;
        }

        @Override
        protected void paintBorder(Graphics graphics) {}
    }
}
