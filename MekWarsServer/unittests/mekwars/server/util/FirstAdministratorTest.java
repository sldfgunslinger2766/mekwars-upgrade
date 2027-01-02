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
package mekwars.server.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the administrator who is named before the campaign has players. */
class FirstAdministratorTest {
    @TempDir
    private Path data;

    @Test
    void waitsInAFileWithoutTheReadablePassword() throws IOException {
        FirstAdministrator.create("Hanse", "secret").write(data);

        assertFalse(Files.readString(data.resolve(FirstAdministrator.FILE)).contains("secret"));
        FirstAdministrator administrator = FirstAdministrator.read(data);
        assertTrue(administrator.hasName("hanse"));
        assertFalse(administrator.hasName("Theodore"));
        assertTrue(administrator.hasPassword("secret"));
        assertFalse(administrator.hasPassword("Secret"));
        assertEquals("Hanse", administrator.toString());

        FirstAdministrator.delete(data);
        assertNull(FirstAdministrator.read(data));
    }

    @Test
    void anIncompleteFileNamesNobody() throws IOException {
        for (String text : new String[] { "", "name=Hanse", "name=Hanse\npassword=", "password=x", "name=\\u12" }) {
            Files.writeString(data.resolve(FirstAdministrator.FILE), text);
            assertNull(FirstAdministrator.read(data), text);
        }
        Files.writeString(data.resolve(FirstAdministrator.FILE), "name=Hanse\npassword=secret");
        assertFalse(FirstAdministrator.read(data).hasPassword("secret"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = { "Hanse;secret;", "Max_2-b;1234567890;", "'';secret;NAME", "Han se;secret;NAME",
                                          "Nobody1;secret;NAME", "server;secret;NAME", "Hanse#;secret;NAME",
                                          "abcdefghijklmnopqrstu;secret;NAME", "Hanse;abc;PASSWORD",
                                          "Hanse;12345678901;PASSWORD", "Hanse;a,bcd;PASSWORD",
                                          "Hanse;ab#cd;PASSWORD", "Hanse;' abcd';PASSWORD" })
    void checksTheChoiceOfTheOperator(String name, String password, FirstAdministrator.Problem problem) {
        assertEquals(problem, FirstAdministrator.findProblem(name, password));
    }
}
