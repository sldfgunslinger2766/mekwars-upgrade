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
import java.awt.Font;
import java.awt.font.TextAttribute;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.UIManager;
import javax.swing.border.Border;

import mekhq.gui.baseComponents.roundedComponents.RoundedLineBorder;

/**
 * Creates the parts of windows that look different in each {@link WindowStyle}. They have the colors and the style of the
 * active theme.
 */
public final class WindowParts {
    private static final float SMALL_TEXT = 0.9f;
    /** The space behind a text, see {@link #addTextPadding(JLabel)}. */
    public static final int TEXT_PADDING = 3;
    private static final float LETTER_SPACING = 0.16f;

    private WindowParts() {}

    /** @return {@code true} if the windows have the style {@link WindowStyle#CONSOLE} */
    public static boolean isConsole() {
        return UIManager.getLookAndFeel() instanceof ConsoleLaf;
    }

    /** @return the main color of the window, for short texts that stand out */
    public static Color getAccentColor() {
        return getColor("MekWars.accentColor", "Label.foreground");
    }

    /** @return the color of texts that are less important */
    public static Color getMutedColor() {
        return getColor("MekWars.mutedColor", "Label.disabledForeground");
    }

    private static Color getColor(String consoleKey, String classicKey) {
        Color color = UIManager.getColor(consoleKey);
        return (color == null) ? UIManager.getColor(classicKey) : color;
    }

    /**
     * @param font the font of normal text
     *
     * @return the font of headings in the console style
     */
    static Font createConsoleHeadingFont(Font font) {
        return font.deriveFont(Font.BOLD).deriveFont(Map.of(TextAttribute.TRACKING, LETTER_SPACING));
    }

    /**
     * @param text the text of a heading; the console style shows it in spaced capitals
     *
     * @return a small heading
     */
    public static JLabel createHeading(String text) {
        JLabel label = new JLabel(isConsole() ? text.toUpperCase(Locale.getDefault()) : text);
        label.setFont(isConsole() ? createConsoleHeadingFont(label.getFont()) : label.getFont().deriveFont(Font.BOLD));
        label.setForeground(getAccentColor());
        return label;
    }

    /**
     * @param text a text that is less important
     *
     * @return a label with small, muted text
     */
    public static JLabel createNote(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont((float) Math.round(label.getFont().getSize2D() * SMALL_TEXT)));
        addTextPadding(label);
        label.setForeground(getMutedColor());
        return label;
    }

    /**
     * Leaves some space behind the text of a label with a font size of its own. Drawn text can be wider than Swing expects,
     * and its end would be cut off. The size of the font must be a whole number, or the space is not enough.
     *
     * @param label the label, which must not have a border
     */
    public static void addTextPadding(JLabel label) {
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, TEXT_PADDING));
    }

    /**
     * @param padding the space between the frame and its content
     *
     * @return the frame of a part of a window: a thin line, or a rounded one in the classic style
     */
    public static Border createFrame(int padding) {
        Border line = isConsole() ? BorderFactory.createLineBorder(UIManager.getColor("Component.borderColor"))
              : RoundedLineBorder.createRoundedLineBorder();
        return BorderFactory.createCompoundBorder(line,
              BorderFactory.createEmptyBorder(padding, padding, padding, padding));
    }
}
