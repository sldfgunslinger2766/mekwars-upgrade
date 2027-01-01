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

package mekwars.common.util.unitdamage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

import megamek.common.battleArmor.BattleArmor;
import megamek.common.equipment.EquipmentType;
import megamek.common.equipment.IArmorState;
import megamek.common.loaders.MekFileParser;
import megamek.common.units.Aero;
import megamek.common.units.Dropship;
import megamek.common.units.Entity;
import megamek.common.units.Infantry;
import megamek.common.units.Jumpship;
import megamek.common.units.Mek;
import megamek.common.units.ProtoMek;
import megamek.common.units.Tank;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.ChaosSetting;
import mekwars.common.chaos.RepairRules.Condition;
import mekwars.common.chaos.RepairTime;
import mekwars.common.util.UnitUtils;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the way of the damage of a real unit of each type: into the report, onto a new unit, and through the Repair Shop. */
class RepairOfferTest {
    private static final String MEK = "meks/3039u/Atlas AS7-D.mtf";
    private static final String VEHICLE = "vehicles/3039u/Manticore Heavy Tank.blk";
    private static final String FIGHTER = "fighters/TRO3039u/Sholagar SL-21.blk";
    private static final String DROPSHIP = "dropships/TRO3057R/IS/Union (2708).blk";
    private static final String JUMPSHIP = "jumpships/3057R/IS/Invader Jumpship (2631 LF).blk";
    private static final String WARSHIP = "warship/3057/IS/McKenna Battleship (2652).blk";
    private static final String STATION = "spacestation/TRO 3057R/Olympus Recharge Station (2663).blk";
    private static final String PROTOMEK = "protomeks/3060/Minotaur.blk";
    private static final String BATTLE_ARMOR = "battlearmor/3058Uu/Elemental BA [Laser] (Sqd5).blk";
    private static final String FIELD_GUNS =
          "infantry/Generic/Field Artillery Platoon (Generic) (Motorized Thumper 2200+).blk";

    @BeforeAll
    static void initializeEquipment() {
        EquipmentType.initializeTypes();
    }

    @ParameterizedTest
    @ValueSource(strings = { MEK, VEHICLE, FIGHTER, DROPSHIP, JUMPSHIP, WARSHIP, STATION, PROTOMEK, BATTLE_ARMOR, FIELD_GUNS })
    void anUndamagedUnitNeedsNothing(String file) throws Exception {
        Entity unit = load(file);

        assertEquals("%%-%%-%%-%%-", UnitUtils.unitBattleDamage(unit, false));
        assertFalse(UnitAssessment.isDamaged(unit));
        assertFalse(UnitAssessment.isInoperable(unit));
        assertTrue(offer(unit).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = { MEK, VEHICLE, FIGHTER, DROPSHIP, JUMPSHIP, WARSHIP, STATION, PROTOMEK, BATTLE_ARMOR, FIELD_GUNS })
    void theShopRepairsWhatABattleDid(String file) throws Exception {
        Entity unit = load(file);
        damage(unit);
        String report = UnitUtils.unitBattleDamage(unit, true);

        Entity copy = load(file);
        UnitUtils.applyBattleDamage(copy, report, false);

        assertEquals(report, UnitUtils.unitBattleDamage(copy, true));
        assertEquals(UnitAssessment.assess(unit), UnitAssessment.assess(copy));
        assertTrue(UnitAssessment.isDamaged(copy));
        assertTrue(offer(copy).repair().orElseThrow() > 0);

        UnitRestorer.repairAll(copy);
        UnitRestorer.rearm(copy, ammo -> true);

        // the reports of Meks and vehicles list all ammunition, also of full bins
        assertEquals(UnitUtils.unitBattleDamage(load(file), true), UnitUtils.unitBattleDamage(copy, true));
        assertTrue(offer(copy).isEmpty());
        assertEquals(load(file).getWalkMP(), copy.getWalkMP());
    }

    private void damage(Entity unit) {
        int location = (unit instanceof BattleArmor) ? BattleArmor.LOC_TROOPER_1 : 1;
        if (unit.getOArmor(location) > 1) {
            unit.setArmor(1, location);
        }
        switch (unit) {
            case Mek mek -> {
                mek.setInternal(1, Mek.LOC_LEFT_ARM);
                mek.getCritical(Mek.LOC_HEAD, 0).setDestroyed(true);
            }
            case Tank tank -> {
                tank.setInternal(1, tank.getLocTurret());
                tank.setSensorHits(2);
                tank.setStabiliserHit(Tank.LOC_FRONT);
                tank.lockTurret(tank.getLocTurret());
                tank.addMovementDamage(2);
                tank.applyMovementDamage();
            }
            case Aero aero -> {
                aero.setSI(aero.getOSI() - 1);
                aero.setAvionicsHits(1);
                aero.setGearHit(true);
                aero.setLifeSupport(false);
                aero.setHeatSinks(aero.getOHeatSinks() - 2);
                if (aero instanceof Dropship dropship) {
                    dropship.setDamageDockCollar(true);
                }
                if (aero instanceof Jumpship jumpship) {
                    damageJumpDrive(jumpship);
                }
                if (!aero.getTransportBays().isEmpty()) {
                    aero.getTransportBays().getFirst().destroyDoor();
                }
            }
            case ProtoMek protoMek -> {
                protoMek.setInternal(1, ProtoMek.LOC_TORSO);
                protoMek.setWingHits(1);
            }
            case BattleArmor battleArmor -> battleArmor.setInternal(IArmorState.ARMOR_DESTROYED, 2);
            case Infantry infantry -> infantry.setInternal(infantry.getOInternal(0) - 3, 0);
            default -> throw new IllegalArgumentException(unit.getDisplayName());
        }
        if (!(unit instanceof Infantry)) {
            unit.getWeaponList().getFirst().setDestroyed(true);
        }
        if (!unit.getAmmo().isEmpty()) {
            unit.getAmmo().getFirst().setShotsLeft(1);
        }
    }

    private void damageJumpDrive(Jumpship ship) {
        ship.setKFIntegrity(ship.getOKFIntegrity() - 1);
        ship.setSailIntegrity(ship.getOSailIntegrity() - 1);
        ship.setKFDriveCoilHit(true);
        ship.setLFBatteryHit(true);
        ship.getDockingCollars().getFirst().setDamaged(true);
        if (ship.getTotalGravDeck() > 0) {
            ship.setGravDeckDamageFlag(0, 1);
        }
    }

    @Test
    void largeShipsHaveTheirOwnPrice() throws Exception {
        Entity union = load(DROPSHIP);
        union.setArmor(1, 1);
        assertEquals(OptionalInt.of(360), offer(union).repair());
        assertEquals(OptionalInt.of(3600), offer(union, Map.of("ChaosRepairLargeCraftPercent", "100",
              "ChaosRepairLargeCraftMaximum", "0")).repair());

        Entity mcKenna = load(WARSHIP);
        mcKenna.setArmor(1, 1);
        assertEquals(OptionalInt.of(3000), offer(mcKenna).repair());
    }

    @Test
    void theOperatorChoosesWhichRepairsTakeTime() throws Exception {
        Entity atlas = load(MEK);
        atlas.setArmor(1, Mek.LOC_HEAD);
        assertFalse(offer(atlas).isWaitingAfterRepair());
        assertFalse(offer(atlas, Map.of("ChaosRepairWait", "Damaged")).isWaitingAfterRepair());
        assertTrue(offer(atlas, Map.of("ChaosRepairWait", "Armor")).isWaitingAfterRepair());

        atlas.setInternal(1, Mek.LOC_LEFT_ARM);
        RepairOffer offer = offer(atlas, Map.of("ChaosRepairWait", "Damaged"));
        assertTrue(offer.isWaitingAfterRepair());
        assertFalse(offer.isWaitingAfterArmor());
        assertFalse(offer(atlas, Map.of("ChaosRepairWait", "Destroyed")).isWaitingAfterRepair());
    }

    @Test
    void aHastyRepairIsOnlyForArmor() throws Exception {
        Entity atlas = load(MEK);
        atlas.setArmor(1, Mek.LOC_HEAD);
        RepairOffer armorOnly = RepairOffer.find(atlas, rules(Map.of()), ammo -> true, RepairTime.HASTY).orElseThrow();
        assertEquals(OptionalInt.of(100), armorOnly.repair());
        assertFalse(armorOnly.isWaitingAfterRepair());

        atlas.setInternal(1, Mek.LOC_LEFT_ARM);
        RepairOffer offer = RepairOffer.find(atlas, rules(Map.of()), ammo -> true, RepairTime.HASTY).orElseThrow();
        assertEquals(OptionalInt.empty(), offer.repair());
        assertEquals(OptionalInt.of(100), offer.armor());
        assertFalse(offer.isEmpty());
    }

    @Test
    void duringAPauseTheTimeDecidesWhoWaits() throws Exception {
        Entity atlas = load(MEK);
        atlas.setInternal(1, Mek.LOC_LEFT_ARM);
        ChaosRules rules = rules(Map.of("ChaosRepairWait", "Armor"));

        assertTrue(RepairOffer.find(atlas, rules, ammo -> true, RepairTime.STANDARD).orElseThrow().isWaitingAfterRepair());
        RepairOffer extended = RepairOffer.find(atlas, rules, ammo -> true, RepairTime.EXTENDED).orElseThrow();
        assertFalse(extended.isWaitingAfterRepair());
        assertFalse(extended.isWaitingAfterArmor());
    }

    @Test
    void damagedArmorHasTheLowPriceOfTheRules() throws Exception {
        Entity atlas = load(MEK);
        atlas.setArmor(1, Mek.LOC_HEAD);

        assertEquals(new RepairOffer(OptionalInt.of(100), OptionalInt.empty(), OptionalInt.empty(), false, false),
              offer(atlas));
    }

    @Test
    void armorCanBeRepairedBeforeStructure() throws Exception {
        Entity atlas = load(MEK);
        atlas.setArmor(1, Mek.LOC_HEAD);
        atlas.setArmor(0, Mek.LOC_LEFT_ARM);
        atlas.setInternal(1, Mek.LOC_LEFT_ARM);

        assertEquals(OptionalInt.of(300), offer(atlas).repair());
        assertEquals(OptionalInt.of(100), offer(atlas).armor());
        UnitRestorer.repairArmor(atlas);

        assertEquals(atlas.getOArmor(Mek.LOC_HEAD), atlas.getArmor(Mek.LOC_HEAD));
        assertEquals(0, atlas.getArmor(Mek.LOC_LEFT_ARM));
        assertEquals(OptionalInt.of(300), offer(atlas).repair());
        assertEquals(OptionalInt.empty(), offer(atlas).armor());
    }

    @Test
    void theOperatorCanForbidToRepairOnlyArmor() throws Exception {
        Entity atlas = load(MEK);
        atlas.setArmor(1, Mek.LOC_HEAD);
        atlas.setInternal(1, Mek.LOC_LEFT_ARM);

        assertEquals(OptionalInt.empty(), offer(atlas, Map.of("ChaosRepairArmorFirst", "false")).armor());
    }

    @Test
    void usedAmmunitionIsNoDamage() throws Exception {
        Entity atlas = load(MEK);
        atlas.getAmmo().getFirst().setShotsLeft(0);

        assertFalse(UnitAssessment.isDamaged(atlas));
        assertEquals(OptionalInt.empty(), offer(atlas).repair());
        assertTrue(offer(atlas).rearm().isPresent());
        RepairOffer without = RepairOffer.find(atlas, rules(Map.of()), ammo -> false, null).orElseThrow();
        assertTrue(without.isEmpty());
    }

    @Test
    void aDestroyedBinIsEmptyAfterItsRepair() throws Exception {
        Entity atlas = load(MEK);
        atlas.getAmmo().getFirst().setDestroyed(true);
        for (int slot = 0; slot < atlas.getNumberOfCriticalSlots(atlas.getAmmo().getFirst().getLocation()); slot++) {
            var critical = atlas.getCritical(atlas.getAmmo().getFirst().getLocation(), slot);
            if ((critical != null) && (critical.getMount() == atlas.getAmmo().getFirst())) {
                critical.setDestroyed(true);
            }
        }
        assertEquals(OptionalInt.empty(), offer(atlas).rearm());

        UnitRestorer.repairAll(atlas);

        assertEquals(0, atlas.getAmmo().getFirst().getUsableShotsLeft());
        assertTrue(offer(atlas).rearm().isPresent());
    }

    @Test
    void conditionsFollowTheTypeOfUnit() throws Exception {
        Entity atlas = load(MEK);
        atlas.setInternal(0, Mek.LOC_CENTER_TORSO);
        assertEquals(Condition.DESTROYED, UnitAssessment.assess(atlas).condition());

        Tank tank = (Tank) load(VEHICLE);
        tank.setInternal(0, tank.getLocTurret());
        assertFalse(UnitAssessment.isInoperable(tank));
        tank.setInternal(0, Tank.LOC_REAR);
        assertTrue(UnitAssessment.isInoperable(tank));

        Aero fighter = (Aero) load(FIGHTER);
        fighter.setSI(0);
        assertTrue(UnitAssessment.isInoperable(fighter));

        ProtoMek protoMek = (ProtoMek) load(PROTOMEK);
        protoMek.setInternal(0, ProtoMek.LOC_TORSO);
        assertTrue(UnitAssessment.isInoperable(protoMek));

        Entity squad = load(BATTLE_ARMOR);
        squad.setInternal(IArmorState.ARMOR_DESTROYED, 1);
        squad.setArmor(1, 2);
        assertFalse(UnitAssessment.isInoperable(squad));
        assertEquals(2, UnitAssessment.assess(squad).damagedSuits());
        for (int suit = 1; suit < squad.locations(); suit++) {
            squad.setInternal(IArmorState.ARMOR_DESTROYED, suit);
        }
        assertTrue(UnitAssessment.isInoperable(squad));
    }

    @Test
    void classicRepairsHaveNoOffer() throws Exception {
        assertTrue(RepairOffer.find(load(MEK), rules(Map.of("CampaignSystem", "Classic")), ammo -> true, null).isEmpty());
    }

    private RepairOffer offer(Entity unit) {
        return offer(unit, Map.of());
    }

    private RepairOffer offer(Entity unit, Map<String, String> settings) {
        return RepairOffer.find(unit, rules(settings), ammo -> true, null).orElseThrow();
    }

    private ChaosRules rules(Map<String, String> changes) {
        Map<String, String> settings = new HashMap<>();
        for (ChaosSetting setting : ChaosSetting.values()) {
            settings.put(setting.getKey(), setting.getDefaultValue());
        }
        settings.put("CampaignSystem", "ChaosCampaign");
        settings.putAll(changes);
        return new ChaosRules(settings::get);
    }

    private Entity load(String file) throws Exception {
        return new MekFileParser(new File("data/mekfiles/" + file)).getEntity();
    }
}
