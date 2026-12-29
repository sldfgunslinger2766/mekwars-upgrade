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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Vector;

import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.pilot.SPilot;
import mekwars.server.campaign.pilot.SPilotSkills;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests how players spend the experience of their pilots on skills and sell skills again. */
class PilotTrainingCommandsTest extends CommandTestBase {
    private static final String DODGE = "Dodge Maneuver";

    private SPilot pilot;
    private SUnit unit;

    @BeforeEach
    void createPilot() {
        SPilotSkills.initializePilotSkills();
        campaign.set("PlayersCanBuyPilotUpgrades", true).set("PlayersCanSellPilotUpgrades", true)
              .set("BaseRollToLevel", 100).set("MultiplierPerPreviousLevel", 1).set("chanceforDMforMek", 20)
              .set("chanceforEDforMek", 30).set("PilotUpgradeSellBackPercent", 0.5);
        unit = giveUnit(hanse);
        pilot = (SPilot) unit.getPilot();
        pilot.setExperience(1000);
    }

    private void promote(String skill) {
        send(new PromotePilotCommand(), UNIT + "#" + skill, hanse);
    }

    private void demote(String skill) {
        send(new DemotePilotCommand(), UNIT + "#" + skill, hanse);
    }

    @Test
    void betterPilotsNeedMoreExperience() {
        promote("gunnery");
        assertEquals(3, pilot.getGunnery());
        assertEquals(900, pilot.getExperience());

        promote("piloting");
        assertEquals(4, pilot.getPiloting());
        assertEquals(700, pilot.getExperience());
    }

    @Test
    void trainingIsRefused() {
        pilot.setExperience(99);
        promote("gunnery");
        assertMessage("does not have enough experience");

        campaign.set("PilotsMustLevelEvenly", true);
        promote("gunnery");
        assertMessage("Try leveling piloting first");

        campaign.set("MaxPilotUpgrades", 0);
        promote(DODGE);
        assertMessage("already has the maximum allowed skills");

        campaign.set("PlayersCanBuyPilotUpgrades", false);
        promote(DODGE);
        demote(DODGE);
        assertEquals(4, pilot.getGunnery());
        assertEquals(99, pilot.getExperience());
    }

    @Test
    void pilotsAtTheFrontAreNotTrained() {
        SArmy army = mock(SArmy.class);
        when(army.isUnitInArmy(unit)).thenReturn(true);
        when(hanse.getArmies()).thenReturn(new Vector<>(List.of(army)));
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);

        promote(DODGE);

        assertMessage("needs to return to base");
        assertEquals(1000, pilot.getExperience());
    }

    @Test
    void skillIsBoughtAndSoldForHalfOfTheExperience() {
        promote(DODGE);
        assertTrue(pilot.getSkills().has(PilotSkill.DodgeManeuverSkillID));
        assertEquals(980, pilot.getExperience());

        demote(DODGE);
        assertFalse(pilot.getSkills().has(PilotSkill.DodgeManeuverSkillID));
        assertEquals(990, pilot.getExperience());

        demote(DODGE);
        assertMessage("does not have " + DODGE);
        assertEquals(990, pilot.getExperience());
    }

    @Test
    void skillIsOnlyBoughtOnce() {
        promote(DODGE);
        promote(DODGE);

        assertEquals(980, pilot.getExperience());
    }

    @Test
    void soldSkillHasNoEffect() {
        promote(DODGE);
        demote(DODGE);

        assertEquals(0, pilot.getMegaMekOptions().size());
    }

    @Test
    void edgeOfOnePilotDoesNotChangeThatOfOthers() {
        SPilot other = new SPilot("Morgan", 4, 5);
        other.setExperience(1000);
        promote("Edge");
        when(unit.getPilot()).thenReturn(other);
        promote("Edge");
        int level = pilot.getSkills().getPilotSkill(PilotSkill.EdgeSkillID).getLevel();

        promote("Edge");

        assertEquals(level, pilot.getSkills().getPilotSkill(PilotSkill.EdgeSkillID).getLevel());
    }

    @Test
    void gunneryIsNeverNegative() {
        pilot.setGunnery(0);
        pilot.setPiloting(5);

        promote("gunnery");

        assertEquals(0, pilot.getGunnery());
    }

    @Test
    void pilotInABattleKeepsTheSkills() {
        promote(DODGE);
        SArmy army = mock(SArmy.class);
        doReturn(true).when(army).isUnitInArmy(unit);
        when(hanse.getArmies()).thenReturn(new Vector<>(List.of(army)));
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_FIGHTING);

        demote(DODGE);

        assertTrue(pilot.getSkills().has(PilotSkill.DodgeManeuverSkillID));
    }

    @Test
    void edgeIsBoughtAndSoldInLevels() {
        campaign.set("MaxEdgeChanges", 2);
        promote("Edge");
        assertEquals(1, pilot.getSkills().getPilotSkill(PilotSkill.EdgeSkillID).getLevel());
        promote("Edge");
        assertEquals(2, pilot.getSkills().getPilotSkill(PilotSkill.EdgeSkillID).getLevel());
        promote("Edge");
        assertMessage("cannot raise your pilots Edge any higher");
        assertEquals(1000 - 30 - 60, pilot.getExperience());

        demote("Edge");
        assertEquals(1, pilot.getSkills().getPilotSkill(PilotSkill.EdgeSkillID).getLevel());
        assertEquals(1, pilot.getMegaMekOptions().size());
        demote("Edge");
        assertFalse(pilot.getSkills().has(PilotSkill.EdgeSkillID));
        assertEquals(0, pilot.getMegaMekOptions().size());
    }

    @Test
    void soldAstechNeedsTheOldNumberOfTechniciansAgain() {
        campaign.set("chanceforATforMek", 10);
        int bays = pilot.getBayModifier();
        promote("Astech");
        assertEquals(bays - 1, pilot.getBayModifier());

        promote("Astech");
        assertMessage("already has that skill");

        demote("Astech");
        assertEquals(bays, pilot.getBayModifier());
        assertEquals(1000 - 10 + 5, pilot.getExperience());
    }

    @Test
    void unknownSkillIsRefused() {
        promote("Juggling");
        assertMessage("There is no skill Juggling");
        demote("Juggling");
        assertEquals(1000, pilot.getExperience());
    }

    @Test
    void astechIsSoldLevelByLevel() {
        campaign.set("chanceforATforMek", 10).set("UseAdvanceRepair", true);
        promote("Astech");
        promote("Astech");
        assertEquals(1, pilot.getSkills().getPilotSkill(PilotSkill.AsTechSkillID).getLevel());
        assertEquals(1000 - 10 - 20, pilot.getExperience());

        demote("Astech");
        assertEquals(0, pilot.getSkills().getPilotSkill(PilotSkill.AsTechSkillID).getLevel());
        assertEquals(1000 - 10 - 20 + 10, pilot.getExperience());

        demote("Astech");
        assertFalse(pilot.getSkills().has(PilotSkill.AsTechSkillID));
        assertEquals(1000 - 10 - 20 + 10 + 5, pilot.getExperience());
    }

    @Test
    void trainingCanCostCBills() {
        campaign.set("PilotUpgradesCostCBills", true).set("CBillsPerPilotExp", 2.5);
        pilot.setExperience(0);

        promote("gunnery");
        promote(DODGE);

        assertEquals(3, pilot.getGunnery());
        assertTrue(pilot.getSkills().has(PilotSkill.DodgeManeuverSkillID));
        assertEquals(0, pilot.getExperience());
        verify(hanse).addMoney(-250);
        verify(hanse).addMoney(-50);
    }

    @Test
    void trainingIsRefusedWithoutEnoughCBills() {
        // Hanse has 1000
        campaign.set("PilotUpgradesCostCBills", true).set("CBillsPerPilotExp", 10.01);

        promote("gunnery");

        assertMessage("to train Cara");
        assertEquals(4, pilot.getGunnery());
        assertEquals(1000, pilot.getExperience());
        verify(hanse, never()).addMoney(anyInt());
    }

    @Test
    void trainingWithoutAPriceIsRefused() {
        campaign.set("PilotUpgradesCostCBills", true).set("CBillsPerPilotExp", 0);

        promote("gunnery");

        assertMessage("can not purchase that skill");
        assertEquals(4, pilot.getGunnery());
    }

    @Test
    void soldSkillNeverGivesCBills() {
        campaign.set("PilotUpgradesCostCBills", true);
        promote(DODGE);
        clearInvocations(hanse);

        demote(DODGE);

        assertEquals(1010, pilot.getExperience());
        verify(hanse, never()).addMoney(anyInt());
    }

    @Test
    void giftedPilotsHaveADiscountWithTheDefaultSettings() {
        pilot.getSkills().add(new PilotSkill(PilotSkill.GiftedID, "Gifted", -1));

        promote("gunnery");

        assertEquals(3, pilot.getGunnery());
        assertEquals(1000 - 95, pilot.getExperience());
    }

    @Test
    void trainingCanCostWhatMekHqAsks() {
        campaign.set("UseMekHQSkillCosts", true);

        promote("gunnery");
        assertEquals(1000 - 50, pilot.getExperience());
        promote("piloting");
        assertEquals(1000 - 50 - 40, pilot.getExperience());
        // abilities keep the price of the server
        promote(DODGE);
        assertEquals(1000 - 50 - 40 - 20, pilot.getExperience());
    }
}
