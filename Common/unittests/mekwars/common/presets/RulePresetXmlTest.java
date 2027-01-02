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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import mekwars.common.chaos.ChaosSetting;
import mekwars.common.chaos.RepairTimeSetting;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the format of the preset files. */
class RulePresetXmlTest {
    private static final String START = "<rulePreset version='1' group='ChaosCampaign'><name>Test</name>";
    private static final String END = "</rulePreset>";

    private static RulePresetXml.Content read(String text) throws RulePresetException {
        return RulePresetXml.read(text.getBytes(StandardCharsets.UTF_8));
    }

    private static String setting(String name, String value) {
        return "<setting name='" + name + "'>" + value + "</setting>";
    }

    @Test
    void aPresetIsTheSameAfterWritingAndReading() throws RulePresetException {
        Map<String, String> values = new HashMap<>(Map.of("UseCampaignMonths", "true", "AllowSittingOut", "false",
              "BattlesPerMonth", "2", "AllowPersonalPilotQueues", "true", "PlayersCanBuyPilotUpgrades", "true"));
        for (RepairTimeSetting setting : RepairTimeSetting.values()) {
            values.put(setting.getKey(), setting.getDefaultValue());
        }
        for (ChaosSetting setting : ChaosSetting.values()) {
            values.put(setting.getKey(), setting.getDefaultValue());
        }
        RulePreset preset = new RulePreset("Gr\u00fcne Legion", "<b> & \"line\"\n- second 'line' ]]>",
              RulePresetGroup.CHAOS_CAMPAIGN, values);

        String text = RulePresetXml.write(preset);
        RulePresetXml.Content content = read(text);

        assertEquals(preset, content.preset());
        assertEquals(List.of(), content.ignored());
        assertEquals(List.of(), content.preset().getMissingSettings());
        assertTrue(text.contains("<setting name=\"UseCampaignMonths\">true</setting>"), text);
    }

    @Test
    void aFileWrittenByHandCanHaveSpacesCommentsAndAByteOrderMark() throws RulePresetException {
        RulePresetXml.Content content = read("\uFEFF" + START + "<!-- months --><other>1</other>"
                                                  + setting("UseCampaignMonths", "\n  true\n") + END);

        assertEquals(Map.of("UseCampaignMonths", "true"), content.preset().values());
        List<String> missing = content.preset().getMissingSettings();
        assertEquals(RulePresetGroup.CHAOS_CAMPAIGN.getSettings().size() - 1, missing.size());
        assertTrue(missing.contains("AllowSittingOut"));
        assertEquals("", content.preset().description());
    }

    @Test
    void unknownSettingsAndWrongValuesAreReportedAndNotLoaded() throws RulePresetException {
        RulePresetXml.Content content = read(START + setting("UseCampaignMonths", "yes") + setting("BattlesPerMonth", "11")
                                                  + setting("AdminPassword", "x") + setting("AllowSittingOut", "") + END);

        assertEquals(Map.of(), content.preset().values());
        assertEquals(List.of("UseCampaignMonths", "BattlesPerMonth", "AdminPassword", "AllowSittingOut"), content.ignored());
    }

    @ParameterizedTest
    @ValueSource(strings = {
          "", "just text", START, "<other version='1'/>",
          "<rulePreset group='ChaosCampaign'><name>Test</name></rulePreset>",
          "<rulePreset version='2' group='ChaosCampaign'><name>Test</name></rulePreset>",
          "<rulePreset version='1' group='ChaosCampaign'><name> </name></rulePreset>",
          "<rulePreset version='1' group='ChaosCampaign'/>",
          "<rulePreset version='1' group='Other'><name>Test</name></rulePreset>",
          "<rulePreset version='1'><name>Test</name></rulePreset>",
          START + "<setting name='UseCampaignMonths'>true</setting><setting name='UseCampaignMonths'>false</setting>" + END,
          "<!DOCTYPE rulePreset [<!ENTITY e SYSTEM 'file:///secret'>]>" + START + "<description>&e;</description>" + END })
    void textThatIsNoPresetIsRefused(String text) {
        RulePresetException problem = assertThrows(RulePresetException.class, () -> read(text));

        assertTrue(problem.getMessage().endsWith("."), problem.getMessage());
    }

    @Test
    void charactersThatXmlDoesNotAllowAreFoundBeforeSaving() {
        RulePreset preset = new RulePreset("Test", "a\u0001b", RulePresetGroup.CHAOS_CAMPAIGN, Map.of());

        assertThrows(RulePresetException.class, () -> RulePresetXml.write(preset));
    }

    @Test
    void aPresetCannotHoldSettingsOutsideItsGroup() {
        Map<String, String> values = Map.of("AdminPassword", "x");

        assertThrows(IllegalArgumentException.class,
              () -> new RulePreset("Test", "", RulePresetGroup.CHAOS_CAMPAIGN, values));
    }
}
