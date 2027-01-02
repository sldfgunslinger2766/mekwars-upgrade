/*
 * Copyright (c) 2000 Lyrisoft Solutions, Inc. - Used by permission
 * Copyright (C) 2005 Torren (torren@users.sourceforge.net)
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

/*
 * Derived from NFCChat, a GPL chat client/server.
 * Original code can be found @ http://nfcchat.sourceforge.net
 * Our thanks to the original authors.
 */

package mekwars.server.MWChatServer.auth;

import java.nio.file.Path;

import megamek.logging.MMLogger;
import mekwars.server.MWChatServer.MWChatClient;
import mekwars.server.MWChatServer.MWChatServer;
import mekwars.server.MWChatServer.commands.ICommands;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.saves.PlayerFiles;
import mekwars.server.util.FirstAdministrator;
import mekwars.server.util.MWPasswd;
import mekwars.server.util.MWPasswdRecord;

/**
 * Authenitcator that reads from a password file.<p>
 * <p>
 * The file is made up of colon-delimited fields:
 * {@code <userId>:<access_level>:<password>}
 * <p>
 * If a user if found in the password file, his password is checked. If a user is not found in the password file, the
 * access level IAuthenticator.USER is returned.
 */
public class PasswdAuthenticator extends NullAuthenticator {
    private final static MMLogger LOGGER = MMLogger.create(PasswdAuthenticator.class);

    private static final Path DATA = Path.of("data");

    private final SignOnThrottle throttle;

    /**
     * @param server      the server
     * @param allowGuests {@code true} to let users without an account in
     * @param storeGuests {@code true} to make accounts for them
     * @param throttle    slows down those who try passwords
     */
    public PasswdAuthenticator(MWChatServer server, boolean allowGuests, boolean storeGuests,
          SignOnThrottle throttle) {
        super(server, allowGuests, storeGuests);
        this.throttle = throttle;
    }

    @Override
    public Auth authenticate(MWChatClient client, String password) throws Exception {
        String userId = client.getUserId();

        try {
            MWPasswdRecord record = getRecord(client.getHost(), userId, password);

            if (record == null) {
                LOGGER.debug("record is null for: {}", userId);
                FirstAdministrator administrator = FirstAdministrator.read(DATA);
                if ((administrator != null) && administrator.hasName(userId)) {
                    return authenticate(administrator, client.getHost(), userId, password);
                }
                if (_allowGuests) {
                    Auth auth = super.authenticate(client, password);

                    if (_storeGuests) {
                        MWPasswd.writeRecord(auth.getUserId(), IAuthenticator.GUEST, password);
                    }

                    return auth;
                }
                //else
                throw new Exception(userId);
            }

            //else
            return new Auth(userId, record.access);

        } catch (java.io.IOException e) {
            LOGGER.error(e, "");
            throw new Exception(userId);
        }
    }

    /**
     * Signs on the administrator whom the operator has named in the server creation wizard. Nobody else gets in with this
     * name. Without a campaign account, the player is registered when they enroll.
     */
    private Auth authenticate(FirstAdministrator administrator, String host, String userId, String password)
          throws Exception {
        checkThrottle(host, userId);
        if ((password == null) || !administrator.hasPassword(password)) {
            throttle.addFailure(host, userId);
            LOGGER.info("Wrong password for the name of the first administrator: {}", userId);
            throw new Exception(ICommands.ACCESS_DENIED);
        }
        throttle.addSuccess(host, userId);
        SPlayer player = CampaignMain.campaignMain.getPlayer(userId);
        if (player != null) {
            administrator.register(player, DATA);
        }
        return new Auth(userId, IAuthenticator.ADMIN);
    }

    private void checkThrottle(String host, String userId) throws TooManyPasswordsException {
        long seconds = throttle.getSecondsToWait(host, userId);
        if (seconds > 0) {
            LOGGER.info("Did not check the password of {} from {}: {} more seconds after too many wrong ones", userId,
                  host, seconds);
            throw new TooManyPasswordsException(seconds);
        }
    }

    /**
     * Checks a password, unless there were too many wrong ones.
     *
     * @return the account, or {@code null} if there is none with this name
     *
     * @throws TooManyPasswordsException if the password was not checked
     * @throws LockedAccountException    if the account exists but cannot be read
     * @throws Exception                 if it is wrong
     */
    private MWPasswdRecord getRecord(String host, String userId, String password) throws Exception {
        if (MWPasswd.getRecord(userId) == null) {
            // the password is in the file that cannot be read, so nobody can prove to be this player
            if (PlayerFiles.isLocked(userId)) {
                throw new LockedAccountException();
            }
            return null;
        }
        checkThrottle(host, userId);
        try {
            MWPasswdRecord record = MWPasswd.getRecord(userId, password);
            throttle.addSuccess(host, userId);
            return record;
        } catch (Exception ex) {
            throttle.addFailure(host, userId);
            throw ex;
        }
    }

    /** checks all stored users besides just those currently logged on */
    @Override
    public String getUserId(String target) {
        return MWPasswd.getUserId(target);
    }

}
