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

package mekwars.common.campaign.battle;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/**
 * What the host of a battle reports about it while it is fought, so that the campaign server also knows it if the host
 * is lost. The result of the battle is a report of its own.
 *
 * @param isNew    whether a new battle has begun, so that earlier facts do not count any more
 * @param round    the last round that was played
 * @param isOver   whether the battle is decided
 * @param isForced whether players or bots have ended the battle, instead of a victory condition
 * @param units    the units about which there is something new
 */
public record BattleFacts(boolean isNew, int round, boolean isOver, boolean isForced, List<UnitFacts> units) {
    /** The start of the message to the campaign server */
    public static final String COMMAND = "BFR";

    private static final int HEADER_FIELDS = 4;

    /** Copies the units. */
    public BattleFacts {
        units = List.copyOf(units);
    }

    /**
     * @param text the text of {@link #toString()}
     *
     * @return the facts
     *
     * @throws IllegalArgumentException if the text is damaged
     */
    public static BattleFacts parse(String text) {
        String[] parts = text.split("#", -1);
        String[] header = parts[0].split("\\*", -1);
        if (header.length != HEADER_FIELDS) {
            throw new IllegalArgumentException("Wrong facts of a battle: " + parts[0]);
        }
        List<UnitFacts> units = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            units.add(UnitFacts.parse(parts[i]));
        }
        return new BattleFacts(Boolean.parseBoolean(header[0]), Integer.parseInt(header[1]),
              Boolean.parseBoolean(header[2]), Boolean.parseBoolean(header[3]), units);
    }

    /**
     * @param news the next report about this battle, or the first one about a new battle
     *
     * @return all that is known now
     */
    public BattleFacts add(BattleFacts news) {
        if (news.isNew) {
            return news;
        }
        TreeMap<Integer, UnitFacts> known = new TreeMap<>();
        for (UnitFacts unit : units) {
            known.put(unit.gameId(), unit);
        }
        for (UnitFacts unit : news.units) {
            known.put(unit.gameId(), unit.keepMomentsOf(known.get(unit.gameId())));
        }
        return new BattleFacts(isNew, news.round, news.isOver, news.isForced, new ArrayList<>(known.values()));
    }

    /**
     * @return the message to the campaign server
     */
    public String toMessage() {
        return COMMAND + "|" + this;
    }

    @Override
    public String toString() {
        StringBuilder text = new StringBuilder();
        text.append(isNew).append('*').append(round).append('*').append(isOver).append('*').append(isForced);
        for (UnitFacts unit : units) {
            text.append('#').append(unit);
        }
        return text.toString();
    }
}
