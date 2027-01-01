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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.util.EnumSet;

import megamek.common.equipment.AmmoType;
import megamek.common.equipment.EquipmentType;
import megamek.common.loaders.MekFileParser;
import megamek.common.units.Entity;
import megamek.common.units.Mek;
import mekwars.common.Unit;
import mekwars.server.campaign.RepairShop;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.months.CampaignMonths;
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

        CampaignMonths.endBattle(hanse, true);
        verify(unit, never()).setWaitsUntil(0);

        CampaignMonths.endBattle(hanse, false);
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
}
