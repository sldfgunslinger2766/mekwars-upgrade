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

package mekwars.server.tools;

/**
 * Writes simple XML elements, and keeps generated elements apart from those that an operator wrote.
 */
final class XmlText {
    private static final String START = "<!-- Start of the generated entries. The map generator replaces all of them. -->";
    private static final String END = "<!-- End of the generated entries -->";

    private XmlText() {}

    /**
     * Appends one line with an element.
     *
     * @param text   receives the line
     * @param depth  the number of tabs before it
     * @param name   the name of the element
     * @param value  the text in it
     */
    static void append(StringBuilder text, int depth, String name, Object value) {
        String escaped = value.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        text.repeat("\t", depth)
              .append('<').append(name).append('>').append(escaped).append("</").append(name).append(">\n");
    }

    /**
     * Puts generated entries at the end of a file, in place of those from an earlier run.
     *
     * @param template   the text of the file
     * @param closingTag the end of the element that holds the entries, for example {@code </DOCUMENT>}
     * @param entries    the generated entries
     *
     * @return the new text of the file
     *
     * @throws IllegalArgumentException if the file has no such element
     */
    static String replaceGenerated(String template, String closingTag, String entries) {
        String text = template.replace("\r\n", "\n");
        int start = text.indexOf(START);
        int end = text.indexOf(END);
        if ((start >= 0) && (end > start)) {
            text = text.substring(0, start).stripTrailing() + "\n" + text.substring(end + END.length()).stripLeading();
        }
        int position = text.lastIndexOf(closingTag);
        if (position < 0) {
            throw new IllegalArgumentException(FactionGeneratorMessages.get("error.template", closingTag));
        }
        return "%s\n%s\n%s%s\n%s".formatted(text.substring(0, position).stripTrailing(), START, entries, END,
              text.substring(position));
    }
}
