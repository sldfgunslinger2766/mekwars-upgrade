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

package mekwars.common.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import mekwars.common.Army;
import mekwars.common.Unit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests how the client keeps the armies of the player up to date from the messages of the server. */
class CPlayerArmiesTest {
    private static final int ARRIVING_ARMIES = 500;

    private final IClient client = mock(IClient.class, RETURNS_DEEP_STUBS);
    private CPlayer player;
    private CUnit first;
    private CUnit second;

    @BeforeEach
    void createPlayer() {
        when(client.getConfigParam(anyString())).thenReturn("");
        player = new CPlayer(client);
        first = unit(11);
        second = unit(12);
    }

    @Test
    void anArmyIsReadAsTheServerWritesIt() {
        Army sent = new Army();
        sent.setID(2);
        sent.setBV(2400);
        sent.setName("Guards");
        sent.setLowerLimiter(5);
        sent.setUpperLimiter(6);
        sent.addUnit(first);
        sent.addUnit(second);
        sent.getC3Network().put(12, 11);
        sent.addCommander(12);
        sent.setOpForceSize(2.5f);
        sent.playerLockArmy();
        sent.disableArmy();

        player.setArmyData(sent.toClientText("%"));
        CArmy army = player.getArmy(2);

        assertEquals("Guards", army.getName());
        assertEquals(2400, army.getBV());
        assertEquals(5, army.getLowerLimiter());
        assertEquals(6, army.getUpperLimiter());
        assertEquals(List.of(first, second), army.getUnits());
        assertEquals(Map.of(12, 11), army.getC3Network());
        assertTrue(army.isCommander(12));
        assertEquals(2.5f, army.getOpForceSize());
        assertTrue(army.isPlayerLocked());
        assertTrue(army.isDisabled());
    }

    @Test
    void unitsAreAddedMovedAndRemoved() {
        addArmy(0);

        player.addArmyUnit("0#11#1000#-1");
        player.addArmyUnit("0#12#1800#0");
        assertEquals(List.of(second, first), player.getArmy(0).getUnits());

        player.repositionArmyUnit("0#12#1");
        assertEquals(List.of(first, second), player.getArmy(0).getUnits());
        assertEquals("0 ", player.getArmiesUnitIsIn(12));

        player.removeArmyUnit("0#12#1000");
        assertEquals(List.of(first), player.getArmy(0).getUnits());
        assertEquals(1000, player.getArmy(0).getBV());
        assertEquals(0, player.getAmountOfTimesUnitExistsInArmies(12));
    }

    /** The window sorts the armies in its own thread, at any time. */
    @Test
    void anArmyThatArrivesWhileTheWindowSortsIsNotLost() throws InterruptedException {
        IClient window = mock(IClient.class, withSettings().stubOnly().defaultAnswer(RETURNS_DEEP_STUBS));
        when(window.getConfigParam(anyString())).thenReturn("");
        player = new CPlayer(window);
        AtomicBoolean isOpen = new AtomicBoolean(true);
        Thread sorting = new Thread(() -> {
            while (isOpen.get()) {
                player.sortArmies();
            }
        });
        sorting.start();
        try {
            for (int i = 0; i < ARRIVING_ARMIES; i++) {
                addArmy(i);
                assertNotNull(player.getArmy(i), "Army " + i);
            }
        } finally {
            isOpen.set(false);
            sorting.join();
        }

        assertEquals(ARRIVING_ARMIES, player.getArmies().size());
    }

    @Test
    void theFirstFreeNumberIsUsedForANewArmy() {
        assertEquals(0, player.getNextNewArmyID());
        addArmy(0);
        addArmy(1);
        addArmy(3);

        assertEquals(2, player.getNextNewArmyID());
        player.removeArmy(0);
        assertNull(player.getArmy(0));
        assertEquals(0, player.getNextNewArmyID());
    }

    @Test
    void nameLimitsAndValueOfAnArmyChange() {
        addArmy(1);

        player.setArmyName("1#Lance");
        player.setArmyLimit("1#3#4");
        player.setArmyBV("1#999");
        player.setArmyBV("7#1");
        player.setArmyName("7#Other");

        assertEquals("Lance", player.getArmy(1).getName());
        assertEquals(3, player.getArmy(1).getLowerLimiter());
        assertEquals(4, player.getArmy(1).getUpperLimiter());
        assertEquals(999, player.getArmy(1).getBV());
        player.setArmyName("1#-1");
        assertEquals("", player.getArmy(1).getName());
    }

    private void addArmy(int id) {
        Army army = new Army();
        army.setID(id);
        army.setName(" ");
        player.setArmyData(army.toClientText("%"));
    }

    private CUnit unit(int id) {
        CUnit unit = mock(CUnit.class);
        doReturn(id).when(unit).getId();
        doReturn(Unit.MEK).when(unit).getType();
        player.getHangar().add(unit);
        return unit;
    }
}
