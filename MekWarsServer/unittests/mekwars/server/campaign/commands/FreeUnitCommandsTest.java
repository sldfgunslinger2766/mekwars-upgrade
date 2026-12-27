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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Vector;

import mekwars.common.CampaignData;
import mekwars.common.Unit;
import mekwars.common.util.UnitFileNames;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.market.Market;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Tests the free units of new players and of those who changed the faction, and leaving the campaign. */
class FreeUnitCommandsTest extends CommandTestBase {
    /** The build table of a faction that only this test uses. */
    private static final Path TABLE = Path.of("data", "buildtables", "standard", "FreeUnitTest_Heavy.txt");

    private final SUnit orion = mock(SUnit.class);

    @BeforeEach
    void allowFreeUnits() throws IOException {
        campaign.set("Sol_FreeBuild", true).set("FreeBuild_PostDefection", false).set("Sol_FreeBuild_UseAll", false)
              .set("Sol_FreeBuild_BuildTable", "FreeUnitTest").set("NewbieHouseName", "Davion")
              .set("FreeBuild_LimitPostDefOnly", false).set("FreeBuild_Limit", 3)
              .set("FreeBuild_AllowDuplicates", true).set("FreeBuild_DupeLimits", false);
        when(orion.getUnitFilename()).thenReturn("Orion.mtf");
        when(orion.getVerboseModelName()).thenReturn("Orion");
        when(orion.getWeightClass()).thenReturn(Unit.HEAVY);
        CampaignData data = mock(CampaignData.class);
        when(data.getAllHouses()).thenReturn(List.of());
        doReturn(data).when(campaign.main()).getData();
        Files.createDirectories(TABLE.getParent());
        Files.writeString(TABLE, "1 Orion.mtf\n");
    }

    @AfterEach
    void deleteTable() throws IOException {
        Files.deleteIfExists(TABLE);
    }

    private void build(String arguments) {
        try (MockedStatic<SUnit> units = mockStatic(SUnit.class, CALLS_REAL_METHODS);
              MockedStatic<UnitFileNames> names = mockStatic(UnitFileNames.class)) {
            units.when(() -> SUnit.create(anyString(), anyString(), anyInt(), anyInt(), anyInt(),
                  nullable(String.class))).thenReturn(orion);
            units.when(() -> SUnit.getHangarSpaceRequired(any(SUnit.class), any())).thenReturn(1);
            names.when(() -> UnitFileNames.toFileName(anyString())).thenAnswer(call -> call.getArgument(0));
            send(new FreeBuildCreateUnitCommand(), arguments, hanse);
        }
    }

    @Test
    void newPlayerGetsAUnitOfTheTable() {
        build("Orion.mtf#2");

        verify(hanse).addUnit(orion, true);
        verify(hanse).addMekToken(1);
        assertMessage("free units remain");
    }

    @Test
    void freeUnitIsRefused() throws IOException {
        campaign.set("FreeBuild_AllowDuplicates", false);
        when(hanse.getUnits()).thenReturn(new Vector<>(List.of(orion)));
        build("Orion.mtf#2");
        assertMessage("duplicates are not allowed");

        when(hanse.getFreeBays()).thenReturn(0);
        build("Orion.mtf#2");
        assertMessage("enough free bays");

        when(hanse.getFreeBays()).thenReturn(100);
        when(hanse.getUnits()).thenReturn(new Vector<>());
        Files.writeString(TABLE, "1 Atlas.mtf\n");
        build("Orion.mtf#2");
        assertMessage("This is not a legal unit");

        when(hanse.getMekToken()).thenReturn(3);
        build("Orion.mtf#2");
        assertMessage("reached the server limit of free units");

        campaign.set("NewbieHouseName", "Solaris");
        build("Orion.mtf#2");
        assertMessage("Only players in Solaris");

        campaign.set("Sol_FreeBuild", false);
        build("Orion.mtf#2");
        assertMessage("disabled on this server");

        verify(hanse, never()).addUnit(any(), anyBoolean());
    }

    @Test
    void playerLeavesTheCampaign() {
        // the command deletes the file of the player, so the name must not be used in other tests
        SPlayer leaver = player("LeavingPlayer", davion);
        campaign.set("DonateUnitsUponUnenrollment", true).set("AllowSinglePlayerFactions", false);
        Market market = replaceMarket(Market.class);

        send(new UnenrollCommand(), "", leaver);
        send(new UnenrollCommand(), "yes", leaver);
        send(new UnenrollCommand(), "confirm", leaver);
        assertMessage("cannot unenroll with 0 XP");
        when(leaver.getExperience()).thenReturn(10);
        when(market.hasActiveListings(leaver)).thenReturn(true);
        send(new UnenrollCommand(), "confirm", leaver);
        assertMessage("while you have units on the Market");
        verify(davion, never()).removePlayer(any(), anyBoolean());

        when(market.hasActiveListings(leaver)).thenReturn(false);
        send(new UnenrollCommand(), "confirm", leaver);
        verify(davion).removePlayer(leaver, true);
        assertMessage("You've been unenrolled");
    }

    // The next test shows an error in the program. It expects the right behavior and is to be enabled with the fix.

    @Test
    @Disabled("Bug: with a limit for all, players outside of the training faction get as many units as they want")
    void unitsAfterADefectionAreCounted() throws IOException {
        campaign.set("FreeBuild_PostDefection", true).set("NewbieHouseName", "Solaris");
        when(davion.getName()).thenReturn("FreeUnitTest");

        build("Orion.mtf#2");

        verify(hanse).addUnit(orion, true);
        verify(hanse).addMekToken(1);
    }
}
