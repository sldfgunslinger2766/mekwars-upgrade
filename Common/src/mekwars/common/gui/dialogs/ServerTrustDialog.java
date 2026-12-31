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
package mekwars.common.gui.dialogs;

import java.text.MessageFormat;
import java.util.HashSet;
import java.util.ResourceBundle;
import java.util.Set;
import javax.swing.JOptionPane;

import mekwars.connection.TrustQuestion;
import mekwars.connection.UntrustedServerException;

/**
 * Asks the player whether to trust a server whose certificate is new or has changed.
 */
public final class ServerTrustDialog implements TrustQuestion {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.gui.dialogs.ServerTrustDialog");

    private final Set<String> refused = new HashSet<>();

    @Override
    public synchronized boolean isTrusted(UntrustedServerException server) {
        String certificate = server.getHost() + " " + server.getFingerprint();
        // The client connects many times when it starts, but one answer is enough
        if (refused.contains(certificate)) {
            return false;
        }
        Object[] options = { MESSAGES.getString("connect"), MESSAGES.getString("doNotConnect") };
        int type = server.isChanged() ? JOptionPane.WARNING_MESSAGE : JOptionPane.QUESTION_MESSAGE;
        boolean isTrusted = JOptionPane.showOptionDialog(null, getQuestion(server), MESSAGES.getString("title"),
              JOptionPane.DEFAULT_OPTION, type, null, options, options[1]) == 0;
        if (!isTrusted) {
            refused.add(certificate);
        }
        return isTrusted;
    }

    static String getQuestion(UntrustedServerException server) {
        String question = MESSAGES.getString(server.isChanged() ? "changedServer" : "newServer");
        return MessageFormat.format(question, server.getHost(), server.getFingerprintLines());
    }
}
