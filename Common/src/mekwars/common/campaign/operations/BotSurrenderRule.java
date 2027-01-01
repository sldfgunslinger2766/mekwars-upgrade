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

package mekwars.common.campaign.operations;

import java.util.function.UnaryOperator;

import megamek.codeUtilities.MathUtility;

/**
 * When a bot may give up a battle. The campaign server sends it to the host, which decides for the bots.
 *
 * @param minimumRounds the rounds that have to be played before; 0 if the bot may give up at any time
 */
public record BotSurrenderRule(int minimumRounds) {
    /** The name of the setting, in the campaign configuration and in operations */
    public static final String KEY = "BotMinimumRounds";
    /** The message that tells a host about it */
    public static final String TOKEN = "BSR";
    /** The rule of a host that the campaign server has not told anything */
    public static final BotSurrenderRule ANY_TIME = new BotSurrenderRule(0);

    /**
     * @param operation     the kind of the battle. A negative number there means that the server decides.
     * @param configuration returns the value of a key of the campaign configuration
     *
     * @return the rule for the battle
     */
    public static BotSurrenderRule of(Operation operation, UnaryOperator<String> configuration) {
        int rounds = MathUtility.parseInt(operation.getValue(KEY).trim(), -1);
        return parse((rounds >= 0) ? Integer.toString(rounds) : configuration.apply(KEY));
    }

    /**
     * @param text what follows the token in the message
     *
     * @return the rule, without a limit if the text is not a number
     */
    public static BotSurrenderRule parse(String text) {
        return new BotSurrenderRule(Math.max(0, MathUtility.parseInt(text.trim(), 0)));
    }

    /**
     * @return the message for the host
     */
    public String toMessage() {
        return TOKEN + "|" + minimumRounds;
    }
}
