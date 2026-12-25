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

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import megamek.logging.MMLogger;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/**
 * The factions of the Master Unit List (MUL) with the years in which they exist.
 *
 * @param factions   the factions
 * @param keys       the keys of MegaMek's factions by the {@link MulFaction#page() page} of the faction
 * @param isSupplied {@code true} if this is the list that comes with MekWars, because the current one was not available
 */
record MulFactionList(List<MulFaction> factions, Map<String, String> keys, boolean isSupplied) {
    private static final MMLogger LOGGER = MMLogger.create(MulFactionList.class);

    /** The page with all factions. The pages of the factions are not read. */
    static final String ADDRESS = "https://masterunitlist.battletech.com/factions";
    private static final String SUPPLIED_FILE = "mul-factions.txt";
    private static final String USER_AGENT = "jsoup";
    private static final int TIMEOUT_MILLISECONDS = 15_000;
    /** The page has more than 70. With fewer than this, its format has probably changed. */
    private static final int FEWEST_FACTIONS = 50;
    /** For example {@code 2,354 units · 2367–present}. */
    private static final Pattern YEARS = Pattern.compile("(\\d{4})\\s*[\\u2013-]\\s*(\\d{4}|present)\\s*$");

    /** One request is enough for all campaigns that somebody generates in a row. */
    private static MulFactionList currentList;

    /**
     * Reads the current list from the web, or the supplied one if that is not possible.
     *
     * @return the list
     *
     * @throws IOException if the supplied list cannot be read either
     */
    static synchronized MulFactionList load() throws IOException {
        if (currentList == null) {
            MulFactionList supplied = readSupplied();
            try {
                Document page = Jsoup.connect(ADDRESS).userAgent(USER_AGENT).timeout(TIMEOUT_MILLISECONDS).get();
                currentList = new MulFactionList(parse(page), supplied.keys(), false);
            } catch (IOException exception) {
                LOGGER.warn(exception, "Could not read {}. The list of factions that comes with MekWars is used.",
                      ADDRESS);
                return supplied;
            }
        }
        return currentList;
    }

    /**
     * Reads the list that comes with MekWars.
     *
     * @return the list
     *
     * @throws IOException if it is missing or damaged
     */
    static MulFactionList readSupplied() throws IOException {
        List<MulFaction> factions = new ArrayList<>();
        Map<String, String> keys = new LinkedHashMap<>();
        try (InputStream input = MulFactionList.class.getResourceAsStream(SUPPLIED_FILE)) {
            if (input == null) {
                throw new IOException(SUPPLIED_FILE);
            }
            String text = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            for (String line : text.lines().filter(line -> !line.startsWith("#")).toList()) {
                String[] values = line.split(";");
                keys.put(values[0], values[1]);
                factions.add(new MulFaction(values[0], values[5], values[4], Integer.parseInt(values[2]),
                      MulFaction.parseLastYear(values[3])));
            }
        }
        return new MulFactionList(List.copyOf(factions), Map.copyOf(keys), true);
    }

    /**
     * Finds the factions on the page of the Master Unit List.
     *
     * @param page the page
     *
     * @return the factions in the order of the page
     *
     * @throws IOException if the page does not have the expected format
     */
    static List<MulFaction> parse(Document page) throws IOException {
        List<MulFaction> factions = new ArrayList<>();
        for (Element card : page.select("a.fcard[href]")) {
            String address = card.attr("href");
            String name = card.select(".fname").text();
            Matcher years = YEARS.matcher(card.select(".fmeta").text());
            if (name.isBlank() || !years.find()) {
                throw new IOException(FactionGeneratorMessages.get("error.mulFormat", ADDRESS));
            }
            factions.add(new MulFaction(address.substring(address.lastIndexOf('/') + 1), name,
                  card.select("[data-fallback]").attr("data-fallback"), Integer.parseInt(years.group(1)),
                  MulFaction.parseLastYear(years.group(2))));
        }
        if (factions.size() < FEWEST_FACTIONS) {
            throw new IOException(FactionGeneratorMessages.get("error.mulFormat", ADDRESS));
        }
        return List.copyOf(factions);
    }
}
