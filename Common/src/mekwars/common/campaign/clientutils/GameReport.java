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

import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.StringTokenizer;

import megamek.common.units.Entity;
import megamek.logging.MMLogger;
import mekwars.common.GameInterface;
import mekwars.common.campaign.Buildings;
import mekwars.common.campaign.bot.PlayerBots;

/**
 * Builds the text that reports the result of a finished game to the campaign server. Used by clients that host a game
 * and by the server when it resolves a battle itself.
 */
public final class GameReport {
    private static final MMLogger LOGGER = MMLogger.create(GameReport.class);

    private GameReport() {}

    /**
     * Lists the winners and the final state of every unit that does not belong to a bot.
     *
     * @param myGame               the finished game
     * @param usingAdvancedRepairs {@code true} to include detailed damage
     * @param buildingTemplate     the buildings in the game, or {@code null} if there are none
     *
     * @return the report, with entries separated by {@code #}
     */
    public static StringBuilder prepareReport(GameInterface myGame, boolean usingAdvancedRepairs,
          Buildings buildingTemplate) {
        StringBuilder result = new StringBuilder();
        String name = "";
        // Parse the real player name from the Modified In game one..
        StringBuilder winnerName = new StringBuilder();
        if (myGame.hasWinner()) {

            int numberOfWinners = 0;
            // Multiple Winners
            List<String> winners = myGame.getWinners();

            LOGGER.debug("Winners: {}", winners);

            for (String winner : winners) {
                StringTokenizer st = new StringTokenizer(winner, "~");
                name = "";
                while (st.hasMoreElements()) {
                    name = st.nextToken().trim();
                }
                // some players set themselves as a team of 1.
                // This keeps that from happening.
                if (numberOfWinners > 0) {
                    winnerName.append("*");
                }
                numberOfWinners++;

                winnerName.append(name);
            }
            if (winnerName.toString().endsWith("*")) {
                winnerName = new StringBuilder(winnerName.substring(0, winnerName.length() - 1));
            }
            winnerName.append("#");
        } else {
            winnerName = new StringBuilder("DRAW#");
        }

        result.append(winnerName);

        // Report the mek stat
        Enumeration<Entity> en = myGame.getDevastatedEntities();
        while (en.hasMoreElements()) {
            Entity ent = en.nextElement();
            if (PlayerBots.isBotOfPlayer(ent.getOwner())) {
                continue;
            }
            result.append(SerializeEntity.serializeEntity(ent, true, false, usingAdvancedRepairs));
            result.append("#");
        }
        en = myGame.getGraveyardEntities();
        while (en.hasMoreElements()) {
            Entity ent = en.nextElement();
            if (PlayerBots.isBotOfPlayer(ent.getOwner())) {
                continue;
            }
            result.append(SerializeEntity.serializeEntity(ent, true, false, usingAdvancedRepairs));
            result.append("#");

        }
        Iterator<Entity> en2 = myGame.getEntities();
        while (en2.hasNext()) {
            Entity ent = en2.next();
            if (PlayerBots.isBotOfPlayer(ent.getOwner())) {
                continue;
            }
            result.append(SerializeEntity.serializeEntity(ent, true, false, usingAdvancedRepairs));
            result.append("#");
        }
        en = myGame.getRetreatedEntities();
        while (en.hasMoreElements()) {
            Entity ent = en.nextElement();
            if (PlayerBots.isBotOfPlayer(ent.getOwner())) {
                continue;
            }
            result.append(SerializeEntity.serializeEntity(ent, true, false, usingAdvancedRepairs));
            result.append("#");
        }

        if (buildingTemplate != null) {
            result.append("BL*").append(buildingTemplate);
        }
        LOGGER.info("CR|{}", result);
        return result;
    }
}
