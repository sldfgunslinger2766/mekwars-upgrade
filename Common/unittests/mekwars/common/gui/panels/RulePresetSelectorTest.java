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

package mekwars.common.gui.panels;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import mekwars.common.chaos.ChaosSetting;
import mekwars.common.chaos.RepairTimeSetting;
import mekwars.common.presets.RulePreset;
import mekwars.common.presets.RulePresetFolder;
import mekwars.common.presets.RulePresetGroup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests loading, saving and deleting of presets without any window or server around the panel. */
class RulePresetSelectorTest {
    private static final RulePresetGroup GROUP = RulePresetGroup.CHAOS_CAMPAIGN;

    @TempDir
    private Path path;
    private RulePresetFolder folder;
    private final Map<String, String> settings = new HashMap<>();
    private final List<Map<String, String>> received = new ArrayList<>();
    private TestSelector selector;

    /** Answers the questions instead of the operator. */
    private final class TestSelector extends RulePresetSelector {
        private static final long serialVersionUID = 1L;
        private final transient List<String> messages = new ArrayList<>();
        private transient List<Change> shownChanges = List.of();
        private boolean agrees = true;
        private String name = "New";

        TestSelector() {
            super(folder, GROUP, settings::get, received::add);
        }

        @Override
        RulePreset askForName(RulePreset preset) {
            return (name == null) ? null : new RulePreset(name, "text", GROUP, preset.values());
        }

        @Override
        boolean confirmChanges(String presetName, List<Change> changes) {
            shownChanges = changes;
            return agrees;
        }

        @Override
        boolean confirm(String question) {
            messages.add(question);
            return agrees;
        }

        @Override
        void showMessage(String message) {
            messages.add(message);
        }
    }

    @BeforeEach
    void setUp() throws IOException {
        folder = new RulePresetFolder(path);
        folder.save(new RulePreset("Months", "", GROUP,
              Map.of("UseCampaignMonths", "true", "AllowSittingOut", "true")));
        for (ChaosSetting setting : ChaosSetting.values()) {
            settings.put(setting.getKey(), setting.getDefaultValue());
        }
        settings.put("UseCampaignMonths", "false");
        settings.put("AllowSittingOut", "true");
        settings.put("BattlesPerMonth", "1");
        settings.put("AllowPersonalPilotQueues", "false");
        settings.put("PlayersCanBuyPilotUpgrades", "false");
        for (RepairTimeSetting setting : RepairTimeSetting.values()) {
            settings.put(setting.getKey(), setting.getDefaultValue());
        }
        selector = new TestSelector();
    }

    @Test
    void loadingHandsOverOnlyWhatChanges() {
        selector.select("Months");
        selector.load();

        assertEquals(List.of(new RulePresetSelector.Change("UseCampaignMonths", "false", "true")),
              selector.shownChanges);
        assertEquals(List.of(Map.of("UseCampaignMonths", "true")), received);
    }

    @Test
    void onePartIsLoadedAlone() throws IOException {
        folder.save(new RulePreset("Mix", "", GROUP, Map.of("UseCampaignMonths", "true", "CampaignSystem", "Custom",
              "CustomPilots", "AllPilots", "MercenaryIdleTrainingFactor", "5", "ReputationStart", "7")));
        selector.refresh();
        selector.select("Mix");
        selector.selectPart("PILOTS");
        selector.load();

        assertEquals(List.of(Map.of("CustomPilots", "AllPilots", "MercenaryIdleTrainingFactor", "5")), received);
    }

    @Test
    void nothingIsLoadedWithoutConsentSelectionOrChange() {
        selector.load();
        selector.agrees = false;
        selector.select("Months");
        selector.load();
        assertEquals(List.of(), selector.messages);

        selector.agrees = true;
        settings.put("UseCampaignMonths", "true");
        selector.load();

        assertEquals(1, selector.messages.size());
        assertEquals(List.of(), received);
    }

    @Test
    void settingsThatDoNotExistHereAreNamedAndLeftOut() throws IOException {
        settings.remove("UseCampaignMonths");
        RulePresetFolder.Entry entry = folder.list(GROUP).getFirst();

        assertEquals(List.of(), selector.getChanges(entry.content().preset()));
        assertTrue(selector.describe(entry).contains("not loaded: UseCampaignMonths"));
    }

    @Test
    void savingWritesThePresentValues() throws IOException {
        selector.saveAs();

        RulePreset saved = folder.list(GROUP).getLast().content().preset();
        assertEquals("New", saved.name());
        assertEquals(settings, saved.values());
        assertEquals(List.of(), selector.messages);
    }

    @Test
    void aPresetIsOnlyReplacedWithConsent() throws IOException {
        selector.name = "Months";
        selector.agrees = false;
        selector.saveAs();
        assertEquals("true", folder.list(GROUP).getFirst().content().preset().values().get("UseCampaignMonths"));

        selector.agrees = true;
        selector.saveAs();

        assertEquals("false", folder.list(GROUP).getFirst().content().preset().values().get("UseCampaignMonths"));
        assertEquals(2, selector.messages.size());
    }

    @Test
    void wrongNamesAndWrongValuesAreNotSaved() throws IOException {
        selector.name = "../New";
        selector.saveAs();
        assertEquals(1, selector.messages.size());

        selector.name = "New";
        settings.put("UseCampaignMonths", "maybe");
        selector.saveAs();

        assertTrue(selector.messages.getLast().contains("UseCampaignMonths"));
        assertEquals(1, folder.list(GROUP).size());
    }

    @Test
    void cancellingTheNameSavesNothing() throws IOException {
        selector.name = null;
        selector.saveAs();

        assertEquals(1, folder.list(GROUP).size());
    }

    @Test
    void deletingNeedsConsentAndWorksForDamagedFiles() throws IOException {
        Files.writeString(path.resolve("bad.xml"), "<rulePreset");
        selector.refresh();
        selector.select("bad.xml");
        selector.load();
        selector.agrees = false;
        selector.delete();
        assertEquals(2, folder.list(GROUP).size());

        selector.agrees = true;
        selector.delete();

        assertEquals(List.of("Months"), folder.list(GROUP).stream().map(RulePresetFolder.Entry::getName).toList());
        assertEquals(List.of(), received);
    }
}
