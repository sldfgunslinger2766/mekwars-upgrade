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

/**
 * A track that is played in a region without rolling for it, if its condition is fulfilled.
 *
 * @param track     the key of the track
 * @param condition when it is played
 * @param isLast    {@code true} if it is the last possible battle for the region, {@code false} for the first one. If a
 *                  region is won by one battle, that one is both
 */
public record FixedTrack(String track, Condition condition, boolean isLast) {
    /** When a fixed track is played. */
    public enum Condition {
        /** The front is in this region for the first time. */
        FIRST_VISIT,
        /** The front came here because the invader lost another region. */
        AFTER_LOSS,
        /** The invader has won an objective before. */
        WITH_OBJECTIVE,
        /** The front is here again, and the invader has won an objective before. */
        RETURN_WITH_OBJECTIVE,
        /** Nobody has played the track in this campaign. */
        NOT_PLAYED
    }
}
