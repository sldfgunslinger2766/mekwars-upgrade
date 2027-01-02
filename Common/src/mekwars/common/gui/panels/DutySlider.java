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

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.io.Serial;
import java.util.ResourceBundle;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicGraphicsUtils;

import mekwars.common.gui.ClientTheme;
import mekwars.common.gui.StatusColors;
import mekwars.common.gui.StatusColors.Meaning;

/**
 * The button below the list of players. After the login it is a slider: at the left the player is in garrison and plays
 * against the environment (PvE), at the right the player is active and looks for other players (PvP). Before the login it
 * is a normal button. The slider only moves when the server has changed the state, because it can refuse that.
 */
class DutySlider extends JButton {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.panels.CUserListPanel");
    private static final Dimension SIZE = new Dimension(180, 32);
    private static final int KNOB_GAP = 3;
    private static final int MOVE_DELAY = 15;
    private static final float MOVE_STEP = 0.12f;
    private static final float DISABLED_OPACITY = 0.45f;

    private final transient Supplier<StatusColors> colors;
    private final Timer mover = new Timer(MOVE_DELAY, event -> move());
    private boolean isSlider;
    private final transient BooleanSupplier hasClassicStates;
    private boolean isPvp;
    /** From 0 (PvE) to 1 (PvP), and between them while the knob moves */
    private float position;

    /**
     * @param colors           knows the colors that the player has chosen
     * @param hasClassicStates knows if the server uses the names "Reserve" and "Active"; the client gets the settings of the
     *                         server only after the connection
     */
    DutySlider(Supplier<StatusColors> colors, BooleanSupplier hasClassicStates) {
        this.colors = colors;
        this.hasClassicStates = hasClassicStates;
    }

    /** @param text the text of the normal button, such as for the login */
    void showButton(String text) {
        isSlider = false;
        isPvp = false;
        position = 0;
        mover.stop();
        setText(text);
        setToolTipText(null);
        setContentAreaFilled(true);
        setBorderPainted(true);
        revalidate();
        repaint();
    }

    /**
     * @param isPvp {@code true} if the player looks for other players now
     * @param text  what the button does next, for programs that read the window to the player
     */
    void showSlider(boolean isPvp, String text) {
        boolean isMoving = isSlider && isShowing();
        isSlider = true;
        this.isPvp = isPvp;
        setText(text);
        setToolTipText(getSliderText(isPvp ? "slider.pvp.toolTip" : "slider.pve.toolTip"));
        setContentAreaFilled(false);
        setBorderPainted(false);
        if (isMoving) {
            mover.start();
        } else {
            position = isPvp ? 1 : 0;
        }
        revalidate();
        repaint();
    }

    /** @return the text for the names that the server uses */
    private String getSliderText(String key) {
        return MESSAGES.getString(hasClassicStates.getAsBoolean() ? (key + ".classic") : key);
    }

    boolean isSlider() {
        return isSlider;
    }

    boolean isPvp() {
        return isPvp;
    }

    private void move() {
        position = isPvp ? Math.min(1, position + MOVE_STEP) : Math.max(0, position - MOVE_STEP);
        if (position == (isPvp ? 1 : 0)) {
            mover.stop();
        }
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return isSlider ? new Dimension(SIZE) : super.getPreferredSize();
    }

    @Override
    public Dimension getMaximumSize() {
        return isSlider ? new Dimension(Short.MAX_VALUE, SIZE.height) : super.getMaximumSize();
    }

    /** A click only counts on the side where the knob is not, and the knob can also be dragged there. */
    @Override
    protected void processMouseEvent(MouseEvent event) {
        if (!isSlider || !SwingUtilities.isLeftMouseButton(event)) {
            super.processMouseEvent(event);
            return;
        }
        boolean isRightSide = event.getX() >= (getWidth() / 2);
        if ((event.getID() == MouseEvent.MOUSE_RELEASED) && isEnabled() && contains(event.getPoint())
                  && (isRightSide != isPvp)) {
            doClick(0);
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (!isSlider) {
            super.paintComponent(graphics);
            return;
        }
        Graphics2D slider = (Graphics2D) graphics.create();
        slider.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (!isEnabled()) {
            slider.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, DISABLED_OPACITY));
        }
        int width = getWidth() - 1;
        int height = getHeight() - 1;
        Color track = UIManager.getColor("TableHeader.background");
        slider.setColor(track);
        slider.fillRoundRect(0, 0, width, height, height, height);
        slider.setColor(isFocusOwner() ? UIManager.getColor("Component.focusedBorderColor")
              : UIManager.getColor("Component.borderColor"));
        slider.drawRoundRect(0, 0, width, height, height, height);

        int half = width / 2;
        Color knob = colors.get().getColor(isPvp ? Meaning.GOOD : Meaning.NEUTRAL, track);
        slider.setColor(knob);
        int knobHeight = height - (2 * KNOB_GAP) + 1;
        slider.fillRoundRect(KNOB_GAP + Math.round(position * half), KNOB_GAP, half - (2 * KNOB_GAP) + 1, knobHeight,
              knobHeight, knobHeight);
        paintSide(slider, getSliderText("slider.pve"), 0, !isPvp, knob);
        paintSide(slider, getSliderText("slider.pvp"), half, isPvp, knob);
        slider.dispose();
    }

    private void paintSide(Graphics2D slider, String text, int left, boolean isChosen, Color knob) {
        Font font = UIManager.getFont("Label.font");
        slider.setFont(isChosen ? font.deriveFont(Font.BOLD) : font);
        slider.setColor(isChosen ? getKnobTextColor(knob) : ClientTheme.getTextColor());
        float textWidth = BasicGraphicsUtils.getStringWidth(this, slider.getFontMetrics(), text);
        int baseline = ((getHeight() - slider.getFontMetrics().getHeight()) / 2) + slider.getFontMetrics().getAscent();
        BasicGraphicsUtils.drawString(this, slider, text, left + (((getWidth() / 2f) - textWidth) / 2), baseline);
    }

    /** @return black or white, whatever is easier to read on the knob */
    private static Color getKnobTextColor(Color knob) {
        int brightness = ((knob.getRed() * 299) + (knob.getGreen() * 587) + (knob.getBlue() * 114)) / 1000;
        return (brightness > 127) ? Color.BLACK : Color.WHITE;
    }
}
