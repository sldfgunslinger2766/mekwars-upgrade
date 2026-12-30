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

package mekwars.common.campaign.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import megamek.client.bot.AIType;
import megamek.client.bot.BotClient;
import megamek.common.Player;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Tests the choice of the bot, and which bots the campaign knows. */
class PlayerBotsTest {
    private static Player player(String name, boolean isBot) {
        Player player = new Player(1, name);
        player.setBot(isBot);
        return player;
    }

    @Test
    void operatorChoosesTheBot() {
        assertEquals(AIType.CASPAR, PlayerBots.parseType("caspar"));
        assertEquals(AIType.PRINCESS, PlayerBots.parseType("Princess"));
        assertEquals(AIType.PRINCESS, PlayerBots.parseType("-1"));
    }

    @ParameterizedTest
    @EnumSource(AIType.class)
    void everyBotCanBeMade(AIType type) {
        BotClient bot = PlayerBots.create(type, "Bot 1", "127.0.0.1", 1);
        try {
            assertEquals(type, bot.getAIType());
        } finally {
            bot.die();
        }
    }

    @Test
    void campaignKnowsItsOwnBots() {
        assertTrue(PlayerBots.isBotOfPlayer(player("Princess 1", true)));
        assertFalse(PlayerBots.isBotOfPlayer(player("[Bot] Davion", true)));
        assertFalse(PlayerBots.isBotOfPlayer(player("Princess 1", false)));
    }
}
