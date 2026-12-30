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

package mekwars.server.campaign.operations;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;
import java.util.ResourceBundle;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import mekwars.common.campaign.operations.BattleRole;
import mekwars.common.campaign.operations.BattleRole.Role;
import mekwars.server.campaign.CampaignMain;

/** Decides who may join the battle on a host: the players of operations, and observers if the operator allows them. */
public final class BattleAccess {
    /** The setting that allows observers */
    public static final String ALLOW_OBSERVERS_KEY = "AllowObservers";

    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.operations.messages");

    private static final String TICKET_ALGORITHM = "HmacSHA256";
    /** New for every start of the server, so old tickets are worthless then */
    private static final byte[] TICKET_KEY = new byte[32];

    static {
        new SecureRandom().nextBytes(TICKET_KEY);
    }

    private BattleAccess() {}

    /**
     * Makes the secret with which a player joins a host. It is always the same for both, so that a disconnected player
     * can come back, and different on every host, so that a host cannot use it elsewhere.
     */
    private static String createTicket(String playerName, String hostName) {
        try {
            Mac mac = Mac.getInstance(TICKET_ALGORITHM);
            mac.init(new SecretKeySpec(TICKET_KEY, TICKET_ALGORITHM));
            // names cannot have the separator of the protocol
            String text = (playerName + "|" + hostName).toLowerCase(Locale.ROOT);
            return HexFormat.of().formatHex(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Every Java has " + TICKET_ALGORITHM, exception);
        }
    }

    /**
     * Even if observers are not allowed, players can join their own host, and game masters can join every host.
     *
     * @param playerName the name of the player
     * @param hostName   the name of the host
     *
     * @return what the player may do in the battle on the host
     */
    public static BattleRole getRole(String playerName, String hostName) {
        if (GameMasterTools.isFighting(playerName)) {
            return new BattleRole(playerName, Role.FIGHTER, createTicket(playerName, hostName));
        }
        boolean mayObserve = CampaignMain.campaignMain.getBooleanConfig(ALLOW_OBSERVERS_KEY)
              || playerName.equalsIgnoreCase(hostName) || GameMasterTools.getPermission(playerName).isPermitted();
        return mayObserve ? new BattleRole(playerName, Role.OBSERVER, createTicket(playerName, hostName))
                     : new BattleRole(playerName, Role.NONE, "");
    }

    /**
     * @return the message for a player who may not join
     */
    public static String getRefusal() {
        return MESSAGES.getString("battle.noObservers");
    }
}
