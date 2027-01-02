/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.common.gui;

import javax.swing.ToolTipManager;

import megamek.codeUtilities.MathUtility;
import mekwars.common.campaign.clientutils.IClientConfig;

/** How long a tooltip stays while the mouse does not move. Java takes it away after four seconds. */
public final class ToolTipTime {
    /** The name of the setting of the client, in seconds. */
    public static final String SETTING = "TOOLTIP_SECONDS";
    public static final int DEFAULT_SECONDS = 30;
    public static final int MOST_SECONDS = 600;

    private ToolTipTime() {}

    /**
     * @param setting the value of the setting
     *
     * @return the seconds; {@link #DEFAULT_SECONDS} if the value is not a number
     */
    public static int parse(String setting) {
        int seconds = (setting == null) ? DEFAULT_SECONDS : MathUtility.parseInt(setting.trim(), DEFAULT_SECONDS);
        return Math.clamp(seconds, 1, MOST_SECONDS);
    }

    /**
     * Uses the setting for all windows. MegaMek's board changes the time too, so call this again after a battle.
     *
     * @param config the settings of the client
     */
    public static void apply(IClientConfig config) {
        ToolTipManager.sharedInstance().setDismissDelay(parse(config.getParam(SETTING)) * 1000);
    }
}
