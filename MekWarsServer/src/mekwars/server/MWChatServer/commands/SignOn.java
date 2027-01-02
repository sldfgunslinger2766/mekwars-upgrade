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

/*
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

/*
 * Derived from NFCChat, a GPL chat client/server.
 * Original code can be found @ http://nfcchat.sourceforge.net
 * Our thanks to the original authors.
 */
package mekwars.server.MWChatServer.commands;
import java.nio.file.Path;
import java.util.StringTokenizer;

import megamek.logging.MMLogger;
import mekwars.common.util.StringUtils;
import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.MWChatServer.auth.LockedAccountException;
import mekwars.server.MWChatServer.auth.TooManyPasswordsException;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.commands.EnrollCommand;
import mekwars.server.campaign.saves.PlayerFiles;
import mekwars.server.util.FirstAdministrator;

/**
 * @author Steve Hawkins
 */
//slightly different syntax than stock nfc chat, but still compatable
//sigon name password [protocol_version [chat_color]]

public class SignOn extends CommandBase implements ICommands {
    private static final MMLogger LOGGER = MMLogger.create(SignOn.class);

    private int nobody_id = 0;

    @Override
    public boolean process(mekwars.server.MWChatServer.MWChatClient client, String[] args) {
        // command, name, password and protocol version; the color is optional
        if (args.length < 4) {
            client.generalError("The sign-on is not complete. Please make sure your client is up to date.");
            return false;
        }

        args[1] = args[1].trim();

        if (args[1].length() < 2) { // Vertigo 20040208: single-char accounts gave problems
            client.generalError("No single-char names allowed. Go away...");
            return false;
        }

        args[2] = args[2].trim();

        if (client.getUserId() != null) {
            client.generalError(mekwars.server.MWChatServer.Translator.getMessage("already_on"));
            return false;
        }

        client.setUserId(args[1]);
        String username = client.getUserId();
        String UserColor = "black";

        //look for completely forbidden names.
        String lowername = username.trim().toLowerCase();

        if (lowername.equals("nobody")
                  || lowername.equals("admin")
                  || lowername.equals("[dedicated]")
                  || lowername.equals("dedicated")
                  || lowername.equals("server")
                  || lowername.equals("mod")
                  || lowername.equals("moderator")) {
            client.generalError(
                  "nobody, admin, administrator, dedicated, [dedicated], mod, moderator, and server are reserved names.");
            return false;
        }

        if (StringUtils.hasBadChars(lowername).trim().length() > 0) {
            client.generalError(StringUtils.hasBadChars(lowername));
            return false;
        }

        try {

            client.setClientVersion(args[3]);
            if (args.length > 4) {
                UserColor = args[4];
            }

            if (!client.getServer().signOn(client, args[2])) {
                client.getServer().kill(client.getUserId(), "Bye Bye");
                return false;
            }
            mekwars.server.MWServ server = ((mekwars.server.ServerWrapper) client.getServer()).getMWServ();
            server.getUser(username).setColor(UserColor);
            server.sendNewUserToAll(username, true);

            //hacky and evil! @urgru 2.27.05
            if (username.startsWith("Nobody")) {
                CampaignMain.campaignMain.toUser(
                      "<font color=\"navy\"><br>---<br>It appears that you've misentered your password or tried to sign on using a name that is already taken.<br>---<br></font>",
                      username,
                      true);
            } else if (username.startsWith("[Dedicated]")) {
                CampaignMain.campaignMain.toUser("SSC|UseAdvanceRepair|" +
                                             CampaignMain.campaignMain.getConfig("UseAdvanceRepair") +
                                             "|UseSimpleRepair|" +
                                             CampaignMain.campaignMain.getConfig("UseSimpleRepair") +
                                             "|CampaignSystem|" +
                                             CampaignMain.campaignMain.getConfig("CampaignSystem") +
                                             "|CustomRepairs|" +
                                             CampaignMain.campaignMain.getConfig("CustomRepairs") +
                                             "|AllowedMegaMekVersion|" +
                                             CampaignMain.campaignMain.getConfig("AllowedMegaMekVersion") +
                                             "|MMTimeStampLogFile|" +
                                             CampaignMain.campaignMain.getConfig("MMTimeStampLogFile"),
                      client.getUserId(),
                      false);
            } else {
                if (!enrollAdministrator(client)) {
                    CampaignMain.campaignMain.doLoginPlayer(username);
                }
                CampaignMain.campaignMain.getOpsManager().doReconnectCheckOnPlayer(username);
                if (client.getAccessLevel() < IAuthenticator.REGISTERED) {
                    CampaignMain.campaignMain.toUser(
                          "<font color=\"navy\"><br>---<br>Warning: Your account is not password protected. [<a href=\"MWREG\">Click to register</a>]<br>---<br></font>",
                          username,
                          true);
                }
            }// else {
            //CampaignMain.campaignMain.toUser("<font color=\"navy\"><br>---<br>It appears that you have not signed up for this server's campaign. [<a href=\"MEKWARS/c enroll\">Click to get started</a>]<br>---<br></font>", username, true);
            //	}

            return true;

        } catch (TooManyPasswordsException ex) {
            boolean isSignedOn = signOnAsNobody(client, args, ex.getMessage());
            CampaignMain.campaignMain.toUser("AM:<b>Too many wrong passwords. The server checks the next one in "
                                                   + ex.getSeconds() + " seconds.</b>", client.getUserId());
            return isSignedOn;
        } catch (LockedAccountException ex) {
            boolean isSignedOn = signOnAsNobody(client, args, ex.getMessage());
            CampaignMain.campaignMain.toUser(PlayerFiles.getText("locked"), client.getUserId(), true);
            return isSignedOn;
        } catch (NullPointerException NPE) {
            LOGGER.error("Sign On Error");
            LOGGER.error(NPE, "");
        } catch (Exception e) {//even though access is denied, find an acceptable nobody

            if (e.getMessage() == null) {
                LOGGER.error("Sign On Error: Null exception message");
                LOGGER.error(e, "");
            } else if (e.getMessage().equals(ACCESS_DENIED)) {
                return signOnAsNobody(client, args, e.getMessage());
            } else {
                LOGGER.error(e, "");
            }
            String userId = client.getUserId();
            //client.setUserId(null);
            client.signOnError(e.getMessage(), userId);
        }

        return false;
    }

    /**
     * Gives the administrator of the server creation wizard an account at the first sign-on, and logs them in.
     *
     * @return {@code false} if this is another player, or somebody who has an account already
     */
    private static boolean enrollAdministrator(mekwars.server.MWChatServer.MWChatClient client) {
        String name = client.getUserId();
        boolean isNew = (client.getAccessLevel() >= IAuthenticator.ADMIN)
                              && (CampaignMain.campaignMain.getPlayer(name) == null);
        FirstAdministrator administrator = isNew ? FirstAdministrator.read(Path.of("data")) : null;
        if ((administrator == null) || !administrator.hasName(name)) {
            return false;
        }
        new EnrollCommand().process(new StringTokenizer(""), name);
        // without an account, for example because there is no training faction, the player sees what to do
        return CampaignMain.campaignMain.getPlayer(name) != null;
    }

    /** Lets somebody in as a guest whose password was not accepted. */
    private boolean signOnAsNobody(mekwars.server.MWChatServer.MWChatClient client, String[] args, String reason) {
        client.setAccessLevel(IAuthenticator.NONE);
        client.setUserId(null);
        client.error(ACCESS_DENIED, reason);
        String key;
        do {
            nobody_id++;
            key = "Nobody (" + nobody_id + ")";
        } while (client.getServer().userExists(key));
        args[1] = key;
        return this.process(client, args);
    }

}
