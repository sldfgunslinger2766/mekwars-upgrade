/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.server.campaign.contracts;

import java.util.Optional;

import megamek.logging.MMLogger;
import mekwars.common.chaos.BattleRules.Outcome;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.ContractTerms;
import mekwars.common.chaos.MissionRules;
import mekwars.common.chaos.TrackResult;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.operations.ShortOperation;

/** Pays the support points (SP) of contracts: each month, and after battles. */
public final class ContractPay {
    private static final MMLogger LOGGER = MMLogger.create(ContractPay.class);

    private ContractPay() {}

    private static ChaosRules getRules() {
        return new ChaosRules(CampaignMain.campaignMain::getConfig);
    }

    /**
     * Books the base pay and the maintenance of a month that has just begun, and the travel in the first month. Players who
     * cannot pay give what they have: there is no debt.
     *
     * @param player a player with a contract
     */
    static void bookMonth(SPlayer player) {
        PlayerContract contract = player.getContract().orElseThrow();
        ContractTerms terms = contract.terms();
        int travelPrice = (contract.month() == 1) ? terms.travelPrice() : 0;
        player.addSupportPoints(terms.basePay() - terms.maintenance() - travelPrice);
        player.changeContract(signed -> signed.withPay(terms.basePay()));
        String key = (travelPrice > 0) ? "monthlyPayWithTravel" : "monthlyPay";
        CampaignMain.campaignMain.toUser(Contracts.getText(key, terms.basePay(), terms.maintenance(),
              player.getSupportPoints(), travelPrice), player.getName(), true);
    }

    /**
     * Pays a player for a battle with a result. Call this before the month of the player counts the battle.
     *
     * @param player     the player, never a bot
     * @param battle     the battle
     * @param outcome    how the battle ended for the side of the player
     * @param payPercent how much of the pay the player gets in percent, less than 100 after a disconnection
     *
     * @return the text for the report of the battle; empty if contracts do not matter for this player
     */
    public static Optional<String> reward(SPlayer player, ShortOperation battle, Outcome outcome, int payPercent) {
        if (!Contracts.appliesTo(player)) {
            return Optional.empty();
        }
        ChaosRules rules = getRules();
        PlayerContract contract = player.getContract().orElse(null);
        Optional<MissionRules> missions = rules.getMissions();
        boolean isContractBattle = (contract != null) && (contract.battlesLeft() > 0);
        if (!isContractBattle && ((contract != null) || missions.isEmpty())) {
            return Optional.of(Contracts.getText("pay.none"));
        }

        ContractTerms terms = isContractBattle ? contract.terms() : rules.getSimpleContract();
        long pay = (long) terms.getCombatPay(getResult(outcome)) * payPercent;
        pay /= 100;
        if (battle.isBotBattle()) {
            pay = (pay * rules.getContractBotPercent()) / 100;
        }
        if (!isContractBattle) {
            pay = (pay * missions.get().payPercent()) / 100;
        }
        int added = player.addSupportPoints(Math.toIntExact(pay));
        if (isContractBattle) {
            player.changeContract(signed -> {
                PlayerContract paid = signed.withPay(added);
                return outcome.isWinner() ? paid.withVictory() : paid;
            });
        }
        LOGGER.info("{} earned {} SP in operation #{}.", player.getName(), added, battle.getShortID());
        return Optional.of(Contracts.getText(isContractBattle ? "pay.contract" : "pay.mission", added));
    }

    /**
     * The books do not pay a player who avoids the fight. Here this is one who has neither won nor lost a unit.
     */
    private static TrackResult getResult(Outcome outcome) {
        if (outcome.isWinner()) {
            return TrackResult.SUCCESSFUL;
        }
        return (outcome.ownLosses() > 0) ? TrackResult.UNSUCCESSFUL : TrackResult.NOTHING_DONE;
    }
}
