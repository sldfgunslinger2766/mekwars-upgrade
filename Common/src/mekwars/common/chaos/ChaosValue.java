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

package mekwars.common.chaos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Which values a {@link ChaosSetting} can have. Settings are saved as text.
 *
 * @param kind    the kind of value
 * @param least   the least number, for numbers
 * @param most    the highest number, for numbers
 * @param fewest  the least count, for lists of numbers
 * @param longest the highest count, for lists of numbers
 * @param choices the possible texts, for a choice
 * @param months  the number of months in each entry, for months of tracks
 */
public record ChaosValue(Kind kind, double least, double most, int fewest, int longest, List<String> choices,
                         int months) {
    /** The kinds of values. */
    public enum Kind {
        /** {@code true} or {@code false}. */
        SWITCH,
        /** A whole number. */
        NUMBER,
        /** A number with a decimal point. */
        DECIMAL,
        /** One of several texts. */
        CHOICE,
        /** The name of something that the operator has, such as a planet. */
        NAME,
        /** Whole numbers, separated by commas. */
        NUMBERS,
        /** Support points and handicap with a colon between them, such as {@code 300:12, 700:28}. */
        LEVELS,
        /** The steps of a contract term, separated by commas. A minus sign is a step that cannot be chosen. */
        TERMS,
        /** The tracks in each month of a contract for each result of 1D6, such as {@code 0-1-1, 1-0-1}. */
        MONTHS
    }

    /** {@code true} or {@code false}. */
    public static final ChaosValue SWITCH = new ChaosValue(Kind.SWITCH, 0, 0, 0, 0, List.of());
    /** The name of something that the operator has. It is not checked if it exists. */
    public static final ChaosValue NAME = new ChaosValue(Kind.NAME, 0, 0, 0, 0, List.of());
    /** The levels of a named pilot; each one needs more points than the one before. */
    public static final ChaosValue LEVELS = new ChaosValue(Kind.LEVELS, 0, 0, 0, 0, List.of());

    /** The battles of a campaign month before the downtime; 0 is a month without battles. */
    public static final ChaosValue BATTLES_PER_MONTH = number(0, 10);

    /** A step of a contract term that cannot be chosen. */
    static final String NOT_POSSIBLE = "-";

    /** Without the characters that separate settings and arguments of commands. */
    private static final Pattern NAME_PATTERN = Pattern.compile("[^\\s#|*$\\p{Cntrl}]([^#|*$\\p{Cntrl}]{0,98}[^\\s#|*$\\p{Cntrl}])?");
    private static final Pattern WHOLE_NUMBER = Pattern.compile("-?[0-9]{1,9}");
    private static final Pattern TRACKS_IN_MONTHS = Pattern.compile("[0-9](-[0-9])*");
    private static final Pattern DECIMAL_NUMBER = Pattern.compile("-?[0-9]{1,9}(\\.[0-9]{1,9})?");

    private ChaosValue(Kind kind, double least, double most, int fewest, int longest, List<String> choices) {
        this(kind, least, most, fewest, longest, choices, 0);
    }

    static ChaosValue number(int least, int most) {
        return new ChaosValue(Kind.NUMBER, least, most, 1, 1, List.of());
    }

    static ChaosValue decimal(double least, double most) {
        return new ChaosValue(Kind.DECIMAL, least, most, 1, 1, List.of());
    }

    static ChaosValue numbers(int fewest, int longest, int least, int most) {
        return new ChaosValue(Kind.NUMBERS, least, most, fewest, longest, List.of());
    }

    /**
     * @param words the possible words; one that ends with a colon needs a number after it, and an empty one stands for a
     *              number alone
     */
    static ChaosValue terms(String... words) {
        return new ChaosValue(Kind.TERMS, 0, 1000, 1, 30, List.of(words));
    }

    /**
     * @param months the number of months in each entry
     * @param tracks the number of tracks that they have together
     */
    static ChaosValue months(int months, int tracks) {
        return new ChaosValue(Kind.MONTHS, tracks, tracks, 6, 6, List.of(), months);
    }

    static ChaosValue choice(String... choices) {
        return new ChaosValue(Kind.CHOICE, 0, 0, 1, 1, List.of(choices));
    }

    /**
     * @param text a value
     *
     * @return {@code true} if the setting can have it
     */
    public boolean isValid(String text) {
        if (text == null) {
            return false;
        }
        return switch (kind) {
            case SWITCH -> "true".equals(text) || "false".equals(text);
            case CHOICE -> choices.contains(text);
            case NAME -> NAME_PATTERN.matcher(text).matches();
            case NUMBER -> WHOLE_NUMBER.matcher(text).matches() && isInRange(text);
            case DECIMAL -> DECIMAL_NUMBER.matcher(text).matches() && isInRange(text);
            case NUMBERS -> areNumbers(split(text));
            case LEVELS -> areLevels(split(text));
            case TERMS -> areTerms(split(text));
            case MONTHS -> areMonths(split(text));
        };
    }

    private boolean isInRange(String number) {
        double value = Double.parseDouble(number);
        return (value >= least) && (value <= most);
    }

    private boolean areNumbers(List<String> numbers) {
        boolean isCountAllowed = (numbers.size() >= fewest) && (numbers.size() <= longest);
        return isCountAllowed
                     && numbers.stream().allMatch(number -> WHOLE_NUMBER.matcher(number).matches() && isInRange(number));
    }

    private boolean areTerms(List<String> terms) {
        boolean isCountAllowed = (terms.size() >= fewest) && (terms.size() <= longest);
        boolean isAnyPossible = terms.stream().anyMatch(term -> !NOT_POSSIBLE.equals(term));
        return isCountAllowed && isAnyPossible
                     && terms.stream().allMatch(term -> NOT_POSSIBLE.equals(term) || isTerm(term));
    }

    private boolean isTerm(String term) {
        int numberStart = term.indexOf(':') + 1;
        String number = term.substring(numberStart);
        boolean isNumber = WHOLE_NUMBER.matcher(number).matches() && isInRange(number);
        // a word alone has no colon; otherwise the part before the number, which may be empty, is the word
        return isNumber ? choices.contains(term.substring(0, numberStart))
                     : (!term.isEmpty() && !term.endsWith(":") && choices.contains(term));
    }

    private boolean areMonths(List<String> entries) {
        return (entries.size() == fewest) && entries.stream().allMatch(this::isMonths);
    }

    private boolean isMonths(String entry) {
        if (!TRACKS_IN_MONTHS.matcher(entry).matches()) {
            return false;
        }
        List<Integer> tracks = splitMonths(entry);
        int sum = tracks.stream().mapToInt(Integer::intValue).sum();
        return (tracks.size() == months) && (sum >= least) && (sum <= most);
    }

    /** @return the tracks in each month, from a valid entry such as {@code 0-1-1} */
    static List<Integer> splitMonths(String entry) {
        return Arrays.stream(entry.split("-")).map(Integer::valueOf).toList();
    }

    private static boolean areLevels(List<String> levels) {
        int previous = 0;
        for (String level : levels) {
            String[] parts = level.split(":", -1);
            if ((parts.length != 2) || !WHOLE_NUMBER.matcher(parts[0]).matches()
                      || !WHOLE_NUMBER.matcher(parts[1]).matches()) {
                return false;
            }
            int supportPoints = Integer.parseInt(parts[0]);
            if ((supportPoints <= previous) || (Integer.parseInt(parts[1]) < 0)) {
                return false;
            }
            previous = supportPoints;
        }
        return true;
    }

    /** Separates a list; spaces around the commas do not matter. */
    static List<String> split(String text) {
        List<String> parts = new ArrayList<>();
        for (String part : text.split(",", -1)) {
            parts.add(part.strip());
        }
        return parts;
    }
}
