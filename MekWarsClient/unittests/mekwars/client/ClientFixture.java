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

package mekwars.client;

import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

import java.lang.reflect.Field;

import mekwars.common.campaign.CUser;
import org.mockito.Mockito;

/** Makes a client without a window or connection: its methods run for real, and tests set the fields they need. */
final class ClientFixture {
    private ClientFixture() {}

    static MWClient client() {
        return mock(MWClient.class, CALLS_REAL_METHODS);
    }

    static void set(MWClient client, String name, Object value) {
        for (Class<?> type = MWClient.class; type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(client, value);
                return;
            } catch (NoSuchFieldException ex) {
                // declared by a parent class
            } catch (IllegalAccessException ex) {
                throw new AssertionError(ex);
            }
        }
        throw new AssertionError("No field " + name);
    }

    static CUser user(String name, int level, boolean invisible) {
        CUser user = Mockito.mock(CUser.class);
        Mockito.when(user.getName()).thenReturn(name);
        Mockito.when(user.getAddon()).thenReturn("");
        Mockito.when(user.getHtmlColor()).thenReturn("black");
        Mockito.when(user.getUserLevel()).thenReturn(level);
        Mockito.when(user.isInvisible()).thenReturn(invisible);
        return user;
    }
}
