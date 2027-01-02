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

import java.util.Objects;

import jakarta.annotation.Nullable;
import megamek.common.OffBoardDirection;

/**
 * What the host of a battle knows about a unit. These are facts only: what they are worth is for the campaign server.
 *
 * @param gameId         the number of the unit in the battle
 * @param campaignId     the number of the unit in the campaign, or -1. Only valid together with the owner: support units
 *                       can have the number of a unit of somebody else.
 * @param owner          the name of the player or bot with this unit
 * @param team           the team of the owner, which also shows for whom the bot of a player fights
 * @param battleValue    the battle value at the beginning, for units that the campaign does not know
 * @param start          where the unit is deployed, as in {@link megamek.common.board.Board#START_N}; from this follows
 *                       its own edge of the map
 * @param state          what has become of the unit
 * @param edge           the edge over which the unit has left, or {@link OffBoardDirection#NONE}
 * @param isCommander    whether the unit has the commander of its side
 * @param isPilotKilled  whether the pilot or crew is dead, also if they had left the unit before
 * @param crippledSince  since when the unit has crippling damage, or {@code null} if it has none
 * @param goneSince      when the unit was destroyed, captured or left, or {@code null}
 */
public record UnitFacts(int gameId, int campaignId, String owner, int team, int battleValue, int start, State state,
      OffBoardDirection edge, boolean isCommander, boolean isPilotKilled, @Nullable BattleMoment crippledSince,
      @Nullable BattleMoment goneSince) {

    /** What has become of a unit */
    public enum State {
        /** It is on the map. */
        ON_MAP,
        /** It is not deployed, or fights from outside the map. */
        OFF_MAP,
        /** It has left the map. */
        LEFT,
        CAPTURED,
        DESTROYED;

        /**
         * @return whether the unit takes no more part in the battle
         */
        public boolean isGone() {
            return (this == LEFT) || (this == CAPTURED) || (this == DESTROYED);
        }
    }

    private static final String SEPARATOR = "*";
    private static final String NO_MOMENT = "-";
    private static final int FIELDS = 12;

    /** Replaces what would break the message. */
    public UnitFacts {
        owner = owner.trim().replaceAll("[*#|]", "_");
    }

    /**
     * @param text the text of {@link #toString()}
     *
     * @return the facts
     *
     * @throws IllegalArgumentException if the text is damaged
     */
    static UnitFacts parse(String text) {
        String[] fields = text.split("\\*", -1);
        if (fields.length != FIELDS) {
            throw new IllegalArgumentException("Wrong number of facts: " + text);
        }
        return new UnitFacts(Integer.parseInt(fields[0]), Integer.parseInt(fields[1]), fields[2],
              Integer.parseInt(fields[3]), Integer.parseInt(fields[4]), Integer.parseInt(fields[5]),
              State.valueOf(fields[6]), OffBoardDirection.valueOf(fields[7]), Boolean.parseBoolean(fields[8]),
              Boolean.parseBoolean(fields[9]), parseMoment(fields[10]), parseMoment(fields[11]));
    }

    @Nullable
    private static BattleMoment parseMoment(String text) {
        return NO_MOMENT.equals(text) ? null : BattleMoment.parse(text);
    }

    /**
     * A host that has loaded a saved battle does not know when something happened before. So the earlier moment counts if
     * both facts say that it has happened. Nor does it know where a unit was deployed that has left.
     *
     * @param earlier what was known about the same unit before
     *
     * @return these facts with the moments and the start that were known already
     */
    UnitFacts keepMomentsOf(@Nullable UnitFacts earlier) {
        if (earlier == null) {
            return this;
        }
        BattleMoment gone = (state == earlier.state) ? first(goneSince, earlier.goneSince) : goneSince;
        return new UnitFacts(gameId, campaignId, owner, team, battleValue, earlier.start, state, edge, isCommander,
              isPilotKilled, first(crippledSince, earlier.crippledSince), gone);
    }

    @Nullable
    private static BattleMoment first(@Nullable BattleMoment now, @Nullable BattleMoment earlier) {
        if ((now == null) || (earlier == null)) {
            return now;
        }
        return (earlier.compareTo(now) < 0) ? earlier : now;
    }

    @Override
    public String toString() {
        return String.join(SEPARATOR, String.valueOf(gameId), String.valueOf(campaignId), owner, String.valueOf(team),
              String.valueOf(battleValue), String.valueOf(start), state.name(), edge.name(),
              String.valueOf(isCommander), String.valueOf(isPilotKilled),
              Objects.toString(crippledSince, NO_MOMENT), Objects.toString(goneSince, NO_MOMENT));
    }
}
