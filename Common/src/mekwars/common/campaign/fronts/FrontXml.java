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

package mekwars.common.campaign.fronts;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import mekwars.common.campaign.fronts.FixedTrack.Condition;
import mekwars.common.chaos.ForceAdvantage;
import mekwars.common.util.SafeXml;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * Reads the files with fronts and their tracks. A file with an error is refused as a whole, because a campaign could stand
 * still at the missing part. The messages name the place for the operator.
 */
public final class FrontXml {
    /** Change this only if older versions of the program would misunderstand a new file. */
    static final String FORMAT_VERSION = "1";

    /** Keys of fronts are names of files, too. */
    private static final Pattern FRONT_KEY = Pattern.compile("[A-Za-z0-9_-]{1,60}");

    private FrontXml() {}

    /**
     * Reads the tracks that all fronts can use.
     *
     * @param file the content of the file
     *
     * @return the tracks by their keys
     *
     * @throws IOException if the file cannot be used
     */
    public static Map<String, FrontTrack> readTracks(byte[] file) throws IOException {
        Map<String, FrontTrack> tracks = new LinkedHashMap<>();
        for (Element element : getChildren(parse(file, "tracks"), "track")) {
            String key = getAttribute(element, "key");
            String attacker = element.getAttribute("attacker");
            FrontTrack track = new FrontTrack(key, getName(element), getCost(element),
                  attacker.isEmpty() ? null : find(FrontSide.class, attacker), "true".equals(element.getAttribute("once")),
                  "DEFENDER".equals(element.getAttribute("first")), getPercent(element, "percent"),
                  getPercent(element, "opposingPercent"), element.getAttribute("operation").strip());
            if (tracks.put(key, track) != null) {
                throw new IOException("Two tracks with the key " + key);
            }
        }
        return tracks;
    }

    /**
     * Reads a front.
     *
     * @param file   the content of the file
     * @param tracks the tracks from {@link #readTracks}
     *
     * @return the front
     *
     * @throws IOException if the file cannot be used
     */
    public static Front readFront(byte[] file, Map<String, FrontTrack> tracks) throws IOException {
        Element root = parse(file, "front");
        String key = getAttribute(root, "key");
        if (!FRONT_KEY.matcher(key).matches()) {
            throw new IOException("The key of a front can only have letters, digits, - and _: " + key);
        }
        Element invader = getChild(root, "invader");
        Element defender = getChild(root, "defender");
        Map<String, FrontRegion> regions = new LinkedHashMap<>();
        for (Element element : getChildren(root, "region")) {
            FrontRegion region = readRegion(element);
            if (regions.put(region.key(), region) != null) {
                throw new IOException("Two regions with the key " + region.key());
            }
        }
        try {
            return new Front(key, getName(root), getName(invader), getName(defender),
                  find(ForceAdvantage.class, getAttribute(invader, "advantage")),
                  find(ForceAdvantage.class, getAttribute(defender, "advantage")),
                  getAttributes(root, "start", "region"), regions, tracks, root.getAttribute("drawTrack"),
                  root.getAttribute("operation").strip(), root.getAttribute("planet").strip());
        } catch (IllegalArgumentException ex) {
            throw new IOException(ex.getMessage(), ex);
        }
    }

    private static FrontRegion readRegion(Element element) throws IOException {
        List<FixedTrack> fixedTracks = new ArrayList<>();
        for (Element fixed : getChildren(element, "fixedTrack")) {
            fixedTracks.add(new FixedTrack(getAttribute(fixed, "track"), find(Condition.class, getAttribute(fixed, "when")),
                  "true".equals(fixed.getAttribute("last"))));
        }
        List<String> afterLoss = getAttributes(element, "afterLoss", "region");
        if (afterLoss.size() > 1) {
            throw new IOException("A defeat can only lead to one region: " + element.getAttribute("key"));
        }
        try {
            return new FrontRegion(getAttribute(element, "key"), getName(element),
                  "true".equals(element.getAttribute("objective")), getAttributes(element, "roll", "track"), fixedTracks,
                  getAttributes(element, "afterWin", "region"), afterLoss.isEmpty() ? "" : afterLoss.getFirst(),
                  getAttributes(element, "terrain", "name"));
        } catch (IllegalArgumentException ex) {
            throw new IOException(ex.getMessage(), ex);
        }
    }

    static Element parse(byte[] file, String rootName) throws IOException {
        Element root = SafeXml.parse(file);
        if (!rootName.equals(root.getTagName()) || !FORMAT_VERSION.equals(root.getAttribute("version"))) {
            throw new IOException("Not a file with <" + rootName + " version=\"" + FORMAT_VERSION + "\">");
        }
        return root;
    }

    static List<Element> getChildren(Element parent, String tag) {
        List<Element> children = new ArrayList<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if ((node instanceof Element element) && tag.equals(element.getTagName())) {
                children.add(element);
            }
        }
        return children;
    }

    static Element getChild(Element parent, String tag) throws IOException {
        List<Element> children = getChildren(parent, tag);
        if (children.size() != 1) {
            throw new IOException("<" + parent.getTagName() + "> needs one <" + tag + ">");
        }
        return children.getFirst();
    }

    static List<String> getAttributes(Element parent, String tag, String attribute) throws IOException {
        List<String> values = new ArrayList<>();
        for (Element element : getChildren(parent, tag)) {
            values.add(getAttribute(element, attribute));
        }
        return values;
    }

    private static String getName(Element element) throws IOException {
        return getAttribute(element, "name");
    }

    static String getAttribute(Element element, String attribute) throws IOException {
        String value = element.getAttribute(attribute).strip();
        if (value.isEmpty() || value.chars().anyMatch(Character::isISOControl)) {
            throw new IOException("<" + element.getTagName() + "> needs the attribute " + attribute);
        }
        return value;
    }

    private static int getCost(Element element) throws IOException {
        String cost = getAttribute(element, "cost");
        if (!cost.matches("\\d{1,6}")) {
            throw new IOException("Not a cost: " + cost);
        }
        return Integer.parseInt(cost);
    }

    /** @return the number, or 0 if the attribute is missing and the setting of the server counts */
    private static int getPercent(Element element, String attribute) throws IOException {
        String percent = element.getAttribute(attribute).strip();
        if (percent.isEmpty()) {
            return 0;
        }
        if (!percent.matches("[1-9]\\d{0,2}")) {
            throw new IOException("Not a percentage: " + percent);
        }
        return Integer.parseInt(percent);
    }

    static <T extends Enum<T>> T find(Class<T> type, String name) throws IOException {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException ex) {
            throw new IOException("Unknown value: " + name, ex);
        }
    }
}
