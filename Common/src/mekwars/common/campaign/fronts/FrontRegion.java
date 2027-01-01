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

import java.util.List;

/**
 * A region of a front, for which both sides fight one or more battles.
 *
 * @param key         the name in files, which never changes
 * @param name        the name for players
 * @param isObjective {@code true} if the invader needs it for the victory
 * @param tracks      the keys of the tracks for 1D6, one for each result
 * @param fixedTracks the tracks that are played without rolling; the first one whose condition is fulfilled counts
 * @param afterWin    the keys of the regions between which the invader can choose after winning this one; empty if the
 *                    campaign ends
 * @param afterLoss   the key of the region to which the front returns if the invader loses; empty if the campaign ends
 * @param terrains    the names of the terrains of the server for generated maps; one of them is chosen at random
 */
public record FrontRegion(String key, String name, boolean isObjective, List<String> tracks, List<FixedTrack> fixedTracks,
                          List<String> afterWin, String afterLoss, List<String> terrains) {
    /** The results of a die. */
    static final int DIE = 6;

    /** Copies the lists and refuses a table that does not fit to the die. */
    public FrontRegion {
        tracks = List.copyOf(tracks);
        fixedTracks = List.copyOf(fixedTracks);
        afterWin = List.copyOf(afterWin);
        terrains = List.copyOf(terrains);
        if (tracks.size() != DIE) {
            throw new IllegalArgumentException(key + ": a region needs " + DIE + " tracks");
        }
    }
}
