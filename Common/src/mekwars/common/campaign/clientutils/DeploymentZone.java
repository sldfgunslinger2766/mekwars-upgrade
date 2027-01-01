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

package mekwars.common.campaign.clientutils;

import megamek.common.OffBoardDirection;
import megamek.common.Player;
import megamek.common.loaders.MapSettings;
import mekwars.common.campaign.Buildings;

/**
 * Translates the deployment zones of the campaign server for MegaMek.
 * <p>
 * The server also knows "deep" zones, which are away from the edge of the map. MegaMek had the same zones with the same
 * numbers, but replaced them with a distance from the edge. It takes the old numbers for zones that are drawn on the map,
 * and its window for the settings of a player fails with them, so they must never reach it.
 */
public final class DeploymentZone {
    /** The difference between the number of a deep zone and that of the same zone at the edge */
    private static final int DEEP_DIFFERENCE = Buildings.NORTHWEST_DEEP - Buildings.NORTHWEST;
    /** A deep zone begins after this part of the map: a fifth, as in the versions of MegaMek that had deep zones */
    private static final int OFFSET_DIVISOR = 5;

    private DeploymentZone() {}

    /**
     * @param zone a zone in the numbers of the campaign server, see {@link Buildings}
     *
     * @return {@code true} if it is away from the edge
     */
    public static boolean isDeep(int zone) {
        return (zone >= Buildings.NORTHWEST_DEEP) && (zone <= Buildings.WEST_DEEP);
    }

    /**
     * @param zone a zone in the numbers of the campaign server
     *
     * @return the number of MegaMek. For a deep zone this is the zone at the same edge, which also needs
     *       {@link #getOffset}.
     */
    public static int getStartingPosition(int zone) {
        return isDeep(zone) ? (zone - DEEP_DIFFERENCE) : zone;
    }

    /**
     * @param zone a zone in the numbers of the campaign server
     * @param map  the map of the battle
     *
     * @return how many hexes the zone is away from the edge, 0 if it is not deep. MegaMek has only one distance for both
     *       edges of a corner, so the shorter side of the map counts there.
     */
    public static int getOffset(int zone, MapSettings map) {
        if (!isDeep(zone)) {
            return 0;
        }
        int width = map.getBoardWidth() * map.getMapWidth();
        int height = map.getBoardHeight() * map.getMapHeight();
        int length = switch (zone) {
            case Buildings.NORTH_DEEP, Buildings.SOUTH_DEEP -> height;
            case Buildings.EAST_DEEP, Buildings.WEST_DEEP -> width;
            default -> Math.min(width, height);
        };
        return length / OFFSET_DIVISOR;
    }

    /**
     * Lets a player deploy in a zone.
     *
     * @param player the player in MegaMek, who still has to be sent to the host
     * @param zone   a zone in the numbers of the campaign server
     * @param map    the map of the battle
     */
    public static void assign(Player player, int zone, MapSettings map) {
        player.setStartingPos(getStartingPosition(zone));
        player.setStartOffset(getOffset(zone, map));
    }

    /**
     * @param zone a zone in the numbers of the campaign server
     *
     * @return the side of the map on which units of the player are that stay off the map, such as artillery
     */
    public static OffBoardDirection getOffBoardDirection(int zone) {
        return switch (getStartingPosition(zone)) {
            case Buildings.EAST -> OffBoardDirection.EAST;
            case Buildings.SOUTHEAST, Buildings.SOUTH, Buildings.SOUTHWEST -> OffBoardDirection.SOUTH;
            case Buildings.WEST -> OffBoardDirection.WEST;
            default -> OffBoardDirection.NORTH;
        };
    }
}
