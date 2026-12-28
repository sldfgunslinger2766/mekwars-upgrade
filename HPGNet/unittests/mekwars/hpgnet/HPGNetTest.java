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

package mekwars.hpgnet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the list of servers of the tracker: its files and the page it writes. */
class HPGNetTest {
    /** Fixed names below the folder the tests run in. */
    private static final Path TEMPLATES = Path.of("templates");
    private static final Path PAGE = Path.of("mwtracker.html");

    @TempDir
    private Path folder;

    private void writeTemplates() throws IOException {
        Files.createDirectories(TEMPLATES);
        Files.writeString(TEMPLATES.resolve("header.txt"), "HEADER\n");
        Files.writeString(TEMPLATES.resolve("table_header.txt"), "TABLE\n");
        Files.writeString(TEMPLATES.resolve("table_footer.txt"), "END\n");
        Files.writeString(TEMPLATES.resolve("footer.txt"), "FOOTER");
    }

    @AfterEach
    void removeFiles() throws IOException {
        Files.deleteIfExists(PAGE);
        for (String name : new String[] { "header.txt", "table_header.txt", "table_footer.txt", "footer.txt" }) {
            Files.deleteIfExists(TEMPLATES.resolve(name));
        }
    }

    @Test
    void thePageListsTheServersInOrderBetweenTheTemplates() throws IOException {
        writeTemplates();
        HPGNet tracker = TestTracker.in(folder);
        tracker.addSubscriber(TestTracker.subscriber(tracker, "Zulu"));
        tracker.addSubscriber(TestTracker.subscriber(tracker, "Alpha"));

        tracker.generateHTML();

        String page = Files.readString(PAGE);
        assertTrue(page.startsWith("HEADER\nTABLE\n<tr"));
        assertTrue(page.indexOf(">Alpha</a>") < page.indexOf(">Zulu</a>"));
        assertTrue(page.indexOf(">Zulu</a>") < page.indexOf("END"));
        assertTrue(page.endsWith("FOOTER"));
        assertFalse(tracker.isGeneratingHTML());
    }

    @Test
    void serversAreFoundByNameInAnyCase() {
        HPGNet tracker = TestTracker.in(folder);
        tracker.addSubscriber(TestTracker.subscriber(tracker, "Alpha"));

        assertNotNull(tracker.getSubscriber("ALPHA"));
        assertNull(tracker.getSubscriber("Beta"));
    }

    @Test
    void newServersAreSavedAndDeletedWithTheirFile() {
        HPGNet tracker = TestTracker.in(folder);
        HPGSubscriber subscriber = TestTracker.subscriber(tracker, "Alpha");

        tracker.registerNewSubscriber(subscriber);
        assertTrue(Files.exists(folder.resolve("Alpha.dat")));

        tracker.delete(subscriber);
        assertFalse(Files.exists(folder.resolve("Alpha.dat")));
        assertNull(tracker.getSubscriber("Alpha"));
    }

    @Test
    void namesCannotLeadOutOfTheFolder() throws IOException {
        HPGNet tracker = TestTracker.in(Files.createDirectory(folder.resolve("subscribers")));

        tracker.save(TestTracker.subscriber(tracker, "../outside"));

        try (var files = Files.list(folder)) {
            assertEquals(1, files.count());
        }
        try (var files = Files.list(folder.resolve("subscribers"))) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void passwordsAndHistoryAreSavedButNotTheCurrentNumbers() throws IOException {
        HPGNet tracker = TestTracker.in(folder);
        HPGSubscriber subscriber = TestTracker.subscriber(tracker, "Alpha");
        subscriber.update(7, 1, 2);

        tracker.save(subscriber);

        String saved = Files.readString(folder.resolve("Alpha.dat"));
        assertTrue(saved.contains("\"historicalPlayers\""));
        assertFalse(saved.contains("currentPlayers"));
        assertFalse(saved.contains("trackerEntry"));
    }

    @Test
    void savedServersAreLoadedAgain() {
        HPGNet tracker = TestTracker.in(folder);
        HPGSubscriber subscriber = TestTracker.subscriber(tracker, "Alpha");
        subscriber.update(7, 1, 2);
        tracker.save(subscriber);

        HPGNet restarted = TestTracker.in(folder);
        restarted.loadAllFromDisk();

        assertEquals(7, restarted.getSubscriber("Alpha").getMaxPlayers());
    }

    @Test
    void theTotalOfFinishedGamesSurvivesARestart() throws IOException {
        // a file with a date in the format that is read
        Files.writeString(folder.resolve("Alpha.dat"), """
              {"name":"Alpha","historicalPlayers":[1],"historicalGames":[1],"historicalCompletedGames":[5],
              "totalGames":5,"isLegacy":true,"lastUpdated":"Jan 1, 2026 1:00:00 PM"}
              """);
        HPGNet tracker = TestTracker.in(folder);
        tracker.getConfig().setProperty("purgedays", "100000");
        tracker.loadAllFromDisk();
        HPGSubscriber subscriber = tracker.getSubscriber("Alpha");
        assertEquals(5, subscriber.getTotalGames());

        subscriber.update(1, 1, 2);

        assertEquals(7, subscriber.getTotalGames());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Jan 1, 2026 1:00:00 PM", "Jan 1, 2026, 1:00:00\u202fPM", "Jan 1, 2026, 1:00:00 PM"})
    void datesOfOlderFilesAreRead(String date) throws IOException {
        Files.writeString(folder.resolve("Alpha.dat"), """
              {"name":"Alpha","historicalPlayers":[1],"historicalGames":[1],"isLegacy":true,"lastUpdated":"%s"}
              """.formatted(date));
        HPGNet tracker = TestTracker.in(folder);

        tracker.loadAllFromDisk();

        assertEquals(new GregorianCalendar(2026, Calendar.JANUARY, 1, 13, 0).getTime(),
              tracker.getSubscriber("Alpha").getLastUpdated());
    }

    @Test
    void savedDateIsReadAgain() {
        HPGNet tracker = TestTracker.in(folder);
        HPGSubscriber subscriber = TestTracker.subscriber(tracker, "Alpha");
        Date date = new GregorianCalendar(2026, Calendar.MARCH, 4, 5, 6, 7).getTime();
        subscriber.setLastUpdated(date);
        tracker.save(subscriber);

        HPGNet restarted = TestTracker.in(folder);
        restarted.loadAllFromDisk();

        assertEquals(date, restarted.getSubscriber("Alpha").getLastUpdated());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{\"name\":\"Al", "{}", "[]"})
    void damagedFilesAreLeftOut(String content) throws IOException {
        Files.writeString(folder.resolve("Alpha.dat"), content);
        HPGNet tracker = TestTracker.in(folder);
        doNothing().when(tracker).addToLog(any(Exception.class));
        tracker.save(TestTracker.subscriber(tracker, "Beta"));

        tracker.loadAllFromDisk();

        assertEquals(1, tracker.getSubscribers().size());
        assertNotNull(tracker.getSubscriber("Beta"));
        assertEquals(content, Files.readString(folder.resolve("Alpha.dat")), "somebody may want to repair it");
    }
}
