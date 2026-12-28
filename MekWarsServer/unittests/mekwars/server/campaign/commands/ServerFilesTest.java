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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Hashtable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringTokenizer;

import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.commands.admin.AdminRequestBuildTableCommand;
import mekwars.server.campaign.commands.admin.AdminSaveCommandLevelsCommand;
import mekwars.server.campaign.commands.admin.AdminUploadBuildTableCommand;
import mekwars.server.campaign.commands.admin.AdminViewLogCommand;
import mekwars.server.campaign.commands.admin.RetrieveAllOperationsCommand;
import mekwars.server.campaign.commands.admin.RetrieveMulCommand;
import mekwars.server.campaign.commands.admin.RetrieveOperationCommand;
import mekwars.server.campaign.commands.admin.SetOperationCommand;
import mekwars.server.campaign.commands.admin.SingASongCommand;
import mekwars.server.campaign.commands.admin.UploadMulCommand;
import mekwars.server.campaign.commands.mod.BuildTableValidatorCommand;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Checks that commands with the name of a file or folder only reach the folder that they are for. Even administrators of
 * the campaign need not have access to the computer of the server.
 */
class ServerFilesTest extends CommandTestBase {
    private static final String NAME = "serverfilestest";
    private static final String SECRET = "private text";

    private final Path tables = Path.of("data", "buildtables", NAME);
    private final Path operations = Path.of("data", "operations", NAME);
    private final Path armies = Path.of("data", "armies", NAME);
    private final Path outside = Path.of("campaign", NAME);
    private final Path secret = outside.resolve("private.txt");

    @BeforeEach
    void createFiles() throws IOException {
        for (Path folder : List.of(tables, operations, armies, outside)) {
            Files.createDirectories(folder);
        }
        Files.writeString(secret, SECRET);
        Files.writeString(tables.resolve("Davion_Light.txt"), "3 Common\n");
        Files.writeString(tables.resolve("Common_Light.txt"), "1 Liao\n");
        when(campaign.server().getUserLevel(anyString())).thenReturn(IAuthenticator.ADMIN);
        doNothing().when(campaign.main()).doSendModMail(anyString(), anyString());
    }

    @AfterEach
    void deleteFiles() throws IOException {
        for (Path folder : List.of(tables, operations, armies, outside)) {
            try (var files = Files.walk(folder)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(file);
                }
            }
        }
    }

    private String run(Command command, String text) {
        campaign.messages().clear();
        command.process(new StringTokenizer(text, "#"), "Hanse");
        return String.join("\n", campaign.messages()).replace("Hanse: ", "");
    }

    /** The file outside, in all ways that a path can leave a folder; "%s" is the file. */
    private List<String> waysOut() {
        String absolute = secret.toAbsolutePath().toString();
        return List.of("../../campaign/" + NAME + "/private.txt", NAME + "/../../../campaign/" + NAME + "/private.txt",
              "..\\..\\campaign\\" + NAME + "\\private.txt", absolute, absolute.replace('\\', '/'));
    }

    @Test
    void filesOutsideCannotBeRead() {
        for (String path : waysOut()) {
            String withoutType = path.substring(0, path.length() - ".txt".length());
            String folder = path.substring(0, path.length() - "/private.txt".length());
            Map<Command, String> requests = new LinkedHashMap<>();
            requests.put(new BuildTableListCommand(), path);
            requests.put(new RequestBuildTableCommand(), "get#" + folder + "#private.txt");
            requests.put(new RequestBuildTableCommand(), "get#" + NAME + "#../" + path);
            requests.put(new AdminRequestBuildTableCommand(), "get#" + folder + "#private.txt");
            requests.put(new BuildTableValidatorCommand(), folder);
            requests.put(new RetrieveOperationCommand(), folder + "#private");
            requests.put(new RetrieveOperationCommand(), NAME + "#../" + withoutType);
            requests.put(new RetrieveAllOperationsCommand(), folder);
            requests.put(new RetrieveMulCommand(), path);

            requests.forEach((command, text) -> {
                String answer = run(command, text);
                assertFalse(answer.contains(SECRET), command.getClass().getSimpleName() + " " + text + ": " + answer);
                assertFalse(answer.contains("private.txt [Table"), answer);
                assertFalse(answer.isEmpty(), command.getClass().getSimpleName() + " gives no answer to " + text);
            });
        }
    }

    @Test
    void filesOutsideCannotBeWritten() throws IOException {
        for (String path : waysOut()) {
            String folder = path.substring(0, path.length() - "/private.txt".length());
            run(new AdminUploadBuildTableCommand(), path + "#changed");
            run(new UploadMulCommand(), path + "#changed");
            run(new SetOperationCommand(), folder + "#private#changed");

            assertEquals(SECRET, Files.readString(secret), path);
        }
        try (var files = Files.list(outside)) {
            assertEquals(1, files.count(), "no backup or other file");
        }
    }

    @Test
    void logsAreReadOnlyInTheServerFolder() throws IOException {
        Path server = Path.of("").toAbsolutePath();
        Path elsewhere = Files.writeString(server.resolveSibling(NAME + ".txt"), SECRET);
        try {
            for (String path : List.of("../" + NAME + ".txt", "campaign/../../" + NAME + ".txt", "/../" + NAME + ".txt",
                  elsewhere.toString())) {
                assertFalse(run(new AdminViewLogCommand(), path).contains(SECRET), path);
            }
        } finally {
            Files.delete(elsewhere);
        }

        verify(campaign.main(), atLeastOnce()).doSendModMail(anyString(), contains("denied"));
        for (String path : List.of("campaign/" + NAME + "/private.txt", "/campaign/" + NAME + "/private.txt")) {
            assertTrue(run(new AdminViewLogCommand(), path).contains(SECRET), path);
        }
    }

    @Test
    void linksLeadThroughTheBuildTables() {
        assertTrue(run(new BuildTableListCommand(), "").contains("buildtablelist#" + NAME + "\">"));

        String folder = run(new BuildTableListCommand(), NAME);
        assertTrue(folder.contains("Files in data/buildtables/" + NAME + "<br>"), folder);
        assertTrue(folder.contains("buildtablelist#" + NAME + "/Davion_Light.txt\">"), folder);

        String table = run(new BuildTableListCommand(), NAME + "/Davion_Light.txt");
        assertTrue(table.contains("buildtablelist#" + NAME + "/Common_Light.txt\">3 Common_Light"), table);
    }

    @Test
    void wholePathOfABuildTableStillWorks() {
        for (String start : List.of("data/buildtables/", "./data/buildtables/", "data\\buildtables\\")) {
            String table = run(new BuildTableListCommand(), start + NAME + "/Davion_Light.txt");
            assertTrue(table.contains("3 Common_Light"), table);
        }
        assertTrue(run(new BuildTableListCommand(), "data/buildtables").contains(NAME));
    }

    @Test
    void administratorsStillChangeAndReadFiles() throws IOException {
        assertEquals(NAME + "/Davion_Light.txt Saved",
              run(new AdminUploadBuildTableCommand(), NAME + "/Davion_Light.txt#5 Liao"));
        assertEquals(List.of("5 Liao"), Files.readAllLines(tables.resolve("Davion_Light.txt")));
        assertEquals(List.of("3 Common"), Files.readAllLines(tables.resolve("Davion_Light.txt.bak")));
        assertTrue(run(new AdminRequestBuildTableCommand(), "get#" + NAME + "#Davion_Light.txt").contains("|5 Liao"));
        assertTrue(run(new BuildTableValidatorCommand(), NAME).contains("Unknown table, or missing file extension? Liao"));

        run(new SetOperationCommand(), NAME + "#Raid#AttackerCost=5");
        assertEquals(List.of("AttackerCost=5"), Files.readAllLines(operations.resolve("Raid.txt")));
        assertEquals("PL|RSOD|Raid#AttackerCost=5#", run(new RetrieveOperationCommand(), NAME + "#Raid"));
        assertEquals("PL|RSOD|Raid#AttackerCost=5#", run(new RetrieveAllOperationsCommand(), NAME));

        assertEquals(NAME + "/lance.xml Saved", run(new UploadMulCommand(), NAME + "/lance.xml#<unit/>"));
        assertEquals("PL|RMF|lance.xml#<unit/>#", run(new RetrieveMulCommand(), NAME + "/lance.xml"));
        assertEquals("Unable to find file missing.xml", run(new RetrieveMulCommand(), "missing.xml"));
    }

    @Test
    void unitsComeOnlyFromTheArmies() throws IOException {
        Files.writeString(outside.resolve("lance.mul"), "<unit version=\"1\"/>");

        assertTrue(SUnit.createMULUnits("../../campaign/" + NAME + "/lance.mul").isEmpty());
        assertTrue(SUnit.createMULUnits(outside.resolve("lance.mul").toAbsolutePath().toString()).isEmpty());
    }

    @Test
    void allCommandLevelsAreSaved() throws IOException {
        Command first = mock(Command.class);
        when(first.getExecutionLevel()).thenReturn(3);
        Command last = mock(Command.class);
        when(last.getExecutionLevel()).thenReturn(7);
        doReturn(new Hashtable<>(Map.of("ACTIVATE", first, "WITHDRAW", last))).when(campaign.main()).getServerCommands();
        Path file = Path.of("data", "commands", "commands.dat");
        byte[] before = Files.exists(file) ? Files.readAllBytes(file) : null;
        try {
            run(new AdminSaveCommandLevelsCommand(), "");

            assertEquals(List.of("ACTIVATE#3", "WITHDRAW#7"), Files.readAllLines(file));
        } finally {
            if (before == null) {
                Files.delete(file);
            } else {
                Files.write(file, before);
            }
        }
    }

    @Test
    void missingSongsAreNoError() {
        assertTrue(run(new SingASongCommand(), "list").contains("teapot"));
    }
}
