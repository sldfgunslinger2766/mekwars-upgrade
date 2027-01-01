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
package mekwars.common.chaos;

import java.text.MessageFormat;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

import mekwars.common.Unit;
import mekwars.common.chaos.StartForceRules.Limit;
import mekwars.common.chaos.StartForceRules.Line;

/** Names the limits of the force at the start of the campaign, for the messages of the server and the window of the client. */
public final class StartForceText {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.chaos.StartForceText");

    private StartForceText() {}

    /**
     * @param line a limit
     *
     * @return its name, such as "Heavy units"
     */
    public static String getName(Line line) {
        boolean isWeight = (line.limit() == Limit.MOST_OF_WEIGHT) || (line.limit() == Limit.LEAST_OF_WEIGHT);
        String detail = isWeight ? Unit.getWeightClassDesc(line.index()) : Unit.getTypeClassDesc(line.index());
        return MessageFormat.format(MESSAGES.getString(line.limit().name()), detail);
    }

    /**
     * @param line a limit
     *
     * @return how much of it is used, such as "3 of at most 4"
     */
    public static String getNumbers(Line line) {
        return MessageFormat.format(MESSAGES.getString(line.isLeast() ? "least" : "most"), line.used(), line.allowed());
    }

    /**
     * @param lines limits
     *
     * @return their names and numbers in one sentence
     */
    public static String describe(List<Line> lines) {
        return lines.stream().map(line -> getName(line) + ": " + getNumbers(line)).collect(Collectors.joining("; "));
    }
}
