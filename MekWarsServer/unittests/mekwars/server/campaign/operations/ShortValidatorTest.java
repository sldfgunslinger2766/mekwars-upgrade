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

import static mekwars.server.campaign.operations.ShortValidator.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.TreeMap;
import java.util.stream.Stream;

import megamek.common.battleArmor.BattleArmor;
import megamek.common.units.Aero;
import megamek.common.units.AeroSpaceFighter;
import megamek.common.units.BipedMek;
import megamek.common.units.Entity;
import mekwars.common.Influences;
import mekwars.common.Unit;
import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import mekwars.common.flags.PlayerFlags;
import mekwars.common.util.Position;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.chaos.PlayerPoints;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Tests who may attack and defend. Most limits exist for both sides: in the names of the settings, {@code @} stands for
 * "Attacker" or "Defender", and {@code %} for "Attack" or "Defend".
 */
class ShortValidatorTest {
    private static final int HOUSE_ID = 1;

    private TestCampaign campaign;
    private ShortValidator validator;
    private SHouse house;
    private SPlayer player;

    @BeforeEach
    void createPlayer() {
        campaign = new TestCampaign();
        validator = new ShortValidator(campaign.operations());
        house = mock(SHouse.class);
        when(house.getId()).thenReturn(HOUSE_ID);
        when(house.getName()).thenReturn("Davion");
        when(house.isConquerable()).thenReturn(true);
        player = campaign.mockPlayer("Hanse", house);
        when(player.getRating()).thenReturn(1600.0);
        when(player.getExperience()).thenReturn(100);
        when(player.getMoney()).thenReturn(50);
        when(player.getInfluence()).thenReturn(20);
        when(player.getReward()).thenReturn(10);
        when(player.getFlags()).thenReturn(mock(PlayerFlags.class));
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    /** A Mek of 50 tons with BV 1000, a pilot 4/5 and speed 5/0 may do anything by default. */
    @Test
    void defaultOperationAllowsOneMek() {
        assertEquals(List.of(), attack("", "mek"));
        assertEquals(List.of(), defend("", "mek"));
    }

    static Stream<Arguments> armyLimits() {
        return Stream.of(
              arguments("Max@BV=999", "mek", SFAIL_ATTACK_MAXBV, SFAIL_DEFEND_MAXBV),
              arguments("Min@BV=1001", "mek", SFAIL_ATTACK_MINBV, SFAIL_DEFEND_MINBV),
              arguments("Max@Meks=1", "mek mek", SFAIL_ATTACK_MAXMEKS, SFAIL_DEFEND_MAXMEKS),
              arguments("Min@Meks=2", "mek", SFAIL_ATTACK_MINMEKS, SFAIL_DEFEND_MINMEKS),
              arguments("Max@Vehicles=0", "mek vehicle", SFAIL_ATTACK_MAXVEHICLES, SFAIL_DEFEND_MAXVEHICLES),
              arguments("Min@Vehicles=1", "mek", SFAIL_ATTACK_MINVEHICLES, SFAIL_DEFEND_MINVEHICLES),
              arguments("@AllowedAeros=true", "mek aero", SFAIL_ATTACK_MAX_AERO, SFAIL_DEFEND_MAX_AERO),
              arguments("Min@Aero=1", "mek", SFAIL_ATTACK_MIN_AERO, SFAIL_DEFEND_MIN_AERO),
              arguments("Max@Infantry=0", "mek infantry", SFAIL_ATTACK_MAXINFANTRY, SFAIL_DEFEND_MAXINFANTRY),
              arguments("Max@Infantry=1", "mek infantry armor", SFAIL_ATTACK_MAXINFANTRY, SFAIL_DEFEND_MAXINFANTRY),
              arguments("Min@Infantry=1", "mek", SFAIL_ATTACK_MININFANTRY, SFAIL_DEFEND_MININFANTRY),
              arguments("Max@NonInfantry=1", "mek vehicle", SFAIL_ATTACK_MAXNONINFANTRY, SFAIL_DEFEND_MAXNONINFANTRY),
              arguments("Min@NonInfantry=2", "mek infantry", SFAIL_ATTACK_MINNONINFANTRY,
                    SFAIL_DEFEND_MINNONINFANTRY),
              arguments("Min@SupportUnits=1", "mek", SFAIL_ATTACK_TOO_FEW_SUPPORT_UNITS,
                    SFAIL_DEFEND_TOO_FEW_SUPPORT_UNITS),
              arguments("Max@SupportUnits=1", "mek support support", SFAIL_ATTACK_TOO_MANY_SUPPORT_UNITS,
                    SFAIL_DEFEND_TOO_MANY_SUPPORT_UNITS),
              arguments("Min@NonSupportUnits=2", "mek support", SFAIL_ATTACK_TOO_FEW_NONSUPPORT_UNITS,
                    SFAIL_DEFEND_TOO_FEW_NONSUPPORT_UNITS));
    }

    static Stream<Arguments> unitLimits() {
        return Stream.of(
              arguments("Min@Walk=6;Min@Jump=1", "mek", SFAIL_ATTACK_MINSPEED, SFAIL_DEFEND_MINSPEED),
              arguments("Max@Jump=4", "jumper", SFAIL_ATTACK_MAXJUMP, SFAIL_DEFEND_MAXJUMP),
              arguments("Max@UnitTonnage=49", "mek", SFAIL_ATTACK_MAXUNITTON, SFAIL_DEFEND_MAXUNITTON),
              arguments("Min@UnitTonnage=51", "mek", SFAIL_ATTACK_MINUNITTON, SFAIL_DEFEND_MINUNITTON),
              arguments("MaxTotal@Tonnage=99", "mek mek", SFAIL_ATTACK_MAXARMYTON, SFAIL_DEFEND_MAXARMYTON),
              arguments("MinTotal@Tonnage=101", "mek mek", SFAIL_ATTACK_MINARMYTON, SFAIL_DEFEND_MINARMYTON),
              arguments("Max@UnitBV=999", "mek", SFAIL_ATTACK_MAXUNITBV, SFAIL_DEFEND_MAXUNITBV),
              arguments("Min@UnitBV=1001", "mek", SFAIL_ATTACK_MINUNITBV, SFAIL_DEFEND_MINUNITBV),
              arguments("Max@UnitBVSpread=499", "mek weak", SFAIL_ATTACK_MAXSPREAD, SFAIL_DEFEND_MAXSPREAD),
              arguments("Min@UnitBVSpread=501", "mek weak", SFAIL_ATTACK_MINSPREAD, SFAIL_DEFEND_MINSPREAD),
              arguments("@AllowedMeks=false", "mek", SFAIL_ATTACK_NOMEKS, SFAIL_DEFEND_NOMEKS),
              arguments("@AllowedVehs=false", "mek vehicle", SFAIL_ATTACK_NOVEHS, SFAIL_DEFEND_NOVEHS),
              arguments("Max@Aero=1", "mek aero", SFAIL_ATTACK_NOAEROS, SFAIL_DEFEND_NOAEROS),
              arguments("@AllowedInf=false;@PoweredInfAllowed=true", "mek infantry", SFAIL_ATTACK_NONORMINF,
                    SFAIL_DEFEND_NONORMINF),
              arguments("@AllowedInf=false;@StandardInfAllowed=true", "mek armor", SFAIL_ATTACK_NOPOWERINF,
                    SFAIL_DEFEND_NOPOWERINF),
              arguments("@OmniMeksOnly=true", "omni mek", SFAIL_ATTACK_OMNIONLY, SFAIL_DEFEND_OMNIONLY),
              arguments("UseUnitCommander=true", "mek", SFAIL_COMMON_NOT_ENOUGH_COMMANDERS,
                    SFAIL_COMMON_NOT_ENOUGH_COMMANDERS),
              arguments("ProtosMustbeGrouped=true", "mek proto", SFAIL_COMMON_PROTOGROUPS, SFAIL_COMMON_PROTOGROUPS),
              arguments("Highest@Piloting=4", "mek", SFAIL_ATTACK_GREEN_PILOTS, SFAIL_DEFEND_GREEN_PILOTS),
              arguments("Lowest@Piloting=6", "mek", SFAIL_ATTACK_ELITE_PILOTS, SFAIL_DEFEND_ELITE_PILOTS),
              arguments("Highest@Gunnery=3", "mek", SFAIL_ATTACK_GREEN_PILOTS, SFAIL_DEFEND_GREEN_PILOTS),
              arguments("Lowest@Gunnery=5", "mek", SFAIL_ATTACK_ELITE_PILOTS, SFAIL_DEFEND_ELITE_PILOTS),
              arguments("Highest@PilotSkillTotal=8", "mek", SFAIL_ATTACK_GREEN_PILOTS, SFAIL_DEFEND_GREEN_PILOTS),
              arguments("Lowest@PilotSkillTotal=10", "mek", SFAIL_ATTACK_ELITE_PILOTS, SFAIL_DEFEND_ELITE_PILOTS),
              arguments("@AverageArmySkillMax=8.5", "mek mek", SFAIL_ATTACK_SKILLSUM_TOOHIGH,
                    SFAIL_DEFEND_SKILLSUM_TOOHIGH),
              arguments("@AverageArmySkillMin=9.5", "mek mek", SFAIL_ATTACK_SKILLSUM_TOOLOW,
                    SFAIL_DEFEND_SKILLSUM_TOOLOW),
              arguments("UseClanEquipmentRatios=true;@MinClanEquipmentPercent=50", "mek",
                    SFAIL_ATTACK_TECHBASE_TOO_LITTLE_CLAN, SFAIL_DEFEND_TECHBASE_TOO_LITTLE_CLAN));
    }

    static Stream<Arguments> playerLimits() {
        return Stream.of(
              arguments("Max@Rating=1599", "mek", SFAIL_ATTACK_MAXRATING, SFAIL_DEFEND_MAXRATING),
              arguments("Min@Rating=1601", "mek", SFAIL_ATTACK_MINRATING, SFAIL_DEFEND_MINRATING),
              arguments("Max@XP=99", "mek", SFAIL_ATTACK_MAXXP, SFAIL_DEFEND_MAXXP),
              arguments("Min@XP=101", "mek", SFAIL_ATTACK_MINXP, SFAIL_DEFEND_MINXP),
              arguments("@CostMoney=51", "mek", SFAIL_ATTACK_MONEY, SFAIL_DEFEND_MONEY),
              arguments("@CostInfluence=21", "mek", SFAIL_ATTACK_INFLUENCE, SFAIL_DEFEND_INFLUENCE),
              arguments("@CostReward=11", "mek", SFAIL_ATTACK_REWARD, SFAIL_DEFEND_REWARD),
              arguments("Legal%Factions=Liao$Kurita", "mek", SFAIL_ATTACK_FACTION, SFAIL_DEFEND_FACTION),
              arguments("Illegal%Factions=Liao$Davion", "mek", SFAIL_ATTACK_FACTION, SFAIL_DEFEND_FACTION),
              arguments("MinSubFactionAccessLevel=1", "mek", SFAIL_COMMON_INSUFFICENT_SUBFACTION_ACCESS_LEVEL,
                    SFAIL_COMMON_INSUFFICENT_SUBFACTION_ACCESS_LEVEL));
    }

    @ParameterizedTest(name = "{0} [{1}]")
    @MethodSource({ "armyLimits", "unitLimits", "playerLimits" })
    void bothSidesHaveLimits(String settings, String units, int attackFailure, int defenseFailure) {
        assertEquals(List.of(attackFailure), attack(settings, units), "attacker");
        assertEquals(List.of(defenseFailure), defend(settings, units), "defender");
    }

    @ParameterizedTest(name = "{0} [{1}]")
    @MethodSource("exactLimits")
    void valueOfTheLimitIsAllowed(String settings, String units) {
        assertEquals(List.of(), attack(settings, units), "attacker");
        assertEquals(List.of(), defend(settings, units), "defender");
    }

    static Stream<Arguments> exactLimits() {
        return Stream.of(
              arguments("Max@BV=1000;Min@BV=1000", "mek"),
              arguments("Max@Meks=1;Min@Meks=1", "mek"),
              arguments("Max@UnitTonnage=50;Min@UnitTonnage=50", "mek"),
              arguments("Max@UnitBVSpread=500;Min@UnitBVSpread=500", "mek weak"),
              arguments("Max@Rating=1600;Min@Rating=1600;Max@XP=100;Min@XP=100", "mek"),
              arguments("@CostMoney=50;@CostInfluence=20;@CostReward=10", "mek"),
              arguments("Legal%Factions=Liao$Davion;Illegal%Factions=Liao", "mek"),
              arguments("@OmniMeksOnly=true", "omni vehicle"),
              arguments("ProtosMustbeGrouped=true", "mek proto proto proto proto proto"),
              // enough speed of one kind is sufficient
              arguments("Min@Walk=6;Min@Jump=5", "jumper"),
              // the limits for tonnage do not apply to infantry
              arguments("Min@UnitTonnage=20", "mek infantry"),
              arguments("CountInfForSpread=false;Max@UnitBVSpread=0;Highest@Gunnery=4", "mek infantry"));
    }

    @Test
    void operationWithSuppliedArmiesDoesNotCheckThePlayersArmy() {
        assertEquals(List.of(), attack("MULArmiesOnly=true;Min@BV=5000;@AllowedMeks=false", "mek"));
        assertEquals(List.of(), defend("MULArmiesOnly=true;Min@BV=5000;@AllowedMeks=false", "mek"));
    }

    @Test
    void vacantUnitDoesNotCountForPilotSkills() {
        SArmy army = army("mek mek");
        when(((SUnit) army.getUnits().getFirst()).hasVacantPilot()).thenReturn(true);
        SPilot unusable = pilot(99, 99);
        when(((SUnit) army.getUnits().getFirst()).getPilot()).thenReturn(unusable);

        assertTrue(validator.isValidDefender(army, operation("Defender", "Defend", "HighestDefenderGunnery=4")));
    }

    @Test
    void unitsWithoutACrewCannotFight() {
        campaign.set("CampaignSystem", "ChaosCampaign");
        SArmy army = army("mek mek");
        when(((SUnit) army.getUnits().getFirst()).hasVacantPilot()).thenReturn(true);
        ArrayList<Integer> failures = new ArrayList<>();
        ShortValidator.checkReadiness(failures, army, operation("Defender", "Defend", ""));
        assertTrue(failures.contains(ShortValidator.SFAIL_COMMON_NO_CREW));

        failures.clear();
        campaign.set("CampaignSystem", "Classic");
        ShortValidator.checkReadiness(failures, army, operation("Defender", "Defend", ""));
        assertFalse(failures.contains(ShortValidator.SFAIL_COMMON_NO_CREW));
    }

    @Test
    void newPlayersNeedPermission() {
        when(house.isNewbieHouse()).thenReturn(true);

        assertEquals(List.of(SFAIL_ATTACK_SOLCANTATT), attack("", "mek"));
        assertEquals(List.of(SFAIL_DEFEND_SOLCANTDEF), defend("", "mek"));
        assertEquals(List.of(), attack("AllowSOLToUse=true", "mek"));
        assertEquals(List.of(), defend("AllowAgainstSOL=true", "mek"));
    }

    @Test
    void operationCanExcludeFactionsWithoutConquest() {
        when(house.isConquerable()).thenReturn(false);

        assertEquals(List.of(), attack("", "mek"));
        assertEquals(List.of(), defend("", "mek"));
        assertEquals(List.of(SFAIL_ATTACK_NON_CONQ_A), attack("AllowNonConqToUse=false", "mek"));
        assertEquals(List.of(SFAIL_DEFEND_NON_CONQ_D), defend("AllowAgainstNonConq=false", "mek"));
    }

    @Test
    void defenderNeedsAndMustNotHaveFlags() {
        when(player.getFlags().getFlagStatus("Veteran")).thenReturn(true);

        assertEquals(List.of(), defend("DefenderFlags=Veteran#true$Banned#false", "mek"));
        assertEquals(List.of(SFAIL_DEFEND_MISSING_REQUIRED_FLAG, SFAIL_DEFEND_HAS_BANNED_FLAG),
              defend("DefenderFlags=Banned#true$Veteran#false", "mek"));
    }

    @Test
    void defenderNeedsPartOfThePlanet() {
        SPlanet planet = planet(10);
        Operation operation = operation("Defender", "Defend", "MinPlanetOwnership=20");
        assertEquals(List.of(SFAIL_DEFEND_NOTPLANDEF),
              validator.validateShortDefender(player, army("mek"), operation, planet));

        operation = operation("Defender", "Defend", "MinPlanetOwnership=20;MinPlanetOwnershipIgnoredByDefender=true");
        assertEquals(List.of(), validator.validateShortDefender(player, army("mek"), operation, planet));
        assertEquals(List.of(SFAIL_DEFEND_NOTPLANDEF),
              validator.validateShortDefender(player, army("mek"), operation, planet(0)));
    }

    @Test
    void planetWithoutConquestIsNoTargetOfConquest() {
        SPlanet planet = planet(100);
        when(planet.isConquerable()).thenReturn(false);

        assertEquals(List.of(SFAIL_DEFEND_NON_CONQ_PLANET), validator.validateShortDefender(player, army("mek"),
              operation("Defender", "Defend", "AttackerBaseConquestAmount=5"), planet));
        assertEquals(List.of(), validator.validateShortDefender(player, army("mek"),
              operation("Defender", "Defend", "AttackerBaseConquestAmount=0"), planet));
    }

    @Test
    void attackerNeedsAWorldInRange() {
        SPlanet target = planet(0);
        SPlanet base = planet(100);
        when(base.getPosition()).thenReturn(new Position(30, 0));
        when(campaign.main().getData()).thenReturn(mock(mekwars.common.CampaignData.class));
        when(campaign.main().getData().getAllPlanets()).thenReturn(List.of(target, base));

        assertEquals(List.of(), range("OperationRange=30", target));
        assertEquals(List.of(SFAIL_ATTACK_OUTOFRANGE), range("OperationRange=29", target));

        SPlanet contested = planet(49);
        when(contested.getPosition()).thenReturn(new Position(30, 0));
        when(campaign.main().getData().getAllPlanets()).thenReturn(List.of(target, contested));
        assertEquals(List.of(SFAIL_ATTACK_OUTOFRANGE), range("OperationRange=30", target));
        assertEquals(List.of(), range("OperationRange=30;PercentageToAttackOffWorld=49", target));
    }

    @Test
    void attackerCanFightOnAWorldWithEnoughInfluence() {
        assertEquals(List.of(), range("PercentageToAttackOnWorld=50", planet(50)));
        assertEquals(List.of(SFAIL_ATTACK_OUTOFRANGE), range("PercentageToAttackOnWorld=50", planet(49)));
        assertEquals(List.of(SFAIL_ATTACK_MINOWNERSHIP), range("MinPlanetOwnership=61", planet(60)));
        assertEquals(List.of(SFAIL_ATTACK_MAXOWNERSHIP), range("MaxPlanetOwnership=59", planet(60)));
    }

    @Test
    void connectorSystemIsNeverATarget() {
        SPlanet planet = planet(100);
        when(planet.isConnector()).thenReturn(true);

        assertEquals(List.of(SFAIL_ATTACK_CONNECTOR), range("", planet));
    }

    @Test
    void newSinglePlayerFactionCannotBeAttacked() {
        SHouse owner = mock(SHouse.class);
        when(owner.isSinglePlayerFaction()).thenReturn(true);
        when(owner.getProtectedUntil()).thenReturn(System.currentTimeMillis() + 60_000);
        SPlanet planet = planet(100);
        when(planet.checkOwner()).thenReturn(owner);

        assertEquals(List.of(SFAIL_ATTACK_PROTECTED), range("", planet));

        when(owner.getProtectedUntil()).thenReturn(System.currentTimeMillis() - 1);
        assertEquals(List.of(), range("", planet));
    }

    @Test
    void operationCanChooseItsPlanets() {
        SPlanet plain = planet(100);
        SPlanet special = planet(100);
        when(special.getFactoryCount()).thenReturn(2);
        when(special.isHomeWorld()).thenReturn(true);
        special.getPlanetFlags().put("ICE", "Ice world");

        assertEquals(List.of(SFAIL_ATTACK_NEEDSFAC), range("OnlyAgainstFactoryWorlds=true", plain));
        assertEquals(List.of(), range("OnlyAgainstFactoryWorlds=true", special));
        assertEquals(List.of(SFAIL_ATTACK_HASFAC), range("OnlyAgainstNonFactoryWorlds=true", special));
        assertEquals(List.of(SFAIL_ATTACK_NEEDSHOME), range("OnlyAgainstHomeWorlds=true", plain));
        assertEquals(List.of(), range("OnlyAgainstHomeWorlds=true", special));
        assertEquals(List.of(SFAIL_ATTACK_HASHOME), range("OnlyAgainstNonHomeWorlds=true", special));
        assertEquals(List.of(SFAIL_ATTACK_OPFLAGS), range("AllowPlanetFlags=ICE^", plain));
        assertEquals(List.of(), range("AllowPlanetFlags=ICE^", special));
        assertEquals(List.of(SFAIL_ATTACK_OPFLAGS), range("DisallowPlanetFlags=ICE^", special));
    }

    @Test
    void operationCanDependOnTheStatusOfThePlayer() {
        when(player.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        assertEquals(List.of(SFAIL_ATTACK_AFRONLY), range("OnlyAllowedFromReserve=true", planet(100)));
        assertEquals(List.of(), range("OnlyAllowedFromActive=true", planet(100)));

        when(player.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        assertEquals(List.of(), range("OnlyAllowedFromReserve=true", planet(100)));
        assertEquals(List.of(SFAIL_ATTACK_ACTIVEONLY), range("OnlyAllowedFromActive=true", planet(100)));

        when(campaign.operations().playerHasActiveChickenThread(player)).thenReturn(true);
        assertEquals(List.of(), range("", planet(100)));
        assertEquals(List.of(SFAIL_ATTACK_NOCOUNTERS), range("ForbidCounterAttacks=true", planet(100)));
    }

    @Test
    void playerLearnsWhichAttacksAnArmyGainsAndLoses() {
        when(player.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        SArmy army = army("mek");
        TreeMap<String, Operation> operations = new TreeMap<>();
        for (String name : List.of("Assault", "Raid", "Scout")) {
            operations.put(name, new Operation(name, new DefaultOperation(), new Properties()));
        }

        validator.checkOperations(army, true, operations);
        assertEquals(List.of("Hanse: PL|UOE|7*a*Assault*a*Raid*a*Scout*",
              "Hanse: AM:Army #7 gained access to the following attacks: Assault, Raid and Scout."),
              campaign.messages());

        campaign.messages().clear();
        validator.checkOperations(army, true, operations);
        assertEquals(List.of(), campaign.messages(), "nothing has changed");

        Properties heavy = new Properties();
        heavy.setProperty("MinAttackerBV", "5000");
        operations.put("Raid", new Operation("Raid", new DefaultOperation(), heavy));
        validator.checkOperations(army, true, operations);
        assertEquals(List.of("Hanse: PL|UOE|7*r*Raid*", "Hanse: AM:Army #7 lost access to an attack: Raid."),
              campaign.messages());
        assertFalse(army.getLegalOperations().containsKey("Raid"));
    }

    @Test
    void playerWhoIsLoggedOutGetsNoMessages() {
        when(player.getDutyStatus()).thenReturn(SPlayer.STATUS_LOGGED_OUT);
        TreeMap<String, Operation> operations = new TreeMap<>();
        operations.put("Raid", new Operation("Raid", new DefaultOperation(), new Properties()));

        validator.checkOperations(army("mek"), true, operations);

        assertEquals(List.of(), campaign.messages());
    }

    @Test
    void listsAllReasons() {
        assertEquals(" because:<br>-  the target world is out of range.",
              validator.failuresToString(new ArrayList<>(List.of(SFAIL_ATTACK_OUTOFRANGE))));
        assertEquals("because:<br>-  the target world is out of range<br>-  nobody lives in the target system, so it "
                           + "cannot be attacked",
              validator.failuresToString(new ArrayList<>(List.of(SFAIL_ATTACK_OUTOFRANGE, SFAIL_ATTACK_CONNECTOR))));
    }

    @Test
    void everyFailureHasItsText() throws IllegalAccessException {
        String unknown = validator.failuresToString(new ArrayList<>(List.of(-12345)));
        List<String> missing = new ArrayList<>();
        for (Field field : ShortValidator.class.getFields()) {
            if (field.getName().startsWith("SFAIL_")
                      && validator.failuresToString(new ArrayList<>(List.of(field.getInt(null)))).equals(unknown)) {
                missing.add(field.getName());
            }
        }
        assertEquals(List.of(), missing);
    }

    // The next tests show errors in the program. They expect the right behavior and are to be enabled with the fixes.

    @Test
    void defenderHasEnoughClanUnits() {
        String settings = "UseClanEquipmentRatios=true;@MinClanEquipmentPercent=50";
        assertEquals(List.of(), attack(settings, "mek clan"));
        assertEquals(List.of(), defend(settings, "mek clan"));
    }

    @Test
    void defenderHasTooManyUnitsThatAreNoSupportUnits() {
        assertEquals(List.of(SFAIL_ATTACK_TOO_MANY_NONSUPPORT_UNITS), attack("Max@NonSupportUnits=1", "mek mek"));
        assertEquals(List.of(SFAIL_DEFEND_TOO_MANY_NONSUPPORT_UNITS), defend("Max@NonSupportUnits=1", "mek mek"));
    }

    @Test
    void defenderHasTooFewAeroUnits() {
        String settings = "Enforce@AeroRatio=true;Min@AeroPercent=50;Max@Aero=1;@AllowedAeros=true";
        assertEquals(List.of(SFAIL_ATTACK_MIN_AERO), attack(settings, "mek mek aero"));
        assertEquals(List.of(SFAIL_DEFEND_MIN_AERO), defend(settings, "mek mek aero"));
    }

    @Test
    void infantryIsForbidden() {
        assertEquals(List.of(SFAIL_ATTACK_NOINF), attack("@AllowedInf=false", "mek infantry"));
        assertEquals(List.of(SFAIL_DEFEND_NOINF), defend("@AllowedInf=false", "mek infantry"));
    }

    private List<Integer> attack(String settings, String units) {
        Operation operation = operation("Attacker", "Attack", settings);
        ArrayList<Integer> failures = validator.validateShortAttacker(player, army(units), operation, null, -1, false);
        validator.checkAttackerCosts(failures, player, operation);
        return failures;
    }

    private List<Integer> defend(String settings, String units) {
        return validator.validateShortDefender(player, army(units), operation("Defender", "Defend", settings), null);
    }

    private List<Integer> range(String settings, SPlanet target) {
        ArrayList<Integer> failures = new ArrayList<>();
        validator.checkAttackerRange(failures, player, operation("Attacker", "Attack", settings), target);
        return failures;
    }

    private static Operation operation(String side, String action, String settings) {
        Properties values = new Properties();
        for (String setting : settings.split(";")) {
            if (!setting.isEmpty()) {
                String[] parts = setting.split("=", 2);
                values.setProperty(parts[0].replace("@", side).replace("%", action), parts[1]);
            }
        }
        return new Operation("Raid", new DefaultOperation(), values);
    }

    /** Creates a planet with 100 conquest points, of which the faction of the player has some. */
    private static SPlanet planet(int influence) {
        Influences influences = mock(Influences.class);
        when(influences.getInfluence(anyInt())).thenReturn(0);
        when(influences.getInfluence(HOUSE_ID)).thenReturn(influence);
        SPlanet planet = mock(SPlanet.class);
        when(planet.getInfluence()).thenReturn(influences);
        when(planet.getConquestPoints()).thenReturn(100);
        when(planet.isConquerable()).thenReturn(true);
        when(planet.getPlanetFlags()).thenReturn(new TreeMap<>());
        when(planet.getPosition()).thenReturn(new Position(0, 0));
        return planet;
    }

    private static SArmy army(String units) {
        SArmy army = new SArmy(7, "Hanse");
        int battleValue = 0;
        for (String kind : units.split(" ")) {
            SUnit unit = unit(kind);
            army.addUnit(unit);
            battleValue += unit.getBVForMatch();
        }
        army.setBV(battleValue);
        return army;
    }

    private static SUnit unit(String kind) {
        int type = switch (kind) {
            case "vehicle" -> Unit.VEHICLE;
            case "infantry" -> Unit.INFANTRY;
            case "armor" -> Unit.BATTLEARMOR;
            case "proto" -> Unit.PROTOMEK;
            case "aero" -> Unit.AERO;
            default -> Unit.MEK;
        };
        Entity entity = kind.equals("armor") ? mock(BattleArmor.class) : mock(BipedMek.class);
        when(entity.getWeight()).thenReturn(kind.equals("infantry") ? 3.0 : 50.0);
        when(entity.getWalkMP()).thenReturn(5);
        when(entity.getJumpMP()).thenReturn(kind.equals("jumper") ? 5 : 0);
        when(entity.isClan()).thenReturn(kind.equals("clan"));

        int battleValue = kind.equals("weak") ? 500 : 1000;
        SPilot pilot = pilot(4, 5);
        SUnit unit = mock(SUnit.class);
        when(unit.getType()).thenReturn(type);
        when(unit.getEntity()).thenReturn(entity);
        when(unit.getBV()).thenReturn(battleValue);
        when(unit.getBaseBV()).thenReturn(battleValue);
        when(unit.getBVForMatch()).thenReturn(battleValue);
        when(unit.isOmni()).thenReturn(kind.equals("omni"));
        when(unit.isSupportUnit()).thenReturn(kind.equals("support"));
        when(unit.getPilot()).thenReturn(pilot);
        return unit;
    }

    private static SPilot pilot(int gunnery, int piloting) {
        SPilot pilot = mock(SPilot.class);
        when(pilot.getGunnery()).thenReturn(gunnery);
        when(pilot.getPiloting()).thenReturn(piloting);
        return pilot;
    }

    @Test
    void spaceBattlesMustBeAllowed() {
        assertTrue(attackInSpace(new AeroSpaceFighter()).contains(ShortValidator.SFAIL_COMMON_NO_SPACE_BATTLES));

        campaign.set("AllowSpaceBattles", true);
        assertEquals(List.of(), attackInSpace(new AeroSpaceFighter()));
        assertEquals(List.of(ShortValidator.SFAIL_COMMON_NOT_FOR_SPACE), attackInSpace(new BipedMek()));
    }

    private List<Integer> attackInSpace(Entity entity) {
        SArmy army = army("mek");
        when(((SUnit) army.getUnits().getFirst()).getEntity()).thenReturn(entity);
        ArrayList<Integer> failures = validator.validateShortAttacker(player, army,
              operation("Attacker", "Attack", "MapMedium=2"), null, -1, false);
        return failures;
    }

    @Test
    void aWaitingUnitKeepsItsArmyOutOfBattle() {
        campaign.set("CampaignSystem", "ChaosCampaign");
        when(player.getPoints()).thenReturn(new PlayerPoints());
        when(player.getWarchestPoints()).thenReturn(1000);
        SArmy army = army("mek");
        SUnit unit = (SUnit) army.getUnits().getFirst();
        Aero fighter = new AeroSpaceFighter();
        fighter.setSI(5);
        when(unit.getEntity()).thenReturn(fighter);
        Operation attack = operation("Attacker", "Attack", "");
        assertEquals(List.of(), validator.validateShortAttacker(player, army, attack, null, -1, false));

        when(unit.isWaiting()).thenReturn(true);

        assertEquals(List.of(ShortValidator.SFAIL_COMMON_UNITS_NOT_READY),
              validator.validateShortAttacker(player, army, attack, null, -1, false));
        assertEquals(List.of(ShortValidator.SFAIL_COMMON_UNITS_NOT_READY),
              validator.validateShortDefender(player, army, operation("Defender", "Defend", ""), null));
    }
}
