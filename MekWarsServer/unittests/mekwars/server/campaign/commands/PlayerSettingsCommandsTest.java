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

package mekwars.server.campaign.commands;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import mekwars.server.util.MWPasswdRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests that players can only change their own logo and client version, and only to values that do no harm. */
class PlayerSettingsCommandsTest extends CommandTestBase {
    private static final String FACTION_LOGO = "images/davion.jpg";

    @BeforeEach
    void registerHanse() {
        when(hanse.getPassword()).thenReturn(new MWPasswdRecord("Hanse", 5, "abcdef", 4000, ""));
        when(hanse.getMyLogo()).thenReturn("");
        when(davion.getLogo()).thenReturn(FACTION_LOGO);
    }

    @ParameterizedTest
    @ValueSource(strings = { "https://www.example.com/pictures/my-logo_2.png?size=150&type=a%20b",
                             "http://example.com:8080/logo.jpg", "HTTPS://example.com/logo.jpg" })
    void webAddressIsALogo(String address) {
        send(new SetMyLogoCommand(), address, hanse);

        verify(hanse).setMyLogo(address);
    }

    @Test
    void spacesAroundTheAddressAreRemoved() {
        send(new SetMyLogoCommand(), " https://example.com/logo.jpg ", hanse);

        verify(hanse).setMyLogo("https://example.com/logo.jpg");
    }

    @ParameterizedTest
    @ValueSource(strings = { "https://example.com/a.jpg~99~true", "https://example.com/a.jpg|PL",
                             "https://example.com/a.jpg\"><b>Hello</b>", "https://example.com/a.jpg' width='9999",
                             "https://example.com/a b.jpg", "https://example.com/a\nb.jpg", "https://example.com/<b>",
                             "javascript:alert(1)", "file:///C:/secret.jpg", "//example.com/a.jpg", "https:///a.jpg",
                             "logo.jpg" })
    void otherTextIsNoLogo(String text) {
        send(new SetMyLogoCommand(), text, hanse);

        verify(hanse, never()).setMyLogo(anyString());
        assertMessage("http://");
    }

    @Test
    void factionLogoIsAlwaysAllowed() {
        send(new SetMyLogoCommand(), FACTION_LOGO, hanse);
        verify(hanse).setMyLogo(FACTION_LOGO);
    }

    @Test
    void emptyLogoIsThatOfTheFaction() {
        send(new SetMyLogoCommand(), " ", hanse);
        verify(hanse).setMyLogo(FACTION_LOGO);
    }

    @Test
    void clientVersionIsThatOfTheSender() {
        send(new SetClientVersionCommand(), "Hanse#1.2.3.4", hanse);
        verify(hanse).setPlayerClientVersion("1.2.3.4");
    }

    @Test
    void nobodySetsTheClientVersionOfOthers() {
        send(new SetClientVersionCommand(), "Theodore#0.0.0.1", hanse);

        verify(theodore, never()).setPlayerClientVersion(anyString());
    }
}
