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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import mekwars.common.chaos.ForceAdvantage;

/**
 * A front as an operator describes it in a file: its sides, its regions, and where a victory or a defeat leads. It never
 * changes while the campaign runs; {@link FrontState} says how the campaign stands.
 *
 * @param key               the name in files, which never changes
 * @param name              the name for players
 * @param invader           the name of the invader
 * @param defender          the name of the defender
 * @param invaderAdvantage  what the invader is better at
 * @param defenderAdvantage what the defender is better at
 * @param starts            the keys of the regions between which the invader can choose at the beginning
 * @param regions           all regions by their keys
 * @param tracks            the tracks that they use, by their keys
 * @param drawTrack         the key of a track that the invader must have won for a draw, or an empty text
 * @param operation         the name of the operation for its battles, or an empty text for the setting of the server
 * @param planet            the name of the planet for its battles, or an empty text for the setting of the server
 */
public record Front(String key, String name, String invader, String defender, ForceAdvantage invaderAdvantage,
                    ForceAdvantage defenderAdvantage, List<String> starts, Map<String, FrontRegion> regions,
                    Map<String, FrontTrack> tracks, String drawTrack, String operation, String planet) {
    /** Copies the collections and refuses a front with a region or track that does not exist. */
    public Front {
        starts = List.copyOf(starts);
        regions = Map.copyOf(new LinkedHashMap<>(regions));
        tracks = Map.copyOf(new LinkedHashMap<>(tracks));
        List<String> usedRegions = new ArrayList<>(starts);
        List<String> usedTracks = new ArrayList<>();
        for (FrontRegion region : regions.values()) {
            usedRegions.addAll(region.afterWin());
            if (!region.afterLoss().isEmpty()) {
                usedRegions.add(region.afterLoss());
            }
            usedTracks.addAll(region.tracks());
            region.fixedTracks().forEach(fixed -> usedTracks.add(fixed.track()));
        }
        if (!drawTrack.isEmpty()) {
            usedTracks.add(drawTrack);
        }
        usedRegions.removeAll(regions.keySet());
        usedTracks.removeAll(tracks.keySet());
        boolean hasObjective = regions.values().stream().anyMatch(FrontRegion::isObjective);
        if (starts.isEmpty() || !hasObjective || !usedRegions.isEmpty() || !usedTracks.isEmpty()) {
            throw new IllegalArgumentException(key + ": no start, no objective, or unknown names: " + usedRegions + " "
                                                     + usedTracks);
        }
    }

    /**
     * @param side a side
     *
     * @return what it is better at
     */
    public ForceAdvantage getAdvantage(FrontSide side) {
        return (side == FrontSide.INVADER) ? invaderAdvantage : defenderAdvantage;
    }

    /** @return how many regions the invader needs for the victory */
    public int countObjectives() {
        return (int) regions.values().stream().filter(FrontRegion::isObjective).count();
    }
}
