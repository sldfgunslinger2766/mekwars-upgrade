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

import static org.junit.jupiter.api.Assertions.assertEquals;

import mekwars.common.campaign.WarchestInfo;
import org.junit.jupiter.api.Test;

/** Tests what the form for the exchange of points offers and sends. */
class WarchestExchangeDialogTest {
    @Test
    void formOffersWhatIsLeftInTheMonth() {
        WarchestInfo warchest = WarchestInfo.parse("940#375#400#40");

        assertEquals("exchangepoints#support#40#150", new WarchestExchangeDialog(warchest, 0).getCommand());
        assertEquals(0, warchest.getMostToWarchest(3));
        assertEquals(25, warchest.getMostToWarchest(100));
        assertEquals(4, warchest.getReturnPrice(1));
    }

    @Test
    void formSendsNothingIfNothingIsPossible() {
        assertEquals("", new WarchestExchangeDialog(WarchestInfo.NONE, 500).getCommand());
        assertEquals(WarchestInfo.NONE, WarchestInfo.parse("1#2"));
        assertEquals(WarchestInfo.NONE, WarchestInfo.parse("1#2#x#4"));
    }
}
