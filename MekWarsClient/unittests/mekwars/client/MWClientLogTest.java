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
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests how a host sends its logs to the owner Alice. */
class MWClientLogTest {
    private final MWClient client = ClientFixture.client();
    private final List<String> messages = new CopyOnWriteArrayList<>();
    private final ExecutorService sender = Executors.newSingleThreadExecutor();

    @TempDir
    private Path folder;

    @BeforeEach
    void createHost() {
        ClientFixture.set(client, "logSender", sender);
        ClientFixture.set(client, "myDedOwners", "Alice");
        ClientFixture.set(client, "myUsername", "Host");
        ClientFixture.set(client, "Users", new CopyOnWriteArrayList<>(List.of(ClientFixture.user("Alice", 2, false))));
        doAnswer(call -> messages.add(call.getArgument(0))).when(client).sendChat(anyString());
    }

    @AfterEach
    void stopSender() {
        sender.shutdownNow();
    }

    private void sendLog(String line, int count) throws IOException, ReflectiveOperationException {
        Path file = Files.write(folder.resolve(line + ".txt"), Collections.nCopies(count, line));
        Method method = MWClient.class.getDeclaredMethod("sendLogInBackground", String.class, String.class, String.class,
              String.class);
        method.setAccessible(true);
        method.invoke(client, "Alice", "Log", file.toString(), "log");
    }

    private void finish() throws ReflectiveOperationException {
        Method method = MWClient.class.getDeclaredMethod("finishSendingLogs");
        method.setAccessible(true);
        method.invoke(client);
    }

    private List<String> getLines() {
        return messages.stream().map(message -> message.substring(message.lastIndexOf('#') + 1))
                     .filter(line -> line.equals("first") || line.equals("second")).toList();
    }

    @Test
    void restartWaitsForLogsWhoseLinesDoNotMix() throws IOException, ReflectiveOperationException {
        sendLog("first", 150);
        sendLog("second", 150);
        finish();

        List<String> lines = getLines();
        assertEquals(300, lines.size());
        assertEquals(150, lines.indexOf("second"));
        assertEquals(149, lines.lastIndexOf("first"));
    }

    @Test
    void restartAfterManyGamesIsPlannedOnceAndDoesNotBlock() {
        ClientFixture.set(client, "gameCount", 10);
        ClientFixture.set(client, "dedRestartAt", 5);
        doNothing().when(client).planRestart(any());

        assertTimeoutPreemptively(Duration.ofSeconds(3), client::checkForRestart);
        client.checkForRestart();

        verify(client, times(1)).planRestart(any());
        verify(client, never()).stopHost();
    }

    @Test
    void sendingEndsWithTheRightToReadLogs() throws IOException, ReflectiveOperationException {
        doAnswer(call -> {
            messages.add(call.getArgument(0));
            if (getLines().size() == 50) {
                ClientFixture.set(client, "myDedOwners", "");
            }
            return null;
        }).when(client).sendChat(anyString());
        sendLog("first", 500);
        finish();

        assertEquals(100, getLines().size());
        assertTrue(messages.getLast().contains("used the log command"));
    }
}
