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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import mekwars.common.chaos.CampaignParts;
import mekwars.common.chaos.CampaignSystem;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.ChaosSetting;
import mekwars.common.chaos.ContractRules;
import mekwars.common.chaos.ContractRules.Term;
import mekwars.common.chaos.ContractType;
import mekwars.common.chaos.CrewRules;
import mekwars.common.chaos.MercenaryPilots;
import mekwars.common.chaos.PriceRules;
import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.chaos.PriceRules.Experience;
import mekwars.common.chaos.PriceRules.Ware;
import mekwars.common.chaos.RepairRules.AmmoLevel;
import mekwars.common.chaos.RepairRules.Condition;
import mekwars.common.chaos.RepairRules.DamagedUnit;
import mekwars.common.chaos.RepairRules.UnitKind;
import mekwars.common.chaos.RepairTimeSetting;
import mekwars.common.chaos.RepairWait;
import mekwars.common.chaos.StartForceRules;
import mekwars.common.chaos.TrackResult;
import mekwars.common.chaos.TrainingLimit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the presets that come with the client. */
class SuppliedRulePresetsTest {
    private static RulePresetFolder.Entry find(String name) throws IOException {
        Path folder = Path.of(System.getProperty("mekwars.templates"), "client-dist")
                            .resolve(RulePresetFolder.DEFAULT_PATH);
        List<RulePresetFolder.Entry> entries = new RulePresetFolder(folder).list(RulePresetGroup.CHAOS_CAMPAIGN);
        assertEquals(4, entries.size());
        return entries.stream().filter(entry -> name.equals(entry.getName())).findFirst().orElseThrow();
    }

    private static ChaosRules getRules(String name) throws IOException {
        Map<String, String> values = find(name).content().preset().values();
        // settings that the preset does not have stay as they are on the server
        return new ChaosRules(key -> values.getOrDefault(key, List.of(ChaosSetting.values()).stream()
                                                                    .filter(setting -> setting.getKey().equals(key))
                                                                    .findFirst().orElseThrow().getDefaultValue()));
    }

    /** A setting that is added later must be added to the presets of its system, too. */
    @ParameterizedTest
    @CsvSource({ "Campaign Operations, CHAOS_CAMPAIGN", "Tukayyid, CHAOS_CAMPAIGN", "Draconis Reach, MERCENARIES", "Hinterlands, MERCENARIES" })
    void aPresetHasAllSettingsOfItsSystem(String name, CampaignSystem system) throws IOException {
        RulePresetFolder.Entry entry = find(name);

        assertTrue(entry.isReadable());
        assertEquals(List.of(), entry.content().ignored());
        assertEquals(system, getRules(name).getSystem());
        for (ChaosSetting setting : ChaosSetting.values()) {
            boolean isGeneral = (setting.getSection() == ChaosSetting.Section.GENERAL)
                                      || (setting.getSection() == ChaosSetting.Section.CUSTOM)
                                      || setting.getSection().name().startsWith("START_FORCE");
            boolean isWarchest = setting.getSection().name().startsWith("WARCHEST");
            boolean isExpected = isGeneral || (isWarchest == (system == CampaignSystem.CHAOS_CAMPAIGN));
            assertEquals(isExpected, entry.content().preset().values().containsKey(setting.getKey()), setting.getKey());
        }
        assertEquals("true", entry.content().preset().values().get("AllowPersonalPilotQueues"));
        // the months already have an effect, so a preset must not switch them without being asked
        assertFalse(entry.content().preset().values().containsKey("UseCampaignMonths"));
    }

    /** With a preset, "Custom" begins as a copy of its system, and the operator changes what should be different. */
    @ParameterizedTest
    @CsvSource({ "Campaign Operations", "Tukayyid", "Draconis Reach", "Hinterlands" })
    void customBeginsAsTheSystemOfThePreset(String name) throws IOException {
        Map<String, String> values = new HashMap<>(find(name).content().preset().values());
        CampaignParts parts = getRules(name).getParts();

        values.put("CampaignSystem", CampaignSystem.CUSTOM.getKey());

        assertEquals(parts, new ChaosRules(values::get).getParts());
    }

    @Test
    void draconisReachAndHinterlandsDiffer() throws IOException {
        ChaosRules draconis = getRules("Draconis Reach");
        ChaosRules hinterlands = getRules("Hinterlands");

        assertEquals(MercenaryPilots.NAMED_PILOTS, draconis.getMercenaryPilots());
        assertEquals(MercenaryPilots.ALL_PILOTS, hinterlands.getMercenaryPilots());
        ContractRules contracts = hinterlands.getContractRules();
        assertTrue(contracts.isPossible(Term.BASE_PAY, 13));
        assertFalse(contracts.isPossible(Term.BASE_PAY, 14));
        assertTrue(draconis.getContractRules().isPossible(Term.BASE_PAY, 17));
        assertEquals(0, draconis.getReputationRules().afterBattle(0, TrackResult.SUCCESSFUL, TrackResult.UNSUCCESSFUL));
        assertEquals(1,
              hinterlands.getReputationRules().afterBattle(0, TrackResult.SUCCESSFUL, TrackResult.UNSUCCESSFUL));
        assertEquals(7, hinterlands.getReputationRules().afterContractBroken(10, 3500, 3500));
        assertTrue(hinterlands.getMercenaryRules().isUnitCountAllowed(1, 9, 0));
    }

    /** Battles without a contract are an addition of MekWars, so the presets do not turn them on. */
    @ParameterizedTest
    @CsvSource({ "Campaign Operations, false", "Tukayyid, false", "Draconis Reach, true", "Hinterlands, true" })
    void onlyMercenariesHaveContracts(String name, boolean hasContracts) throws IOException {
        assertEquals(hasContracts, getRules(name).usesContracts());
        assertTrue(getRules(name).getMissions().isEmpty());
    }

    /** The book rolls for the time between two battles of a month; the older one always has the standard time. */
    @Test
    void onlyDraconisReachRollsForRepairTime() throws IOException {
        Map<String, String> draconis = find("Draconis Reach").content().preset().values();
        Map<String, String> hinterlands = find("Hinterlands").content().preset().values();

        for (RepairTimeSetting setting : RepairTimeSetting.values()) {
            String expected = (setting == RepairTimeSetting.ROLL) ? "true" : setting.getDefaultValue();
            assertEquals(expected, draconis.get(setting.getKey()), setting.getKey());
        }
        assertEquals("false", hinterlands.get(RepairTimeSetting.ROLL.getKey()));
        assertEquals("false", hinterlands.get(RepairTimeSetting.OMNI_READY.getKey()));
    }

    /** Hinterlands, p. 132, and Draconis Reach, p. 144. */
    @Test
    void anExpeditionIsLongerInHinterlands() throws IOException {
        assertEquals(3, getRules("Draconis Reach").getTrackRules().getLength(ContractType.EXPEDITION));
        assertEquals(6, getRules("Hinterlands").getTrackRules().getLength(ContractType.EXPEDITION));
    }

    /** Succession Wars, p. 4, and the Veteran Command of Draconis Reach, p. 19, with larger forces. */
    @ParameterizedTest
    @CsvSource({ "Campaign Operations, 12, 15, -1, -1, 3, 4, 3, 4, 0", "Draconis Reach, 12, 15, 16000, 20000, 4, 5, 4, 5, 6000",
                 "Hinterlands, 12, 15, 16000, 20000, 4, 5, 4, 5, 6000", "Tukayyid, -1, -1, 40000, 40000, 4, 5, 3, 4, 0" })
    void aPresetHasItsStartForce(String name, int units, int clanUnits, int battleValue, int clanBattleValue, int gunnery,
          int piloting, int clanGunnery, int clanPiloting, int supportPoints) throws IOException {
        ChaosRules rules = getRules(name);
        StartForceRules others = rules.getStartForceRules(false);
        StartForceRules clan = rules.getStartForceRules(true);

        assertTrue(rules.hasStartForce());
        assertEquals(units, others.size().units());
        assertEquals(clanUnits, clan.size().units());
        assertEquals(battleValue, others.size().battleValue());
        assertEquals(clanBattleValue, clan.size().battleValue());
        assertEquals(new CrewRules.Skills(gunnery, piloting), others.skills());
        assertEquals(new CrewRules.Skills(clanGunnery, clanPiloting), clan.skills());
        assertEquals(supportPoints, rules.getStartSupportPoints());
    }

    @Test
    void tukayyidDiffersFromCampaignOperations() throws IOException {
        ChaosRules tukayyid = getRules("Tukayyid");
        ChaosRules operations = getRules("Campaign Operations");

        assertEquals(30, tukayyid.getWarchestRepairs().getRearmPrice(Map.of(AmmoLevel.STANDARD, 3)));
        assertEquals(10, operations.getWarchestRepairs().getRearmPrice(Map.of(AmmoLevel.STANDARD, 3)));
        assertEquals(RepairWait.DAMAGED, tukayyid.getWarchestRepairs().repairWait());
        assertEquals(RepairWait.NONE, operations.getWarchestRepairs().repairWait());
        assertTrue(tukayyid.isNewUnitWaiting());
        assertFalse(operations.isNewUnitWaiting());
        assertEquals(5, tukayyid.getWarchestRules().getFixedRate(true));
        assertEquals(10, tukayyid.getWarchestRules().getFixedRate(false));
        assertEquals(0, operations.getWarchestRules().getFixedRate(false));
        assertTrue(tukayyid.getWarchestRules().doSupportPointsExpire());
        assertFalse(operations.getWarchestRules().doSupportPointsExpire());
        assertEquals(TrainingLimit.SKILLS_OR_ABILITY, tukayyid.getWarchestTraining().limit());
        assertEquals(TrainingLimit.ONE_STEP, operations.getWarchestTraining().limit());
    }

    /** Battle of Tukayyid, p. 16, with the errata 4.0: the Clans pay the same as ComStar. */
    @Test
    void tukayyidHasTheFlatPricesOfTheBook() throws IOException {
        ChaosRules tukayyid = getRules("Tukayyid");
        PriceRules prices = tukayyid.getWarchestPrices();

        for (boolean isClan : List.of(true, false)) {
            Ware unit = new Ware(UnitKind.MEK, 50, 0, 1500, isClan, !isClan);
            assertEquals(1000, prices.getBuyingPrice(unit));
            assertEquals(250, prices.getSellingPrice(unit, true));
            assertEquals(0, prices.getSellingPrice(unit, false));
            assertEquals(13, prices.getReconfigurePrice(50, isClan));
            assertEquals(OptionalInt.of(100), prices.getHiringPrice(Crew.MEK_PILOT, 0, Experience.REGULAR, isClan));
            assertEquals(OptionalInt.of(100), prices.getHiringPrice(Crew.MEK_PILOT, 0, Experience.VETERAN, isClan));
            assertEquals(30, prices.getHealingPrice(Crew.MEK_PILOT, 1, isClan));
            DamagedUnit damaged = new DamagedUnit(UnitKind.MEK, 50, 0, isClan, true, Condition.DAMAGED);
            assertEquals(150, tukayyid.getWarchestRepairs().getRepairPrice(damaged));
        }
    }
}
