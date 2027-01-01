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

package mekwars.common.presets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the folder with the preset files. */
class RulePresetFolderTest {
    private static final RulePresetGroup GROUP = RulePresetGroup.CHAOS_CAMPAIGN;

    @TempDir
    private Path parent;
    private Path path;
    private RulePresetFolder folder;

    @BeforeEach
    void setUp() {
        path = parent.resolve("data").resolve("rulepresets");
        folder = new RulePresetFolder(path);
    }

    private static RulePreset preset(String name, String months) {
        return new RulePreset(name, "", GROUP, Map.of("UseCampaignMonths", months));
    }

    private List<String> names() throws IOException {
        return folder.list(GROUP).stream().map(RulePresetFolder.Entry::getName).toList();
    }

    @Test
    void aMissingFolderIsEmptyAndIsMadeBySaving() throws IOException {
        assertEquals(List.of(), folder.list(GROUP));
        assertFalse(Files.exists(path));

        folder.save(preset("Test", "true"));

        assertEquals(List.of("Test"), names());
    }

    @Test
    void savingReplacesThePresetOfTheSameNameAndLeavesNoOtherFiles() throws IOException {
        folder.save(preset("Test", "true"));
        assertTrue(folder.exists("Test"));

        folder.save(preset("Test", "false"));

        assertEquals("false", folder.list(GROUP).getFirst().content().preset().values().get("UseCampaignMonths"));
        try (Stream<Path> files = Files.list(path)) {
            assertEquals(List.of(path.resolve("Test.xml")), files.toList());
        }
    }

    @Test
    void aDamagedFileDoesNotHideTheOthers() throws IOException {
        folder.save(preset("b", "true"));
        folder.save(preset("C", "true"));
        Files.writeString(path.resolve("a.xml"), "<rulePreset");
        Files.write(path.resolve("d.xml"), new byte[] { (byte) 0xFF, (byte) 0xFE });
        Files.writeString(path.resolve("notes.txt"), "no preset");
        Files.createDirectory(path.resolve("folder.xml"));

        assertEquals(List.of("a.xml", "b", "C", "d.xml"), names());
        assertFalse(folder.list(GROUP).getFirst().isReadable());
        assertNotNull(folder.list(GROUP).getFirst().problem());
    }

    @Test
    void deletingRemovesOnlyThisFile() throws IOException {
        folder.save(preset("One", "true"));
        folder.save(preset("Two", "true"));

        folder.delete(folder.list(GROUP).getFirst());

        assertEquals(List.of("Two"), names());
    }

    @ParameterizedTest
    @ValueSource(strings = { "", " ", "..", "../Test", "a/b", "a\\b", "C:Test", "/Test", "Test.", "Test ", " Test", ".Test",
                             "CON", "nul.old", "com1", "a\nb", "a*b", "<html>" })
    void namesThatAreNoSafeFileNamesAreRefused(String name) {
        assertFalse(RulePresetFolder.isValidName(name));
        RulePreset preset = preset(name, "true");
        assertThrows(RulePresetException.class, () -> folder.save(preset));
        assertThrows(RulePresetException.class, () -> folder.exists(name));
        assertFalse(Files.exists(path));
    }

    @ParameterizedTest
    @ValueSource(strings = { "A", "Campaign Operations", "Hot Spots - Draconis Reach (2026)", "Console", "Grüne Regeln 2.1" })
    void ordinaryNamesAreAllowed(String name) throws IOException {
        folder.save(preset(name, "true"));

        assertEquals(List.of(name), names());
    }
}
