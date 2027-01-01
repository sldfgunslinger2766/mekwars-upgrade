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
package mekwars.server.campaign.fronts;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;
import mekwars.common.campaign.fronts.Front;
import mekwars.common.campaign.fronts.FrontBattle;
import mekwars.common.campaign.fronts.FrontBattleRules;
import mekwars.common.campaign.fronts.FrontTrack;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.RepairShop;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.chaos.BattlePoints;
import mekwars.server.campaign.operations.OperationManager;
import mekwars.server.campaign.operations.ShortOperation;
import mekwars.server.campaign.operations.ShortValidator;
import mekwars.server.campaign.operations.newopmanager.I_OperationManager;

/** Turns a battle on a front into an operation, as soon as both armies are known. */
class FrontLauncher {
    private static final MMLogger LOGGER = MMLogger.create(FrontLauncher.class);

    /**
     * Checks what the operator has to set up.
     *
     * @param front the front
     * @param rules the rules for battles
     *
     * @return the reason why no battle can take place, or nothing
     */
    Optional<String> findProblem(Front front, FrontBattleRules rules) {
        CampaignMain campaign = CampaignMain.campaignMain;
        if (findPlanet(front, rules) == null) {
            return Optional.of(FrontOrders.getText("noPlanet", rules.getPlanet(front)));
        }
        return front.tracks().values().stream().map(track -> rules.getOperation(front, track))
                     .filter(name -> campaign.getOpsManager().getOperation(name) == null).findFirst()
                     .map(name -> FrontOrders.getText("noOperation", name));
    }

    private static @Nullable SPlanet findPlanet(Front front, FrontBattleRules rules) {
        return (SPlanet) CampaignMain.campaignMain.getData().getPlanetByName(rules.getPlanet(front));
    }

    /**
     * Checks an army against the limits of the operation, and if all of its units can fight.
     *
     * @param army       the army
     * @param operation  the name of the operation
     * @param isAttacker {@code true} if the player attacks
     *
     * @return the reason why it cannot fight, or nothing
     */
    Optional<String> findProblem(SArmy army, String operation, boolean isAttacker) {
        if (army.isDisabled() || (army.getBV() == 0)) {
            return Optional.of(FrontOrders.getText("unusableArmy", army.getID()));
        }
        Optional<String> refusal = RepairShop.getRefusal(army);
        if (refusal.isPresent()) {
            return refusal;
        }
        I_OperationManager manager = CampaignMain.campaignMain.getOpsManager();
        ShortValidator validator = manager.getShortValidator();
        Operation rules = manager.getOperation(operation);
        if (!isAttacker) {
            return validator.isValidDefender(army, rules) ? Optional.empty()
                         : Optional.of(FrontOrders.getText("unusableArmy", army.getID()));
        }
        ArrayList<Integer> failures = new ArrayList<>();
        validator.checkAttackerConstruction(failures, army, rules);
        return failures.isEmpty() ? Optional.empty() : Optional.of("AM:" + validator.failuresToString(failures));
    }

    /**
     * @param front  the front
     * @param track  the track of a battle
     * @param rules  the rules for battles
     * @param player a player who takes part
     *
     * @return the reason why the player cannot pay for the track, or nothing
     */
    Optional<String> findMissingPoints(Front front, FrontTrack track, FrontBattleRules rules, SPlayer player) {
        Operation operation = CampaignMain.campaignMain.getOpsManager().getOperation(rules.getOperation(front, track));
        int cost = BattlePoints.getTrackCost(operation, track.cost());
        boolean isMissing = (cost > 0) && (player.getWarchestPoints() < cost);
        return isMissing ? Optional.of(FrontOrders.getText("tooFewPoints", cost, player.getWarchestPoints()))
                     : Optional.empty();
    }

    /**
     * Begins the battle, and takes the cost of the track from both players. Both players come from the reserve and go back there, like after an attack from reserve.
     *
     * @param front        the front
     * @param battle       the battle
     * @param rules        the rules for battles
     * @param attacker     the player who attacks
     * @param attackerArmy the army of this player
     * @param defender     the other player
     * @param defenderArmy the army of the other player
     */
    void launch(Front front, FrontBattle battle, FrontBattleRules rules, SPlayer attacker, SArmy attackerArmy,
          SPlayer defender, SArmy defenderArmy) {
        I_OperationManager manager = CampaignMain.campaignMain.getOpsManager();
        FrontTrack track = front.tracks().get(battle.track());
        Operation type = manager.getOperation(rules.getOperation(front, track));
        List<String> terrains = front.regions().get(battle.region()).terrains();
        ShortOperation operation = new ShortOperation(type.getName(), findPlanet(front, rules), attacker, attackerArmy,
              manager.getFreeShortID(), new FrontReference(front.key(), battle.number()), terrains);
        manager.addShortOperation(operation, attacker, type);
        join(attacker, 1);
        join(defender, 2);
        manager.removePlayerFromAllAttackerLists(defender, operation, true);
        manager.removePlayerFromAllDefenderLists(defender, operation, true);
        // before the battle begins, so that both get everything back if it cannot
        BattlePoints.payTrack(attacker, operation, type, track.cost());
        BattlePoints.payTrack(defender, operation, type, track.cost());
        try {
            // this begins the battle
            operation.addDefender(defender, defenderArmy, "");
        } catch (RuntimeException ex) {
            LOGGER.error(ex, "Unable to begin battle {} on the front {}", battle.number(), front.key());
            // gives both players back their armies, and the front the battle
            manager.terminateOperation(operation, OperationManager.TERM_TERM_COMMAND, attacker, true);
        }
    }

    private static void join(SPlayer player, int team) {
        if (player.getDutyStatus() == SPlayer.STATUS_RESERVE) {
            player.setActive(true);
        }
        CampaignMain.campaignMain.toUser("PL|STN|" + team, player.getName(), false);
        player.setTeamNumber(team);
    }
}
