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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

import megamek.common.equipment.AmmoType;
import megamek.common.equipment.EquipmentType;
import megamek.common.loaders.MekFileParser;
import megamek.common.units.Entity;
import megamek.common.units.Mek;
import mekwars.common.Unit;
import mekwars.common.chaos.ContractTerms;
import mekwars.common.chaos.ContractType;
import mekwars.common.chaos.RepairTime;
import mekwars.server.campaign.RepairShop;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.chaos.PlayerPoints;
import mekwars.server.campaign.contracts.PlayerContract;
import mekwars.server.campaign.months.CampaignMonths;
import mekwars.server.campaign.months.PlayerMonth;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests what players can order in the Repair Shop. Armor of the Atlas costs 100 SP, and components 200 more. */
class RepairShopCommandTest extends CommandTestBase {
    private static final Path ATLAS = Path.of(System.getProperty("mekwars.unitFiles"),
          "meks/3039u/Atlas AS7-D.mtf");

    private final RepairShopCommand command = new RepairShopCommand();
    private SUnit unit;
    private Entity atlas;

    @BeforeAll
    static void initializeEquipment() {
        EquipmentType.initializeTypes();
    }

    @BeforeEach
    void damageAnAtlas() throws Exception {
        campaign.set("CampaignSystem", "ChaosCampaign");
        atlas = new MekFileParser(ATLAS.toFile()).getEntity();
        atlas.setArmor(1, Mek.LOC_HEAD);
        unit = giveUnit(hanse);
        when(unit.getEntity()).thenReturn(atlas);
        when(unit.toClientText()).thenReturn("text");
        when(hanse.getSupportPoints()).thenReturn(500);
        when(davion.getBannedAmmo()).thenReturn(EnumSet.noneOf(AmmoType.Munitions.class));
        doReturn(EnumSet.noneOf(AmmoType.Munitions.class)).when(campaign.main()).getServerBannedAmmo();
        doReturn(0.0).when(campaign.main()).getAmmoCost(anyString());
    }

    @Test
    void thePriceMustBeConfirmed() {
        send(command, "repair#5", hanse);

        assertMessage("repairshop#repair#5#100");
        assertEquals(1, atlas.getArmor(Mek.LOC_HEAD));
        verify(hanse, never()).addSupportPoints(anyInt());
    }

    @Test
    void repairsForTheConfirmedPrice() {
        send(command, "repair#5#100", hanse);

        assertEquals(9, atlas.getArmor(Mek.LOC_HEAD));
        verify(hanse).addSupportPoints(-100);
        verify(hanse).checkAndUpdateArmies(unit);
        assertMessage("PL|UU|5|text");
    }

    /** Signs a contract whose employer pays for a part of the repairs. Mercenaries pay 50 SP for the armor. */
    private AtomicReference<PlayerContract> sign(int supportPercent, Integer... damagedUnits) {
        campaign.set("CampaignSystem", "ChaosCampaignMercenaries").set("UseCampaignMonths", true)
              .set("UseContracts", true);
        ContractTerms terms = new ContractTerms(ContractType.RAID, 1, 500, 500, 0, 500, 250, 750, supportPercent, 50);
        AtomicReference<PlayerContract> contract =
              new AtomicReference<>(PlayerContract.sign(1, terms, List.of(1, 1), List.of(damagedUnits)));
        when(hanse.getPlayerMonth()).thenReturn(new PlayerMonth());
        when(hanse.getContract()).thenAnswer(call -> Optional.of(contract.get()));
        doAnswer(call -> {
            UnaryOperator<PlayerContract> change = call.getArgument(0);
            contract.updateAndGet(change);
            return null;
        }).when(hanse).changeContract(any());
        return contract;
    }

    @Test
    void theEmployerPaysFromTheFirstMonthOn() {
        AtomicReference<PlayerContract> contract = sign(100);
        send(command, "repair#5", hanse);
        assertMessage("repairshop#repair#5#50");

        contract.updateAndGet(PlayerContract::withNextMonth);
        send(command, "repair#5", hanse);
        assertMessage("repairshop#repair#5#0");
        send(command, "repair#5#0", hanse);

        assertEquals(9, atlas.getArmor(Mek.LOC_HEAD));
        verify(hanse, never()).addSupportPoints(anyInt());
    }

    @Test
    void theEmployerCanPayOnlyAPart() {
        sign(75).updateAndGet(PlayerContract::withNextMonth);

        send(command, "repair#5#100", hanse);

        verify(hanse).addSupportPoints(-13);
    }

    @Test
    void oldDamageIsPaidByThePlayerUntilItIsRepaired() {
        AtomicReference<PlayerContract> contract = sign(100, UNIT);
        contract.updateAndGet(PlayerContract::withNextMonth);
        atlas.setInternal(1, Mek.LOC_LEFT_ARM);

        send(command, "armor#5#100", hanse);
        verify(hanse).addSupportPoints(-50);
        assertFalse(contract.get().isCovered(UNIT));
        send(command, "repair#5#500", hanse);
        assertTrue(contract.get().isCovered(UNIT));

        atlas.setArmor(1, Mek.LOC_HEAD);
        send(command, "repair#5", hanse);
        assertMessage("repairshop#repair#5#0");
    }

    @Test
    void repairsInDebtCanBeForbidden() {
        campaign.set("ChaosDebtRepairs", false);
        when(hanse.getWarchestPoints()).thenReturn(-100);

        send(command, "repair#5#100", hanse);

        assertEquals(1, atlas.getArmor(Mek.LOC_HEAD));
        assertMessage("after you have sat out");
    }

    @Test
    void aHigherPriceIsAskedAgain() {
        atlas.setInternal(1, Mek.LOC_LEFT_ARM);

        send(command, "repair#5#100", hanse);

        assertMessage("repairshop#repair#5#300");
        assertEquals(1, atlas.getArmor(Mek.LOC_HEAD));
    }

    @Test
    void repairsOnlyTheArmor() {
        atlas.setInternal(1, Mek.LOC_LEFT_ARM);

        send(command, "armor#5#100", hanse);

        assertEquals(9, atlas.getArmor(Mek.LOC_HEAD));
        assertEquals(1, atlas.getInternal(Mek.LOC_LEFT_ARM));
        verify(hanse).addSupportPoints(-100);
    }

    @Test
    void theOldReloadSellsAmmunitionForSupportPoints() {
        atlas.getAmmo().getFirst().setShotsLeft(0);

        send(new ReloadAllAmmoCommand(), "5", hanse);

        assertMessage("repairshop#rearm#5#");
        assertEquals(0, atlas.getAmmo().getFirst().getUsableShotsLeft());

        send(command, "rearm#5#1000", hanse);

        assertTrue(atlas.getAmmo().getFirst().getUsableShotsLeft() > 0);
    }

    @Test
    void refusesWhatIsNotPossible() {
        when(hanse.getSupportPoints()).thenReturn(99);
        send(command, "repair#5#100", hanse);
        assertMessage("99");
        when(hanse.getSupportPoints()).thenReturn(500);

        when(unit.getStatus()).thenReturn(Unit.STATUS_FOR_SALE);
        send(command, "repair#5#100", hanse);
        assertMessage("is for sale");
        when(unit.getStatus()).thenReturn(Unit.STATUS_OK);

        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        when(hanse.getAmountOfTimesUnitExistsInArmies(UNIT)).thenReturn(1);
        send(command, "repair#5#100", hanse);
        assertMessage("active army");

        send(command, "polish#5", hanse);
        assertMessage("Improper format");
        assertEquals(1, atlas.getArmor(Mek.LOC_HEAD));
        verify(hanse, never()).addSupportPoints(anyInt());
    }

    @Test
    void theShopReplacesTheRepairsOfTechnicians() {
        campaign.set("UseAdvanceRepair", true);
        assertTrue(campaign.main().isUsingRepairShop());
        assertTrue(campaign.main().isKeepingDamage());
        assertFalse(campaign.main().isUsingAdvanceRepair());

        campaign.set("UseAdvanceRepair", false).set("CampaignSystem", "Classic");
        assertFalse(campaign.main().isKeepingDamage());
        send(command, "repair#5#100", hanse);
        assertMessage("no Repair Shop");
    }

    @Test
    void aRepairedUnitMissesTheNextBattle() {
        campaign.set("ChaosRepairWait", "Damaged").set("ChaosRepairWaitHours", "0");
        atlas.setInternal(1, Mek.LOC_LEFT_ARM);
        when(unit.getWaitsUntil()).thenReturn(Long.MAX_VALUE);

        send(command, "repair#5", hanse);
        assertMessage("would miss your next battle");
        verify(unit, never()).setWaitsUntil(anyLong());

        send(command, "repair#5#300", hanse);
        verify(unit).setWaitsUntil(Long.MAX_VALUE);

        when(unit.isWaiting()).thenReturn(true);
        RepairShop.endExpiredWaits(hanse);
        verify(unit, never()).setWaitsUntil(0);

        CampaignMonths.endBattle(hanse, true, CampaignMonths.rollRepairTime());
        verify(unit, never()).setWaitsUntil(0);

        CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime());
        verify(unit).setWaitsUntil(0);
    }

    @Test
    void theWaitEndsByItselfAfterTheHoursOfTheOperator() {
        campaign.set("ChaosNewUnitsWait", "true").set("ChaosRepairWaitHours", "2");
        SUnit bought = new SUnit();

        RepairShop.receivePurchase(bought);

        long hours = Math.round((bought.getWaitsUntil() - System.currentTimeMillis()) / 3_600_000.0);
        assertEquals(2, hours);
        assertTrue(bought.isWaiting());
        bought.setWaitsUntil(System.currentTimeMillis() - 1);
        assertFalse(bought.isWaiting());
    }

    private PlayerMonth useMonths(int firstDie, int secondDie) {
        campaign.set("UseCampaignMonths", true).set("BattlesPerMonth", 2).set("RepairTimeRoll", true);
        doReturn(firstDie - 1, secondDie - 1).when(campaign.main()).getRandomNumber(6);
        PlayerMonth month = new PlayerMonth();
        month.load("cm:3:false:false:0:1:0:2:0");
        when(hanse.getPlayerMonth()).thenReturn(month);
        when(hanse.getPoints()).thenReturn(new PlayerPoints());
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime());
        return month;
    }

    private boolean isRefused(String... arguments) {
        return CampaignMonths.getRefusal("REPAIRSHOP", List.of(arguments), hanse.getName()).isPresent();
    }

    @Test
    void aHastyPauseOnlyAllowsArmorAndAmmunition() {
        PlayerMonth month = useMonths(1, 1);
        assertEquals(RepairTime.HASTY, month.getRepairTime());
        assertMessage("2, hasty. Until then you can only rearm");

        assertFalse(isRefused("repair", "5", "100"));
        atlas.setInternal(1, Mek.LOC_LEFT_ARM);
        assertTrue(isRefused("repair", "5", "300"));
        assertFalse(isRefused("armor", "5", "100"));
        assertFalse(isRefused("rearm", "5", "100"));
    }

    @Test
    void theRollDecidesWhoMissesTheNextBattle() {
        useMonths(3, 4);
        atlas.setInternal(1, Mek.LOC_LEFT_ARM);
        assertFalse(isRefused("repair", "5", "300"));
        send(command, "repair#5#300", hanse);
        verify(unit).setWaitsUntil(anyLong());
        assertMessage("7, standard");
    }

    @Test
    void withExtendedTimeADamagedUnitIsReady() {
        useMonths(5, 5);
        atlas.setInternal(1, Mek.LOC_LEFT_ARM);
        send(command, "repair#5#300", hanse);
        verify(hanse).addSupportPoints(-300);
        verify(unit, never()).setWaitsUntil(anyLong());
    }

    @Test
    void theEndOfTheMonthEndsTheWaitUnlessTheOperatorWantsIt() {
        when(unit.getWaitsUntil()).thenReturn(Long.MAX_VALUE);
        useMonths(3, 4);
        clearInvocations(unit);
        campaign.set("ChaosRepairWait", "Damaged");
        CampaignMonths.endEarly(hanse);
        verify(unit, never()).setWaitsUntil(0);

        useMonths(3, 4);
        clearInvocations(unit);
        campaign.set("ChaosRepairWait", "None");
        CampaignMonths.endEarly(hanse);
        verify(unit).setWaitsUntil(0);
    }

    @Test
    void theRollIsSavedAndEndsWithThePause() {
        PlayerMonth month = useMonths(6, 6);
        PlayerMonth loaded = new PlayerMonth();
        loaded.load(month.toSaveText());
        assertEquals(RepairTime.FULL, loaded.getRepairTime());

        loaded.load("cm:3:false:false:0:1:0:1:1");
        assertTrue(loaded.isPause());
        assertEquals(RepairTime.STANDARD, loaded.getRepairTime());

        CampaignMonths.endEarly(hanse);
        assertEquals(RepairTime.STANDARD, month.getRepairTime());
    }

    @Test
    void nobodyRollsWithoutTheSettingMonthsOrShop() {
        campaign.set("UseCampaignMonths", true).set("RepairTimeRoll", false);
        assertEquals(new CampaignMonths.RepairTimeRoll(0, RepairTime.STANDARD), CampaignMonths.rollRepairTime());
        campaign.set("RepairTimeRoll", true).set("UseCampaignMonths", false);
        assertEquals(0, CampaignMonths.rollRepairTime().dice());
        campaign.set("UseCampaignMonths", true).set("CampaignSystem", "Classic");
        assertEquals(0, CampaignMonths.rollRepairTime().dice());
    }
}
