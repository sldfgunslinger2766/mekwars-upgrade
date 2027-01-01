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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.awt.EventQueue;
import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import mekwars.common.gui.AttackMenu;
import mekwars.common.gui.CMainFrame;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** The thread that reads the messages of the server and the window must never wait for each other. */
@Timeout(60)
class MWClientWindowLockTest {
    /**
     * Stands for the lock of all windows, which Java holds while a question is open that was hidden and shown again. The
     * real one would stay locked for all other tests if this one fails.
     */
    private final Object windowLock = new Object();
    private final MWClient client = ClientFixture.client();
    private final CMainFrame mainFrame = mock(CMainFrame.class, CALLS_REAL_METHODS);
    private final AttackMenu attackMenu = mock(AttackMenu.class);

    @BeforeEach
    void setUp() throws Exception {
        ClientFixture.set(client, "Users", new CopyOnWriteArrayList<>(List.of(ClientFixture.user("Ann", 7, false))));
        Field field = CMainFrame.class.getDeclaredField("jMenuAttackMenu");
        field.setAccessible(true);
        field.set(mainFrame, attackMenu);
        doAnswer(invocation -> {
            synchronized (windowLock) {
                return null;
            }
        }).when(attackMenu).updateMenuItems(anyBoolean());
    }

    @Test
    void aMessageAndAnOpenQuestionDoNotBlockEachOther() throws Exception {
        CountDownLatch questionIsOpen = new CountDownLatch(1);
        CountDownLatch messageIsRead = new CountDownLatch(1);
        CountDownLatch windowIsDone = new CountDownLatch(1);
        int[] level = new int[1];

        Thread window = new Thread(() -> {
            synchronized (windowLock) {
                questionIsOpen.countDown();
                await(messageIsRead);
                level[0] = client.getUser("ann").getUserLevel();
                assertEquals(1, client.getUsers().size());
                windowIsDone.countDown();
            }
        });
        Thread reader = new Thread(() -> {
            await(questionIsOpen);
            synchronized (client) {
                messageIsRead.countDown();
                mainFrame.updateAttackMenu();
            }
        });
        // a failed test must not keep the tests from ending
        window.setDaemon(true);
        reader.setDaemon(true);
        window.start();
        reader.start();

        assertTrue(windowIsDone.await(15, TimeUnit.SECONDS), "The window waits for the message");
        reader.join(15_000);
        assertEquals(Thread.State.TERMINATED, reader.getState(), "The message waits for the window");
        assertEquals(7, level[0]);
        EventQueue.invokeAndWait(() -> {});
        verify(attackMenu).updateMenuItems(true);
    }

    @Test
    void severalMessagesUpdateTheAttackMenuOnceAndLaterOnesAgain() throws Exception {
        CountDownLatch windowIsFree = new CountDownLatch(1);
        EventQueue.invokeLater(() -> await(windowIsFree));
        mainFrame.updateAttackMenu();
        mainFrame.updateAttackMenu();
        windowIsFree.countDown();
        EventQueue.invokeAndWait(() -> {});
        verify(attackMenu, times(1)).updateMenuItems(true);

        mainFrame.updateAttackMenu();
        EventQueue.invokeAndWait(() -> {});
        verify(attackMenu, times(2)).updateMenuItems(true);
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(20, TimeUnit.SECONDS));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
