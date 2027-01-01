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

package mekwars.common.campaign;

import jakarta.annotation.Nullable;
import mekwars.common.chaos.RepairTime;

/**
 * What the client knows about the campaign month of its player.
 *
 * @param number      the number of the month, or 0 if the server has sent none
 * @param isDowntime  {@code true} if the player can repair and buy, {@code false} if they are ready for battle
 * @param canSitOut   {@code true} if the player can take a downtime without a battle
 * @param battlesLeft how many battles the player can still fight in this month
 * @param isPause     {@code true} between two battles of the same month
 * @param repairTime  how much time there is for repairs during a pause
 */
public record PlayerMonthInfo(int number, boolean isDowntime, boolean canSitOut, int battlesLeft,
      boolean isPause, RepairTime repairTime) {
    /** The server does not use months, or has not sent the month yet. */
    public static final PlayerMonthInfo UNKNOWN = new PlayerMonthInfo(0, false, false, 0, false,
          RepairTime.STANDARD);
    private static final int VALUES = 6;

    /**
     * Reads the message of the server.
     *
     * @param text the number of the month, downtime, sitting out, battles left, pause and repair time,
     *             separated by {@code #}
     *
     * @return the month, or {@link #UNKNOWN} if the text is not valid
     */
    public static PlayerMonthInfo parse(String text) {
        String[] values = text.split("#");
        if (values.length < VALUES) {
            return UNKNOWN;
        }
        try {
            return new PlayerMonthInfo(Integer.parseInt(values[0]), Boolean.parseBoolean(values[1]),
                  Boolean.parseBoolean(values[2]), Integer.parseInt(values[3]), Boolean.parseBoolean(values[4]),
                  RepairTime.valueOf(values[5]));
        } catch (IllegalArgumentException exception) {
            return UNKNOWN;
        }
    }

    /**
     * @return the time for repairs between two battles of the same month, or {@code null} if there is no pause
     */
    @Nullable
    public RepairTime getPauseRepairTime() {
        return isPause ? repairTime : null;
    }

    /**
     * @return {@code true} if the player has a month
     */
    public boolean isKnown() {
        return number > 0;
    }
}
