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

package mekwars.server.campaign.operations;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.TreeMap;

import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests reading the files of the operations, and writing the list of them for the clients. */
class OperationFilesTest {
    private static final Path FOLDER = Path.of("data", "operations");
    private static final Path LIST = FOLDER.resolve("OpList.txt");

    private TestCampaign campaign;

    @BeforeEach
    void createFolders() throws IOException {
        campaign = new TestCampaign();
        Files.createDirectories(FOLDER.resolve("short"));
        Files.createDirectories(FOLDER.resolve("long"));
    }

    @AfterEach
    void deleteFiles() throws IOException {
        campaign.close();
        Files.deleteIfExists(LIST);
    }

    @Test
    void fileReplacesDefaults() throws IOException {
        writeFile("short", "Test Raid 1.txt", "OperationRange=77\n");

        Operation operation = new OperationLoader().loadOpValues("Test Raid 1.txt");

        assertEquals("Test Raid 1", operation.getName());
        assertEquals(77, operation.getIntValue("OperationRange"));
        assertEquals("100", operation.getValue("MaxPlanetOwnership"), "the default");
    }

    @Test
    void valuesOfTheLongFileCount() throws IOException {
        writeFile("short", "Test Raid 2.txt", "OperationRange=77\nMinPlanetOwnership=5\n");
        writeFile("long", "Test Raid 2.txt", "OperationRange=88\n");

        Operation operation = new OperationLoader().loadOpValues("Test Raid 2.txt");

        assertEquals(88, operation.getIntValue("OperationRange"));
        assertEquals(5, operation.getIntValue("MinPlanetOwnership"));
    }

    @Test
    void missingFileGivesDefaults() {
        assertEquals("30", new OperationLoader().loadOpValues("Missing.txt").getValue("OperationRange"));
    }

    @Test
    void removedAutoResolveIsOnlyReportedIfItIsOn() {
        Properties values = new Properties();
        assertFalse(OperationLoader.usesAutoResolve(values));

        values.setProperty("AutoResolveBattle", "false");
        assertFalse(OperationLoader.usesAutoResolve(values));

        values.setProperty("AutoResolveBattle", "true ");
        assertTrue(OperationLoader.usesAutoResolve(values));
    }

    @Test
    void operationWithRemovedAutoResolveIsStillRead() throws IOException {
        writeFile("short", "Test Raid 6.txt", "AutoResolveBattle=true\nOperationRange=77\n");

        assertEquals(77, new OperationLoader().loadOpValues("Test Raid 6.txt").getIntValue("OperationRange"));
    }

    @Test
    void listHasOneLineForEachOperation() throws IOException {
        Files.writeString(LIST, "old\n");

        List<String> lines = write(operation("Alpha"), operation("Beta",
              "OnlyAgainstFactoryWorlds", "true", "OnlyAgainstNonHomeWorlds", "true", "OperationRange", "60",
              "LegalDefendFactions", "Davion$", "AllowPlanetFlags", "A^", "DisallowPlanetFlags", "B^",
              "MinSubFactionAccessLevel", "3", "MinPlanetOwnershipIgnoredByDefender", "true"));

        assertEquals(3, lines.size());
        assertTrue(lines.get(0).startsWith("#Timestamp="));
        assertEquals("Alpha*30*#33FFFF*0*any*any*50*50*0*100*false*false*allFactions*^ ^*^ ^*0*false*", lines.get(1));
        assertEquals("Beta*60*#33FFFF*0*only*none*50*50*0*100*false*false*Davion$*A^*B^*3*true*", lines.get(2));
    }

    @Test
    void listNamesTheFactionsThatAreLeft() throws IOException {
        for (String name : List.of("Davion", "Kurita", "Liao")) {
            SHouse house = new SHouse(name.length() + name.charAt(0), name, "#FFFFFF", 4, 5, name.substring(0, 2));
            campaign.main().getData().addHouse(house);
        }

        List<String> lines = write(operation("Alpha", "IllegalDefendFactions", "Kurita$"));

        String factions = lines.get(1).split("\\*")[12];
        assertTrue(factions.contains("Davion$") && factions.contains("Liao$"), factions);
        assertEquals("Davion$Liao$".length(), factions.length(), factions);
    }

    @Test
    void filesAreClosed() throws IOException {
        Path file = writeFile("short", "Test Raid 3.txt", "OperationRange=77\n");

        new OperationLoader().loadOpValues("Test Raid 3.txt");

        assertDoesNotThrow(() -> Files.delete(file));
    }

    @Test
    void anyOperationCanHaveMulArmiesOnly() throws IOException {
        writeFile("short", "A Test Raid 4.txt", "MULArmiesOnly=true\n");
        writeFile("short", "Z Test Raid 5.txt", "MULArmiesOnly=false\n");

        assertTrue(new OperationManager().hasMULOnlyOps());
    }

    /** Writes a file that is deleted when the tests end. */
    private static Path writeFile(String folder, String name, String content) throws IOException {
        Path file = FOLDER.resolve(folder).resolve(name);
        Files.writeString(file, content);
        file.toFile().deleteOnExit();
        return file;
    }

    private static Operation operation(String name, String... values) {
        Properties properties = new Properties();
        for (int i = 0; i + 1 < values.length; i += 2) {
            properties.setProperty(values[i], values[i + 1]);
        }
        return new Operation(name, new DefaultOperation(), properties);
    }

    private static List<String> write(Operation... operations) throws IOException {
        TreeMap<String, Operation> byName = new TreeMap<>();
        for (Operation operation : operations) {
            byName.put(operation.getName(), operation);
        }
        new OperationWriter().writeOpList(byName);
        return Files.readAllLines(LIST);
    }
}
