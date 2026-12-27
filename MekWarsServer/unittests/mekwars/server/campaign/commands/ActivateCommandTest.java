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
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.TreeMap;
import java.util.Vector;

import mekwars.common.Unit;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.MWServ;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.operations.OperationManager;
import mekwars.server.campaign.util.scheduler.MWScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Tests when a player may go to the front. Hanse has one army with one unit, which can defend but not attack. */
class ActivateCommandTest extends CommandTestBase {
    private SArmy army;
    private SUnit unit;

    @BeforeEach
    void createArmy() {
        campaign.set("CampaignLock", false).set("allowGoingActiveWithoutUnitCommanders", true)
              .set("MaxNegativeBaysForActivation", 0).set("RequireAttackCapableArmiesForActivation", false)
              .set("DisableActivationIfOverHangarLimits", false).set("FreeBuild_LimitGoActive", false)
              .set("LockUnits", false).set("Enable_MiniCampaign", false).set("Enable_BotPlayerInfo", false)
              .set("Activate_Subfaction_Only", false).set("MinActiveTime", 0);
        unit = giveUnit(hanse);
        army = mock(SArmy.class);
        when(army.getID()).thenReturn(1);
        when(army.getAmountOfUnits()).thenReturn(1);
        when(army.getUnits()).thenReturn(new Vector<>(List.of(unit)));
        when(army.getCommanders()).thenReturn(new Vector<>());
        when(army.getLegalOperations()).thenReturn(new TreeMap<>());
        when(hanse.getArmies()).thenReturn(new Vector<>(List.of(army)));
        when(hanse.getPlayerClientVersion()).thenReturn(MWServ.SERVER_VERSION);
        OperationManager operations = campaign.operations();
        TreeMap<String, Operation> raid = new TreeMap<>();
        raid.put("Raid", mock(Operation.class));
        when(operations.getOperations()).thenReturn(raid);
        doNothing().when(campaign.main()).sendPlayerStatusUpdate(any(), anyBoolean());
    }

    private void activate() {
        MWScheduler scheduler = mock(MWScheduler.class);
        try (MockedStatic<MWScheduler> schedulers = mockStatic(MWScheduler.class)) {
            schedulers.when(MWScheduler::getInstance).thenReturn(scheduler);
            send(new ActivateCommand(), "", hanse);
        }
    }

    private void assertRefused(String message) {
        activate();
        assertMessage(message);
        verify(hanse, never()).setActive(true);
        campaign.messages().clear();
    }

    @Test
    void playerGoesToTheFront() {
        activate();

        verify(hanse).setActive(true);
        verify(campaign.operations()).checkOperations(army, false);
        assertMessage("You're on your way to the front lines");
    }

    @Test
    void playerStaysInReserve() {
        when(hanse.isInvisible()).thenReturn(true);
        assertRefused("You are invisible");
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        assertRefused("already on active duty");
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_FIGHTING);
        assertRefused("already fighting");
        when(hanse.getPlayerClientVersion()).thenReturn("0.1.0");
        assertRefused("incompatible client version");
        campaign.set("CampaignLock", true);
        assertRefused("campaign is currently locked");
    }

    @Test
    void armiesMustBeReady() {
        campaign.set("RequireAttackCapableArmiesForActivation", true);
        assertRefused("unable to launch any attacks");
        when(campaign.operations().validateShortDefense(any(), any(), any(), any())).thenReturn("too weak");
        assertRefused("unable to launch or defend any ops");
        when(hanse.getFreeBays()).thenReturn(-1);
        assertRefused("negative techs");
        when(unit.getStatus()).thenReturn(Unit.STATUS_UNMAINTAINED);
        assertRefused("unmaintained units");
        campaign.set("allowGoingActiveWithoutUnitCommanders", false);
        assertRefused("lacking unit commanders");
        when(unit.hasVacantPilot()).thenReturn(true);
        assertRefused("pilotless units");
        when(army.getAmountOfUnits()).thenReturn(0);
        assertRefused("empty armies");
        when(army.isDisabled()).thenReturn(true);
        assertRefused("at least 1 enabled army");
        when(hanse.getArmies()).thenReturn(new Vector<>());
        assertRefused("must have armies constructed");
    }

    @Test
    void settingsLimitWhoGoes() {
        campaign.set("LockUnits", true);
        when(unit.isLocked()).thenReturn(true);
        assertRefused("remove locked units");
        campaign.set("LockUnits", false).set("Activate_Subfaction_Only", true);
        assertRefused("must first join a subfaction");
        campaign.set("FreeBuild_LimitGoActive", true);
        when(hanse.hasUnusedMekTokens()).thenReturn(true);
        assertRefused("finish creating your free meks");
        campaign.set("DisableActivationIfOverHangarLimits", true);
        when(hanse.isOverAnyUnitLimits()).thenReturn(true);
        assertRefused("exceeded one or more hangar limits");
    }
}
