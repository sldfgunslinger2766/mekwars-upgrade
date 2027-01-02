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
package mekwars.connection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javax.swing.JOptionPane;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ServerQuestionTest {
    private static final String CODE = "AB".repeat(32);

    private static UntrustedServerException createServer(boolean isChanged) {
        return new UntrustedServerException("mekwars.example.org", 2347, CODE, isChanged);
    }

    @ParameterizedTest
    @ValueSource(strings = { "localhost", "LOCALHOST", "127.0.0.1", "127.1.2.3", "::1", "[::1]", " 127.0.0.1 " })
    void thisComputerNeedsNoQuestion(String host) {
        assertTrue(ServerQuestion.isThisComputer(host));
        assertTrue(ServerQuestion.ask(new UntrustedServerException(host, 2347, CODE, true)));
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "192.168.1.5", "127.0.0.1.example.org", "localhost.example.org", "1127.0.0.1", "::2" })
    void otherAddressesNeedTheQuestion(String host) {
        assertFalse(ServerQuestion.isThisComputer(host));
    }

    @Test
    void wrongCodePreventsTheConnection() {
        ServerQuestion question = new ServerQuestion(createServer(false));
        assertTrue(question.getConnectButton().isEnabled());

        question.getCodeField().setText("CD".repeat(32));
        assertFalse(question.getConnectButton().isEnabled());
        question.getCodeField().setText("AB:AB");
        assertFalse(question.getConnectButton().isEnabled());
        question.getCodeField().setText(Fingerprint.format(CODE).toLowerCase());
        assertTrue(question.getConnectButton().isEnabled());
        question.getCodeField().setText(" ");
        assertTrue(question.getConnectButton().isEnabled());
    }

    @Test
    void codeIsCompared() {
        UntrustedServerException server = createServer(true);
        assertEquals(ServerQuestion.CodeCheck.NONE, ServerQuestion.check(server, ""));
        assertEquals(ServerQuestion.CodeCheck.INCOMPLETE, ServerQuestion.check(server, "AB"));
        assertEquals(ServerQuestion.CodeCheck.MATCH, ServerQuestion.check(server, CODE));
        assertEquals(ServerQuestion.CodeCheck.MISMATCH, ServerQuestion.check(server, "00".repeat(32)));
    }

    @Test
    void connectIsOnlyTheDefaultForNewServers() {
        ServerQuestion added = new ServerQuestion(createServer(false));
        assertSame(added.getConnectButton(), added.createPane().getInitialValue());

        ServerQuestion changed = new ServerQuestion(createServer(true));
        JOptionPane pane = changed.createPane();
        assertFalse(changed.getConnectButton() == pane.getInitialValue());
        changed.getConnectButton().doClick();
        assertSame(changed.getConnectButton(), pane.getValue());
    }
}
