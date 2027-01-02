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

import java.io.Serial;
import java.util.Properties;
import javax.swing.UIDefaults;

import com.formdev.flatlaf.FlatDarkLaf;

/**
 * The theme of the window style {@link WindowStyle#CONSOLE}: dark, with one main color, like the newer windows of MekHQ.
 * {@code ConsoleLaf.properties} says which part of a window has which color of the {@link WindowColor}.
 * <p>
 * Each color has a class of its own, because Swing and MegaMek find themes by the names of their classes.
 */
public abstract class ConsoleLaf extends FlatDarkLaf {
    @Serial
    private static final long serialVersionUID = 1L;

    private final WindowColor color;

    private ConsoleLaf(WindowColor color) {
        this.color = color;
    }

    /**
     * @param color the color that the player has chosen
     *
     * @return the class name of the theme with this color
     */
    public static String getClassName(WindowColor color) {
        return switch (color) {
            case STEEL -> Steel.class.getName();
            case CYAN -> Cyan.class.getName();
            case BLUE -> Blue.class.getName();
            case VIOLET -> Violet.class.getName();
            case RED -> Red.class.getName();
            case ORANGE -> Orange.class.getName();
            case YELLOW -> Yellow.class.getName();
        };
    }

    /**
     * @param className the class name of a theme
     *
     * @return {@code true} if it is one of the themes in this class
     */
    static boolean isConsoleTheme(String className) {
        for (WindowColor color : WindowColor.values()) {
            if (getClassName(color).equals(className)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String getName() {
        return "MekWars Console " + color.name();
    }

    @Override
    public String getDescription() {
        return "Dark with one main color, like the newer windows of MekHQ";
    }

    /** Gives the variables of the properties file the chosen color. */
    @Override
    protected Properties getAdditionalDefaults() {
        Properties defaults = new Properties();
        color.getPalette().forEach((name, rgb) -> defaults.setProperty("@" + name, String.format("#%06X", rgb)));
        return defaults;
    }

    /** Gives the titles of windows and of frames in them the font of the headings. */
    @Override
    public UIDefaults getDefaults() {
        UIDefaults defaults = super.getDefaults();
        UIDefaults.ActiveValue headingFont = table -> WindowParts.createConsoleHeadingFont(table.getFont("Label.font"));
        defaults.put("TitlePane.font", headingFont);
        defaults.put("TitledBorder.font", headingFont);
        return defaults;
    }

    /** The theme with {@link WindowColor#STEEL}. */
    public static final class Steel extends ConsoleLaf {
        @Serial
        private static final long serialVersionUID = 1L;

        public Steel() {
            super(WindowColor.STEEL);
        }
    }

    /** The theme with {@link WindowColor#CYAN}. */
    public static final class Cyan extends ConsoleLaf {
        @Serial
        private static final long serialVersionUID = 1L;

        public Cyan() {
            super(WindowColor.CYAN);
        }
    }

    /** The theme with {@link WindowColor#BLUE}. */
    public static final class Blue extends ConsoleLaf {
        @Serial
        private static final long serialVersionUID = 1L;

        public Blue() {
            super(WindowColor.BLUE);
        }
    }

    /** The theme with {@link WindowColor#VIOLET}. */
    public static final class Violet extends ConsoleLaf {
        @Serial
        private static final long serialVersionUID = 1L;

        public Violet() {
            super(WindowColor.VIOLET);
        }
    }

    /** The theme with {@link WindowColor#RED}. */
    public static final class Red extends ConsoleLaf {
        @Serial
        private static final long serialVersionUID = 1L;

        public Red() {
            super(WindowColor.RED);
        }
    }

    /** The theme with {@link WindowColor#ORANGE}. */
    public static final class Orange extends ConsoleLaf {
        @Serial
        private static final long serialVersionUID = 1L;

        public Orange() {
            super(WindowColor.ORANGE);
        }
    }

    /** The theme with {@link WindowColor#YELLOW}. */
    public static final class Yellow extends ConsoleLaf {
        @Serial
        private static final long serialVersionUID = 1L;

        public Yellow() {
            super(WindowColor.YELLOW);
        }
    }
}
