/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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
import java.awt.Graphics;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serial;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.LineBorder;
import javax.swing.text.JTextComponent;
import javax.swing.text.html.HTMLDocument;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.StyleSheet;

import megamek.client.ui.clientGUI.GUIPreferences;
import megamek.client.ui.clientGUI.UITheme;
import megamek.client.ui.util.UIUtil;
import megamek.common.preference.PreferenceManager;
import megamek.logging.MMLogger;
import mekwars.common.campaign.clientutils.ClientProperties;
import mekwars.common.campaign.clientutils.IClientConfig;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.util.StringUtils;

/**
 * The FlatLaf themes of the client, and the colors that go with the active one.
 * <p>
 * These are the same four themes that MekHQ and MegaMek offer, and {@link ConsoleLaf} for the window style with that name. Swing gives most components the colors of the theme by
 * itself. This class serves the places that need a color of their own, for example the units in the headquarters or the
 * names of factions in the chat: it adapts these colors so that they fit a light or a dark theme and stay readable.
 */
public final class ClientTheme {
    private static final MMLogger LOGGER = MMLogger.create(ClientTheme.class);

    /** The class name of the theme that is used when the player has not chosen one. It is also MekHQ's default. */
    public static final String DEFAULT_THEME = "com.formdev.flatlaf.FlatDarculaLaf";

    /** The value of a chat color setting that means "the color of the active theme". */
    public static final String THEME_COLOR = "theme";

    private static final List<UITheme> THEMES = List.of(
          new UITheme("com.formdev.flatlaf.FlatLightLaf", "Flat Light"),
          new UITheme("com.formdev.flatlaf.FlatIntelliJLaf", "Flat IntelliJ"),
          new UITheme("com.formdev.flatlaf.FlatDarkLaf", "Flat Dark"),
          new UITheme(DEFAULT_THEME, "Flat Darcula"));

    /** The contrast between text and background that the WCAG accessibility guidelines ask for. */
    private static final double MINIMUM_CONTRAST = 4.5;
    /** Backgrounds with a higher saturation are signal colors, such as red for a damaged unit. */
    private static final float SIGNAL_SATURATION = 0.6f;

    private ClientTheme() {}

    /**
     * @return the themes that a player can choose from
     */
    public static List<UITheme> getThemes() {
        return THEMES;
    }

    /**
     * @param className the class name of a theme, as stored in the client configuration
     *
     * @return {@code true} if this is one of the themes from {@link #getThemes()}
     */
    public static boolean isAvailable(String className) {
        return THEMES.contains(new UITheme(className));
    }

    /**
     * Activates a theme and updates all windows that are already open. MegaMek's own theme setting is changed as well,
     * so that its game window looks the same.
     *
     * @param className the class name of the theme; {@link #DEFAULT_THEME} is used if it is not available
     */
    public static void apply(String className) {
        String theme = className;
        if (!ConsoleLaf.isConsoleTheme(theme) && !isAvailable(theme)) {
            LOGGER.warn("Theme {} is not available, so the default theme is used. "
                              + "Choose another one in the client configuration.", className);
            theme = DEFAULT_THEME;
        }

        try {
            UIManager.setLookAndFeel(theme);
        } catch (Exception ex) {
            LOGGER.error(ex, "Unable to activate the theme {}", theme);
            return;
        }

        GUIPreferences megaMekPreferences = GUIPreferences.getInstance();
        if (!theme.equals(megaMekPreferences.getUITheme())) {
            megaMekPreferences.setUITheme(theme);
            PreferenceManager.getInstance().save();
        }

        updateHtmlColors();
        UIUtil.updateAfterUiChange();
    }

    /**
     * @param style       the window style that the player has chosen
     * @param color       the window color that the player has chosen
     * @param chosenTheme the class name of the theme that the player has chosen
     *
     * @return the class name of the theme that the client uses; some styles do not follow the choice of the player
     */
    public static String getTheme(WindowStyle style, WindowColor color, String chosenTheme) {
        return (style == WindowStyle.CONSOLE) ? ConsoleLaf.getClassName(color) : chosenTheme;
    }

    /**
     * @param config the settings of the client
     *
     * @return the class name of the theme that the client uses with these settings
     */
    public static String getTheme(IClientConfig config) {
        return getTheme(WindowStyle.parse(config.getParam(WindowStyle.SETTING)),
              WindowColor.parse(config.getParam(WindowColor.SETTING)), config.getParam("LOOKANDFEEL"));
    }

    /**
     * Activates the theme that the player has chosen in the client, for a program that runs without the client but in
     * the same folder.
     */
    public static void applyClientTheme() {
        apply(getClientTheme(Path.of(IClientConfig.CONFIG_FILE)));
    }

    /**
     * @param clientConfig the configuration file of the client
     *
     * @return the class name of the theme that the client uses with this file; the theme of MegaMek if there is no
     *       client here
     */
    static String getClientTheme(Path clientConfig) {
        if (!Files.isRegularFile(clientConfig)) {
            return GUIPreferences.getInstance().getUITheme();
        }
        // the client may have saved the setting as LOOK_AND_FEEL
        Properties settings = new ClientProperties();
        try (InputStream file = Files.newInputStream(clientConfig)) {
            settings.load(file);
        } catch (IOException | IllegalArgumentException ex) {
            LOGGER.warn("Cannot read the theme from {}: {}", clientConfig, ex.getMessage());
        }
        // the client does the same if the player has not chosen a theme
        String theme = settings.getProperty("LOOKANDFEEL", DEFAULT_THEME);
        return getTheme(WindowStyle.parse(settings.getProperty(WindowStyle.SETTING)),
              WindowColor.parse(settings.getProperty(WindowColor.SETTING)),
              isAvailable(theme) ? theme : DEFAULT_THEME);
    }

    /**
     * Swing shows HTML text in black and links in blue unless told otherwise. All HTML documents share one style sheet,
     * so changing that one is enough.
     */
    private static void updateHtmlColors() {
        StyleSheet styleSheet = new HTMLEditorKit().getStyleSheet();
        styleSheet.addRule(getBodyRule(getTextColor()));
        styleSheet.addRule(String.format("a { color: %s; }", StringUtils.color2html(getLinkColor())));
    }

    private static String getBodyRule(Color color) {
        return String.format("body { color: %s; }", StringUtils.color2html(color));
    }

    /**
     * @return {@code true} if the active theme shows light text on a dark background
     */
    public static boolean isDark() {
        return luminance(getBackgroundColor()) < luminance(getTextColor());
    }

    /**
     * @return the normal text color of the active theme
     */
    public static Color getTextColor() {
        return themeColor("Label.foreground", Color.BLACK);
    }

    /**
     * @return the background color of panels in the active theme
     */
    public static Color getBackgroundColor() {
        return themeColor("Panel.background", Color.WHITE);
    }

    private static Color getLinkColor() {
        return themeColor("Component.linkColor", Color.BLUE);
    }

    private static Color themeColor(String key, Color fallback) {
        Color color = UIManager.getColor(key);
        return (color == null) ? fallback : color;
    }

    /**
     * Converts a background color that was made for light themes to one that fits the active theme. Light themes use it
     * unchanged. In dark themes signal colors are dimmed, and pale colors become dark ones; a pale color that was
     * darker than another one, for example for a heavier unit, then becomes the lighter one of the two.
     *
     * @param lightThemeColor the background color for light themes
     *
     * @return the background color for the active theme
     */
    public static Color adaptBackground(Color lightThemeColor) {
        if (!isDark()) {
            return lightThemeColor;
        }

        int red = lightThemeColor.getRed();
        int green = lightThemeColor.getGreen();
        int blue = lightThemeColor.getBlue();
        float saturation = Color.RGBtoHSB(red, green, blue, null)[1];
        float factor = 0.6f;
        if (saturation < SIGNAL_SATURATION) {
            float brightness = (Math.max(red, Math.max(green, blue)) + Math.min(red, Math.min(green, blue))) / 510f;
            float newBrightness = Math.clamp(0.23f + ((0.87f - brightness) * 0.6f), 0.15f, 0.45f);
            factor = newBrightness / Math.max(brightness, 0.01f);
        }

        return new Color(scale(red, factor), scale(green, factor), scale(blue, factor));
    }

    private static int scale(int channel, float factor) {
        return Math.clamp(Math.round(channel * factor), 0, 255);
    }

    /**
     * Gives a component a background color with a meaning, adapted to the active theme, and a text color that is
     * readable on it.
     *
     * @param component       the component to color
     * @param lightThemeColor the background color for light themes; see {@link #adaptBackground(Color)}
     */
    public static void setStatusBackground(Component component, Color lightThemeColor) {
        Color background = adaptBackground(lightThemeColor);
        component.setBackground(background);
        component.setForeground(readable(getTextColor(), background));
    }

    /**
     * Gives a table cell the normal colors of the table.
     *
     * @param cell    the component that draws the cell
     * @param table   the table it belongs to
     * @param striped {@code true} for a slightly different background, to tell rows apart
     */
    public static void setTableColors(Component cell, JComponent table, boolean striped) {
        Color background = table.getBackground();
        Color foreground = table.getForeground();
        cell.setBackground(striped ? mix(background, foreground, 0.12f) : background);
        cell.setForeground(foreground);
    }

    /**
     * Changes a text color just as much as needed to make it readable on a background. Colors of factions and players
     * are chosen without knowing the theme, so for example dark blue has to become lighter in a dark theme.
     *
     * @param text       the wanted text color
     * @param background the color behind the text
     *
     * @return the text color, or a lighter or darker version of it
     */
    public static Color readable(Color text, Color background) {
        if (contrast(text, background) >= MINIMUM_CONTRAST) {
            return text;
        }

        boolean lighten = contrast(Color.WHITE, background) >= contrast(Color.BLACK, background);
        Color target = lighten ? Color.WHITE : Color.BLACK;
        for (float amount = 0.1f; amount < 1.0f; amount += 0.1f) {
            Color candidate = mix(text, target, amount);
            if (contrast(candidate, background) >= MINIMUM_CONTRAST) {
                return candidate;
            }
        }
        return target;
    }

    /**
     * Does the same as {@link #readable(Color, Color)} for a color in HTML text, for example in a menu item or tooltip.
     *
     * @param htmlColor  an HTML color name or code
     * @param background the name of the background color in the active theme, for example {@code "ToolTip.background"}
     *
     * @return the code of the readable color, or the given text if it is not a color
     */
    public static String readableHtml(String htmlColor, String background) {
        Color color = new StyleSheet().stringToColor(htmlColor);
        if (color == null) {
            return htmlColor;
        }
        return StringUtils.color2html(readable(color, themeColor(background, getBackgroundColor())));
    }

    private static Color mix(Color first, Color second, float amount) {
        return new Color(mix(first.getRed(), second.getRed(), amount),
              mix(first.getGreen(), second.getGreen(), amount),
              mix(first.getBlue(), second.getBlue(), amount));
    }

    private static int mix(int first, int second, float amount) {
        return Math.round(first + ((second - first) * amount));
    }

    private static double contrast(Color first, Color second) {
        double firstLuminance = luminance(first);
        double secondLuminance = luminance(second);
        return (Math.max(firstLuminance, secondLuminance) + 0.05) / (Math.min(firstLuminance, secondLuminance) + 0.05);
    }

    /** The relative luminance as defined by the WCAG, from 0 (black) to 1 (white). */
    private static double luminance(Color color) {
        return (0.2126 * linear(color.getRed())) + (0.7152 * linear(color.getGreen())) + (0.0722 * linear(color.getBlue()));
    }

    private static double linear(int channel) {
        double value = channel / 255.0;
        return (value <= 0.04045) ? (value / 12.92) : Math.pow((value + 0.055) / 1.055, 2.4);
    }

    /**
     * @return a thin line in the border color of the theme that is active when the border is drawn
     */
    public static Border createLineBorder() {
        return new ThemeLineBorder();
    }

    /**
     * Gives a component of the chat the colors from the client configuration, or those of the theme if the player has
     * not set any.
     *
     * @param component a chat text, the chat input field, or the user list
     * @param client    the client that has the configuration
     */
    public static void applyChatColors(JComponent component, IClient client) {
        String background = client.getConfigParam("BACKGROUND_COLOR");
        String text = client.getConfigParam("CHAT_FONT_COLOR");
        boolean isThemeText = isThemeColor(text);

        component.setBackground(isThemeColor(background) ? null : StringUtils.html2Color(background));
        component.setForeground(isThemeText ? null : StringUtils.html2Color(text));
        if ((component instanceof JTextComponent textComponent) && !(component instanceof JEditorPane)) {
            textComponent.setCaretColor(isThemeText ? null : StringUtils.html2Color(text));
        }

        if ((component instanceof JEditorPane editorPane) && (editorPane.getDocument() instanceof HTMLDocument document)) {
            Color color = isThemeText ? getTextColor() : StringUtils.html2Color(text);
            document.getStyleSheet().addRule(getBodyRule(color));
        }

        // This sets the colors of the theme where there is no other color, and shows the new text color.
        component.updateUI();
    }

    /**
     * @param setting the value of a chat color setting
     *
     * @return {@code true} if the color of the theme should be used
     */
    public static boolean isThemeColor(String setting) {
        return setting.isBlank() || setting.equalsIgnoreCase(THEME_COLOR);
    }

    /**
     * Inverts a color for the option "invert chat color".
     *
     * @param htmlColor an HTML color, or {@link #THEME_COLOR}
     *
     * @return the inverted color; the color of the theme always fits and stays unchanged
     */
    public static String invertChatColor(String htmlColor) {
        if (isThemeColor(htmlColor)) {
            return htmlColor;
        }
        return StringUtils.color2html(StringUtils.invertColor(StringUtils.html2Color(htmlColor)));
    }

    /** A line border that looks up its color each time it is drawn, so it follows a change of the theme. */
    private static class ThemeLineBorder extends LineBorder {
        @Serial
        private static final long serialVersionUID = 1L;

        ThemeLineBorder() {
            super(Color.GRAY);
        }

        @Override
        public void paintBorder(Component component, Graphics graphics, int x, int y, int width, int height) {
            lineColor = themeColor("Component.borderColor", Color.GRAY);
            super.paintBorder(component, graphics, x, y, width, height);
        }
    }
}
