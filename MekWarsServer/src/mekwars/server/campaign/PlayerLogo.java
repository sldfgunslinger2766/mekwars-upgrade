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

package mekwars.server.campaign;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Checks the logos of players. A logo is the address of a picture, which the save of the player and the messages to
 * other players contain, so it must not have characters with a meaning there.
 */
public final class PlayerLogo {
    private PlayerLogo() {}

    /**
     * Checks if a player may use a text as logo.
     *
     * @param logo the text that the player entered
     *
     * @return {@code true} if it is a complete web address without characters that separate saved values or end the
     *       attribute of an HTML element
     */
    public static boolean isAllowed(String logo) {
        // a URI cannot contain spaces, line breaks, double quotes, |, < and >
        if ((logo.indexOf('~') != -1) || (logo.indexOf('\'') != -1)) {
            return false;
        }
        try {
            URI address = new URI(logo);
            boolean isWebAddress = "http".equalsIgnoreCase(address.getScheme())
                                         || "https".equalsIgnoreCase(address.getScheme());
            return isWebAddress && (address.getHost() != null);
        } catch (URISyntaxException exception) {
            return false;
        }
    }

    /**
     * Shows the logo of a player. The logo of the faction replaces one that could change the message; such logos can be
     * in old saves.
     *
     * @param player the player
     *
     * @return the HTML element with the picture
     */
    public static String toHtml(SPlayer player) {
        String logo = player.getMyLogo();
        boolean isHarmful = logo.chars().anyMatch(character -> "\"'<>".indexOf(character) != -1);
        if (isHarmful) {
            logo = player.getMyHouse().getLogo();
        }
        return "<img height=\"150\" width=\"150\" src =\"" + logo + "\">";
    }
}
