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

package mekwars.server.campaign.pilot.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;
import java.util.Vector;

import megamek.common.battleValue.BVCalculator;
import megamek.common.equipment.WeaponMounted;
import megamek.common.equipment.WeaponType;
import megamek.common.units.Crew;
import megamek.common.units.Entity;
import megamek.common.units.Mek;
import megamek.common.units.Tank;
import mekwars.common.Unit;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the skills with rules of their own: their levels, choices and battle value modifiers. */
class SpecialPilotSkillsTest {
    private TestCampaign campaign;
    private SPilot pilot;

    @BeforeEach
    void setUp() {
        campaign = new TestCampaign();
        doReturn(null).when(campaign.main()).getHouseFromPartialString(any(), any());
        pilot = new SPilot("Kai", 4, 5);
    }

    @AfterEach
    void tearDown() {
        campaign.close();
    }

    private static WeaponMounted weapon(String name, double battleValue) {
        WeaponType type = mock(WeaponType.class);
        WeaponMounted weapon = mock(WeaponMounted.class);
        when(weapon.getType()).thenReturn(type);
        when(weapon.getName()).thenReturn(name);
        when(weapon.getDesc()).thenReturn(name);
        when(type.getBV(any())).thenReturn(battleValue);
        return weapon;
    }

    private static <T extends Entity> T unit(Class<T> type, WeaponMounted... weapons) {
        T unit = mock(type);
        Crew crew = mock(Crew.class);
        when(crew.getGunnery()).thenReturn(4);
        when(crew.getPiloting()).thenReturn(5);
        when(unit.getCrew()).thenReturn(crew);
        when(unit.getWeaponList()).thenReturn(Arrays.asList(weapons));
        when(unit.calculateBattleValue(false, true)).thenReturn(1000);
        return unit;
    }

    private static int shareOfBattleValue(double share, int gunneryBonus) {
        double factor = BVCalculator.bvSkillMultiplier(4 - gunneryBonus, 5) / BVCalculator.bvSkillMultiplier(4, 5);
        return (int) (1000 * share * (factor - 1));
    }

    @ParameterizedTest
    @CsvSource({"0, 1", "-1, 1", "1, 1", "3, 3"})
    void edgeHasAtLeastOneLevel(int level, int expected) {
        EdgeSkill edge = new EdgeSkill(PilotSkill.EdgeSkillID);

        edge.setLevel(level);

        assertEquals(expected, edge.getLevel());
    }

    @ParameterizedTest
    @CsvSource({"1, 20", "4, 20", "6, 0"})
    void edgeCanBeGainedAgainBelowTheMaximum(int level, int chance) {
        EdgeSkill edge = new EdgeSkill(PilotSkill.EdgeSkillID);
        edge.setLevel(level);
        edge.addToPilot(pilot);

        assertEquals(chance, edge.getChance(Unit.MEK, pilot));
    }

    @Test
    @Disabled("Bug: a pilot who has the maximum of Edge levels can still gain another one")
    void edgeCannotBeGainedAtTheMaximum() {
        EdgeSkill edge = new EdgeSkill(PilotSkill.EdgeSkillID);
        edge.setLevel(5);
        edge.addToPilot(pilot);

        assertEquals(0, edge.getChance(Unit.MEK, pilot));
    }

    @ParameterizedTest
    @CsvSource({"false, -1, -1, -1", "true, -1, 0, 0", "true, 2, 0, 2", "false, 2, -1, -1"})
    void astechHasLevelsAndBayModifierOnlyForItsRepairRules(boolean advancedRepair, int level, int bayModifier,
          int expectedLevel) {
        doReturn(advancedRepair).when(campaign.main()).isUsingAdvanceRepair();
        AstechSkill astech = new AstechSkill(PilotSkill.AsTechSkillID);
        int before = pilot.getBayModifier();

        astech.setLevel(level);
        astech.modifyPilot(pilot);

        assertEquals(expectedLevel, astech.getLevel());
        assertEquals(before + bayModifier, pilot.getBayModifier());
    }

    @ParameterizedTest
    @CsvSource({"0, Brawler", "1, Sniper"})
    void traitIsChosenFromThoseOfTheFaction(int roll, String expected) {
        Vector<String> traits = new Vector<>(List.of("Brawler*3*5", "Sniper"));
        doReturn(traits).when(campaign.main()).getFactionTraits(anyString());
        doReturn(roll).when(campaign.main()).getRandomNumber(2);

        new TraitSkill(PilotSkill.TraitID).assignTrait(pilot);

        assertEquals(expected, pilot.getTraitName());
    }

    @Test
    void factionWithoutTraitsGivesNone() {
        doReturn(new Vector<String>()).when(campaign.main()).getFactionTraits(anyString());
        String before = pilot.getTraitName();

        new TraitSkill(PilotSkill.TraitID).assignTrait(pilot);

        assertEquals(before, pilot.getTraitName());
    }

    @Test
    void weaponSpecialistNeverGetsABannedWeapon() {
        campaign.set("BannedWSWeapons", "Machine Gun");
        Mek unit = unit(Mek.class, weapon("Machine Gun", 5), weapon("PPC", 176), weapon("PPC", 176));

        new WeaponSpecialistSkill(PilotSkill.WeaponSpecialistSkillID).assignWeapon(unit, pilot);

        assertEquals("PPC", pilot.getWeapon());
    }

    @Test
    void weaponSpecialistIsPaidForTheShareOfTheChosenWeapon() {
        Mek unit = unit(Mek.class, weapon("PPC", 100), weapon("Medium Laser", 300));
        pilot.setWeapon("ppc");

        int modifier = new WeaponSpecialistSkill(PilotSkill.WeaponSpecialistSkillID).getBVMod(unit, pilot);

        assertEquals(shareOfBattleValue(0.25, 2), modifier);
    }

    @ParameterizedTest
    @CsvSource({"GB", "GL", "GM"})
    void gunneryBonusIsPaidForTheShareOfItsWeapons(String kind) {
        WeaponMounted matching = weapon("matching", 100);
        WeaponMounted other = weapon("other", 300);
        makeKind(matching, kind);

        assertEquals(shareOfBattleValue(0.25, 1), gunnery(kind).getBVMod(unit(Mek.class, matching, other), pilot));
    }

    @ParameterizedTest
    @CsvSource({"GB, Ballistic", "GL, Laser", "GM, Missile"})
    void flatGunneryModifierCountsTheWeaponsOfItsKind(String kind, String name) {
        campaign.set("USEFLATGUNNERY" + name.toUpperCase() + "MODIFIER", true)
              .set("Gunnery" + name + "BaseBVMod", 20);
        WeaponMounted first = weapon("first", 100);
        WeaponMounted second = weapon("second", 100);
        makeKind(first, kind);
        makeKind(second, kind);

        assertEquals(40, gunnery(kind).getBVMod(unit(Mek.class, first, second, weapon("other", 1))));
    }

    @ParameterizedTest
    @CsvSource({"GB, Ballistic", "GL, Laser"})
    @Disabled("Bug: the flat gunnery modifier counts anti-missile systems, which the proportional one leaves out")
    void flatGunneryModifierLeavesOutAntiMissileSystems(String kind, String name) {
        campaign.set("USEFLATGUNNERY" + name.toUpperCase() + "MODIFIER", true)
              .set("Gunnery" + name + "BaseBVMod", 20);
        WeaponMounted antiMissile = weapon("AMS", 30);
        makeKind(antiMissile, kind);
        when(antiMissile.getType().hasFlag(WeaponType.F_AMS)).thenReturn(true);

        assertEquals(0, gunnery(kind).getBVMod(unit(Mek.class, antiMissile)));
    }

    private static void makeKind(WeaponMounted weapon, String kind) {
        WeaponType type = weapon.getType();
        when(type.hasFlag(switch (kind) {
            case "GB" -> WeaponType.F_BALLISTIC;
            case "GL" -> WeaponType.F_ENERGY;
            default -> WeaponType.F_MISSILE;
        })).thenReturn(true);
    }

    private static SPilotSkill gunnery(String kind) {
        return switch (kind) {
            case "GB" -> new GunneryBallisticSkill(PilotSkill.GunneryBallisticSkillID);
            case "GL" -> new GunneryLaserSkill(PilotSkill.GunneryLaserSkillID);
            default -> new GunneryMissileSkill(PilotSkill.GunneryMissileSkillID);
        };
    }

    @ParameterizedTest
    @CsvSource({"false, false, 50", "true, false, 100", "false, true, 100"})
    void painResistanceCountsDoubleWithCase(boolean hasCase, boolean hasCaseII, int expected) {
        Mek unit = unit(Mek.class);
        when(unit.hasCase()).thenReturn(hasCase);
        when(unit.hasCASEII()).thenReturn(hasCaseII);

        assertEquals(expected, new PainResistanceSkill(PilotSkill.PainResistanceSkillID).getBVMod(unit));
    }

    @ParameterizedTest
    @CsvSource({"false, false, 0", "true, false, 50", "false, true, 50"})
    void ironManCountsOnlyWithCase(boolean hasCase, boolean hasCaseII, int expected) {
        Mek unit = unit(Mek.class);
        when(unit.hasCase()).thenReturn(hasCase);
        when(unit.hasCASEII()).thenReturn(hasCaseII);

        assertEquals(expected, new IronManSkill(PilotSkill.IronManSkillID).getBVMod(unit, pilot));
    }

    @Test
    void ironManAddsNothingToAPilotWithPainResistance() {
        Mek unit = unit(Mek.class);
        when(unit.hasCase()).thenReturn(true);
        new PainResistanceSkill(PilotSkill.PainResistanceSkillID).addToPilot(pilot);

        assertEquals(0, new IronManSkill(PilotSkill.IronManSkillID).getBVMod(unit, pilot));
    }

    @Test
    void meleeSpecialistCountsWeightAndClubs() {
        campaign.set("MeleeSpecialistUseSpeedFactor", false)
              .set("MeleeSpecialistBaseBVMod", 40)
              .set("HatchetRating", 7);
        MeleeSpecialistSkill skill = new MeleeSpecialistSkill(PilotSkill.MeleeSpecialistSkillID);
        Mek unit = unit(Mek.class);
        when(unit.getWeight()).thenReturn(50.0);
        doReturn(List.of(mock(megamek.common.equipment.MiscMounted.class))).when(unit).getClubs();

        assertEquals(207, skill.getBVMod(unit, pilot));
        assertEquals(0, skill.getBVMod(unit(Tank.class), pilot));
    }

    @Test
    void maneuveringAceCountsTheSpeed() {
        campaign.set("ManeuveringAceBaseBVMod", 50).set("ManeuveringAceSpeedRating", 5);
        Mek unit = unit(Mek.class);
        when(unit.getRunMP()).thenReturn(8);

        assertEquals(80, new ManeuveringAceSkill(PilotSkill.ManeuveringAceSkillID).getBVMod(unit));
    }

    @Test
    @Disabled("Bug: without a faction, Maneuvering Ace gives 0 instead of using the campaign settings")
    void maneuveringAceUsesTheCampaignSettingsForAPilotWithoutFaction() {
        campaign.set("ManeuveringAceBaseBVMod", 50).set("ManeuveringAceSpeedRating", 5);
        Mek unit = unit(Mek.class);
        when(unit.getRunMP()).thenReturn(8);

        assertEquals(80, new ManeuveringAceSkill(PilotSkill.ManeuveringAceSkillID).getBVMod(unit, pilot));
    }

    @Test
    @Disabled("Bug: the BV modifier of Pain Resistance fails with a NullPointerException without a faction")
    void painResistanceUsesTheCampaignSettingForAPilotWithoutFaction() {
        Mek unit = unit(Mek.class);

        assertEquals(50, new PainResistanceSkill(PilotSkill.PainResistanceSkillID).getBVMod(unit, pilot));
    }

}
