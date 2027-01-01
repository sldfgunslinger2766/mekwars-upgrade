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
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;
import mekwars.common.House;
import mekwars.common.campaign.fronts.Front;
import mekwars.common.campaign.fronts.FrontBattle;
import mekwars.common.campaign.fronts.FrontBattle.Stage;
import mekwars.common.campaign.fronts.FrontBattleRules;
import mekwars.common.campaign.fronts.FrontParty;
import mekwars.common.campaign.fronts.FrontParty.Kind;
import mekwars.common.campaign.fronts.FrontSave;
import mekwars.common.campaign.fronts.FrontSide;
import mekwars.common.campaign.fronts.FrontState;
import mekwars.common.campaign.fronts.FrontTrack;
import mekwars.common.chaos.ForceRules.Limit;
import mekwars.common.chaos.ForceRules.Price;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.chaos.WarchestExchange;
import mekwars.server.campaign.months.CampaignMonths;
import mekwars.server.campaign.months.DowntimeActivity;

/**
 * Leads two players from "ready" to the result of their battle: they are paired, the dice decide track and attacker, both
 * choose an army, and the battle begins.
 * <p>
 * Who is ready and which armies are chosen is not saved: after a restart, players say it again. The lock of this object only
 * protects these two lists. Nothing is saved or sent to other parts of the campaign while it is held, because other threads
 * hold locks there and wait for this one.
 */
public final class FrontBattles {
    private static final MMLogger LOGGER = MMLogger.create(FrontBattles.class);
    private static final long MINUTE = 60_000;
    private static final int DIE = 6;

    private final Fronts fronts;
    private final FrontLauncher launcher;
    /** The players who are ready, in this order, by their permanent numbers. */
    private final Map<Integer, Ready> ready = new LinkedHashMap<>();
    private final Map<FrontReference, Map<FrontSide, Chosen>> armies = new HashMap<>();

    private record Ready(String front, FrontSide side) {}

    private record Chosen(int army, int price) {}

    /** A battle together with everything that belongs to it. */
    private record Place(SFront campaign, FrontSave save, FrontBattle battle) {
        Front front() {
            return campaign.getFront();
        }

        FrontTrack track() {
            return front().tracks().get(battle.track());
        }

        FrontSide first() {
            return track().getFirst(battle.attacker());
        }

        FrontReference reference() {
            return new FrontReference(front().key(), battle.number());
        }
    }

    FrontBattles(Fronts fronts, FrontLauncher launcher) {
        this.fronts = fronts;
        this.launcher = launcher;
    }

    private static FrontBattleRules getRules() {
        return FrontOrders.getRules().getFrontBattleRules();
    }

    private static String getText(String key, Object... arguments) {
        return FrontOrders.getText(key, arguments);
    }

    private static void tell(@Nullable SPlayer player, String text) {
        if (player != null) {
            CampaignMain.campaignMain.toUser(text, player.getName(), true);
        }
    }

    /** @return the side for which the player can fight, or {@code null} */
    static @Nullable FrontSide findSide(FrontSave save, SPlayer player) {
        for (FrontSide side : FrontSide.values()) {
            FrontParty party = save.getParty(side);
            boolean isMember = switch (party.kind()) {
                case PLAYER -> party.number() == player.getPlayerId();
                case FACTION -> party.number() == player.getHouseFightingFor().getId();
                case BOT -> false;
            };
            if (isMember) {
                return side;
            }
        }
        return null;
    }

    private static @Nullable SPlayer findOnline(int number) {
        for (House house : CampaignMain.campaignMain.getData().getAllHouses()) {
            for (SPlayer player : ((SHouse) house).getAllOnlinePlayers().values()) {
                if (player.getPlayerId() == number) {
                    return player;
                }
            }
        }
        return null;
    }

    private Optional<Place> findBattle(SPlayer player) {
        for (SFront campaign : fronts.getCampaigns()) {
            FrontSave save = campaign.getSave();
            Optional<FrontBattle> battle = save.findBattleOf(player.getPlayerId());
            if (battle.isPresent()) {
                return Optional.of(new Place(campaign, save, battle.get()));
            }
        }
        return Optional.empty();
    }

    /**
     * A player is ready for a battle. If an opponent waits and the operator has not chosen that players challenge each other,
     * the dice are rolled at once.
     *
     * @param player the player
     * @param key    the key of the front
     */
    public void setReady(SPlayer player, String key) {
        SFront campaign = fronts.getCampaign(key);
        Optional<String> problem = findProblem(player, campaign, key);
        if (problem.isPresent()) {
            tell(player, problem.get());
            return;
        }
        FrontSave save = campaign.getSave();
        FrontSide side = findSide(save, player);
        String front = campaign.getFront().key();
        boolean isChallenge = getRules().isChallenge();
        SPlayer opponent = null;
        List<SPlayer> opponents = findReady(front, side.getOpponent());
        synchronized (this) {
            for (SPlayer candidate : opponents) {
                // another thread may have taken this opponent in the meantime
                if (!isChallenge && (ready.remove(candidate.getPlayerId()) != null)) {
                    opponent = candidate;
                    break;
                }
            }
            if (opponent == null) {
                ready.put(player.getPlayerId(), new Ready(front, side));
            } else {
                ready.remove(player.getPlayerId());
            }
        }
        if (opponent != null) {
            startBattle(campaign, side, player, opponent);
            return;
        }
        tell(player, getText("ready", front, campaign.getFront().name(),
              campaign.getCampaign().getHighestCost(save.state())));
        if (isChallenge) {
            opponents.forEach(candidate -> tell(player, getText("opponent", front, candidate.getName())));
            opponents.forEach(candidate -> tell(candidate, getText("opponent", front, player.getName())));
        }
    }

    private Optional<String> findProblem(SPlayer player, @Nullable SFront campaign, String key) {
        if (campaign == null) {
            return Optional.of(getText(fronts.isLocked(key) ? "standsStill" : "noCampaign", key));
        }
        FrontSave save = campaign.getSave();
        if (findSide(save, player) == null) {
            return Optional.of(getText("notYourFront", campaign.getFront().name()));
        }
        if (!save.state().isReadyForBattle()) {
            return Optional.of(getText("noBattleNow", campaign.getFront().name()));
        }
        boolean isFighting = (player.getDutyStatus() == SPlayer.STATUS_FIGHTING) || findBattle(player).isPresent();
        if (isFighting) {
            return Optional.of(getText("alreadyFighting"));
        }
        if (!CampaignMonths.isReadyForBattle(player)) {
            return Optional.of(getText("downtime"));
        }
        Front front = campaign.getFront();
        Optional<String> problem = launcher.findProblem(front, getRules());
        // the dice may still choose a track that is too expensive, but there must be one that the player can pay
        return problem.isPresent() ? problem : launcher.findMissingPoints(front,
              campaign.getCampaign().getCheapestTrack(save.state()), getRules(), player);
    }

    /** @return those who can fight at this moment; the others are no longer ready */
    private List<SPlayer> findReady(String front, FrontSide side) {
        Map<Integer, Ready> waiting;
        synchronized (this) {
            waiting = new LinkedHashMap<>(ready);
        }
        List<SPlayer> players = new ArrayList<>();
        waiting.forEach((number, place) -> {
            if (!place.front().equals(front) || (place.side() != side)) {
                return;
            }
            SPlayer player = findOnline(number);
            SFront campaign = fronts.getCampaign(front);
            if ((player != null) && findProblem(player, campaign, front).isEmpty()
                      && (findSide(campaign.getSave(), player) == side)) {
                players.add(player);
            } else {
                removeReady(number);
            }
        });
        return players;
    }

    private synchronized boolean removeReady(int number) {
        return ready.remove(number) != null;
    }

    /**
     * A player is no longer ready.
     *
     * @param player the player
     */
    public void cancelReady(SPlayer player) {
        tell(player, getText(removeReady(player.getPlayerId()) ? "noLongerReady" : "notReady"));
    }

    /**
     * A player who is ready chooses an opponent who is ready, too.
     *
     * @param player       the player
     * @param opponentName the name of the opponent
     */
    public void challenge(SPlayer player, String opponentName) {
        Ready place;
        synchronized (this) {
            place = ready.get(player.getPlayerId());
        }
        if (place == null) {
            tell(player, getText("notReady"));
            return;
        }
        Optional<SPlayer> opponent = findReady(place.front(), place.side().getOpponent()).stream()
                                           .filter(candidate -> candidate.getName().equalsIgnoreCase(opponentName))
                                           .findFirst();
        boolean isPaired = false;
        if (opponent.isPresent()) {
            synchronized (this) {
                boolean areBothReady = ready.containsKey(player.getPlayerId())
                                             && ready.containsKey(opponent.get().getPlayerId());
                if (areBothReady) {
                    ready.remove(player.getPlayerId());
                    ready.remove(opponent.get().getPlayerId());
                    isPaired = true;
                }
            }
        }
        if (!isPaired) {
            tell(player, getText("opponentNotReady", opponentName));
            return;
        }
        startBattle(fronts.getCampaign(place.front()), place.side(), player, opponent.get());
    }

    private void startBattle(SFront campaign, FrontSide side, SPlayer player, SPlayer opponent) {
        SPlayer invader = (side == FrontSide.INVADER) ? player : opponent;
        SPlayer defender = (side == FrontSide.INVADER) ? opponent : player;
        FrontBattle battle;
        try {
            battle = campaign.startBattle(invader.getPlayerId(), defender.getPlayerId(),
                  () -> CampaignMain.campaignMain.getRandomNumber(DIE) + 1);
        } catch (IllegalStateException | IllegalArgumentException ex) {
            // the front has moved or a player has begun another battle in this moment
            LOGGER.info("No battle on {}: {}", campaign.getFront().key(), ex.getMessage());
            List.of(player, opponent).forEach(one -> tell(one, getText("noBattleNow", campaign.getFront().name())));
            return;
        }
        // in the book, the price of the track is only known after this
        WarchestExchange.expireSupportPoints(invader);
        WarchestExchange.expireSupportPoints(defender);
        askForArmies(new Place(campaign, campaign.getSave(), battle), invader, defender);
    }

    private void askForArmies(Place place, @Nullable SPlayer invader, @Nullable SPlayer defender) {
        FrontTrack track = place.track();
        SPlayer attacker = (place.battle().attacker() == FrontSide.INVADER) ? invader : defender;
        String attackerName = (attacker == null) ? place.save().getParty(place.battle().attacker()).name()
                                    : attacker.getName();
        String region = place.front().regions().get(place.battle().region()).name();
        String text = getText("rolled", track.name(), region, attackerName);
        tell(invader, text);
        tell(defender, text);
        boolean isInvaderFirst = place.first() == FrontSide.INVADER;
        Limit limit = FrontArmies.getFirstLimit(place.front(), place.battle(), place.save().forces(), getRules());
        offerArmies(place, isInvaderFirst ? invader : defender, place.first(), limit);
        tell(isInvaderFirst ? defender : invader, getText("opponentChooses"));
    }

    private static void offerArmies(Place place, @Nullable SPlayer player, FrontSide side, Limit limit) {
        if (player == null) {
            return;
        }
        int minutes = getRules().armyMinutes();
        StringBuilder text = new StringBuilder(getText("chooseArmy", describe(limit)));
        boolean hasArmy = false;
        for (SArmy army : List.copyOf(player.getArmies())) {
            Price price = getPrice(place, side, army);
            String key = place.save().forces().isAllowed(price, limit) ? "army" : "armyTooLarge";
            key = FrontArmies.findForbidden(army, getRules()).isPresent() ? "armyForbidden" : key;
            hasArmy |= "army".equals(key);
            text.append(getText(key, army.getID(), army.getName(), price.total()));
        }
        if (!hasArmy) {
            text.append(getText("noSuitableArmy"));
        }
        if (minutes > 0) {
            text.append(getText("armyTime", minutes));
        }
        tell(player, text.toString());
    }

    private static String describe(Limit limit) {
        return (limit.addition() == 0) ? getText("limit", limit.total())
                     : getText("limitWithSupport", limit.total(), limit.base());
    }

    private static Price getPrice(Place place, FrontSide side, SArmy army) {
        return FrontArmies.getPrice(army, place.save().forces(), place.front().getAdvantage(side));
    }

    /**
     * A player chooses an army for the battle. The second army begins the battle.
     *
     * @param player the player
     * @param armyId the number of the army
     */
    public void chooseArmy(SPlayer player, int armyId) {
        Optional<Place> found = findBattle(player).filter(place -> place.battle().stage() == Stage.FORCES);
        if (found.isEmpty()) {
            tell(player, getText("noArmyNeeded"));
            return;
        }
        Place place = found.get();
        FrontSide side = (place.battle().invader() == player.getPlayerId()) ? FrontSide.INVADER : FrontSide.DEFENDER;
        boolean isFirst = side == place.first();
        Chosen firstArmy = getChosen(place).get(place.first());
        if (!isFirst && (firstArmy == null)) {
            tell(player, getText("opponentChooses"));
            return;
        }
        FrontBattleRules rules = getRules();
        Limit limit = isFirst ? FrontArmies.getFirstLimit(place.front(), place.battle(), place.save().forces(), rules)
                            : FrontArmies.getSecondLimit(place.front(), place.battle(), place.save().forces(), rules,
              firstArmy.price());
        SArmy army = player.getArmy(armyId);
        Optional<String> problem = findProblem(place, side, army, armyId, limit, rules);
        if (problem.isEmpty()) {
            problem = launcher.findMissingPoints(place.front(), place.track(), rules, player);
        }
        if (problem.isPresent()) {
            tell(player, problem.get());
            return;
        }
        int price = getPrice(place, side, army).total();
        SPlayer opponent = findOnline(place.battle().getPlayer(side.getOpponent()));
        if (isFirst) {
            if (!noteFirst(place, side, new Chosen(armyId, price))) {
                tell(player, getText("noArmyNeeded"));
                return;
            }
            player.lockArmy(armyId);
            // the other player has the whole time from now on
            place.campaign().setStage(place.battle().number(), Stage.FORCES);
            tell(player, getText("armyChosen", armyId, price));
            offerArmies(place, opponent, side.getOpponent(), FrontArmies.getSecondLimit(place.front(), place.battle(),
                  place.save().forces(), rules, price));
            return;
        }
        boolean isOpponentThere = (opponent != null) && (opponent.getDutyStatus() != SPlayer.STATUS_FIGHTING)
                                        && (opponent.getArmy(firstArmy.army()) != null);
        if (!isOpponentThere || (player.getDutyStatus() == SPlayer.STATUS_FIGHTING)) {
            tell(player, getText("opponentAway"));
            return;
        }
        if (!takeFirst(place, firstArmy)) {
            tell(player, getText("noArmyNeeded"));
            return;
        }
        launch(place, rules, side, player, army, opponent, opponent.getArmy(firstArmy.army()));
    }

    private Optional<String> findProblem(Place place, FrontSide side, @Nullable SArmy army, int armyId, Limit limit,
          FrontBattleRules rules) {
        if (army == null) {
            return Optional.of(getText("unusableArmy", armyId));
        }
        Price price = getPrice(place, side, army);
        if (!place.save().forces().isAllowed(price, limit)) {
            return Optional.of(getText("tooLarge", armyId, price.total(), describe(limit)));
        }
        Optional<String> forbidden = FrontArmies.findForbidden(army, rules);
        if (forbidden.isPresent()) {
            return Optional.of(getText(forbidden.get(), armyId));
        }
        // the operator can have changed the files since the dice were rolled
        Optional<String> problem = launcher.findProblem(place.front(), rules);
        return problem.isPresent() ? problem : launcher.findProblem(army,
              rules.getOperation(place.front(), place.track()), side == place.battle().attacker());
    }

    private synchronized Map<FrontSide, Chosen> getChosen(Place place) {
        return Map.copyOf(armies.getOrDefault(place.reference(), Map.of()));
    }

    private synchronized boolean noteFirst(Place place, FrontSide side, Chosen chosen) {
        boolean isWaiting = place.campaign().getSave().findBattle(place.battle().number())
                                  .filter(battle -> battle.stage() == Stage.FORCES).isPresent();
        if (isWaiting) {
            armies.computeIfAbsent(place.reference(), reference -> new EnumMap<>(FrontSide.class)).put(side, chosen);
        }
        return isWaiting;
    }

    /** Only one thread can begin the battle, and only with the army that the second player has seen. */
    private synchronized boolean takeFirst(Place place, Chosen expected) {
        Map<FrontSide, Chosen> chosen = armies.get(place.reference());
        if ((chosen == null) || !expected.equals(chosen.get(place.first()))) {
            return false;
        }
        armies.remove(place.reference());
        return true;
    }

    private void launch(Place place, FrontBattleRules rules, FrontSide side, SPlayer player, SArmy army,
          SPlayer opponent, SArmy opponentArmy) {
        int number = place.battle().number();
        place.campaign().setStage(number, Stage.RUNNING);
        boolean isAttacker = side == place.battle().attacker();
        try {
            launcher.launch(place.front(), place.battle(), rules, isAttacker ? player : opponent,
                  isAttacker ? army : opponentArmy, isAttacker ? opponent : player, isAttacker ? opponentArmy : army);
        } catch (RuntimeException ex) {
            LOGGER.error(ex, "Unable to begin battle {} on the front {}", number, place.front().key());
            onCancelled(place.reference());
        }
    }

    /**
     * Notes the result of an operation. Call it in the action that saves the players.
     *
     * @param reference      the battle
     * @param isAttackerWinner {@code true} if the attacker has won, {@code false} for the defender, {@code null} if nobody
     *                         has won
     */
    public void onResult(FrontReference reference, @Nullable Boolean isAttackerWinner) {
        SFront campaign = fronts.getCampaign(reference.front());
        Optional<FrontBattle> battle = (campaign == null) ? Optional.empty()
                                             : campaign.getSave().findBattle(reference.number());
        if (battle.isEmpty()) {
            LOGGER.warn("The front {} has no battle {} for a result", reference.front(), reference.number());
            return;
        }
        FrontSide winner = null;
        if (isAttackerWinner != null) {
            FrontSide attacker = battle.get().attacker();
            winner = isAttackerWinner ? attacker : attacker.getOpponent();
        }
        finish(campaign, battle.get(), winner);
    }

    private void finish(SFront campaign, FrontBattle battle, @Nullable FrontSide winner) {
        FrontState campaignStateBefore = campaign.getSave().state();
        List<FrontBattle> before = campaign.getSave().battles();
        campaign.finishBattle(battle.number(), winner);
        FrontSave after = campaign.getSave();
        forget(new FrontReference(campaign.getFront().key(), battle.number()));
        for (FrontBattle other : before) {
            boolean isGone = (other.number() != battle.number()) && after.findBattle(other.number()).isEmpty();
            if (isGone) {
                unlock(campaign, other);
                tellBoth(other, getText("regionDecided"));
            }
        }
        String result = (winner == null) ? getText("noWinner") : getText("battleWon", after.getParty(winner).name());
        CampaignMain.campaignMain.doSendToAllOnlinePlayers(getText("battleResult", campaign.getFront().name(), result,
              FrontOrders.describePlace(campaign)), true);
        if (battle.isCounting(campaignStateBefore)) {
            fronts.getRegions().offer(campaign);
        }
    }

    private synchronized void forget(FrontReference reference) {
        armies.remove(reference);
    }

    private void unlock(SFront campaign, FrontBattle battle) {
        forget(new FrontReference(campaign.getFront().key(), battle.number()));
        for (FrontSide side : FrontSide.values()) {
            SPlayer player = findOnline(battle.getPlayer(side));
            if ((player != null) && (player.getDutyStatus() != SPlayer.STATUS_FIGHTING)) {
                player.lockArmy(-1);
            }
        }
    }

    private static void tellBoth(FrontBattle battle, String text) {
        tell(findOnline(battle.invader()), text);
        tell(findOnline(battle.defender()), text);
    }

    /**
     * An operation has ended without a result. Both players choose their armies again, with the same dice, so that nobody can
     * avoid a track by cancelling.
     *
     * @param reference the battle
     */
    public void onCancelled(FrontReference reference) {
        SFront campaign = fronts.getCampaign(reference.front());
        Optional<FrontBattle> battle = (campaign == null) ? Optional.empty()
                                             : campaign.getSave().findBattle(reference.number());
        if (battle.isEmpty()) {
            return;
        }
        campaign.setStage(reference.number(), Stage.FORCES);
        unlock(campaign, battle.get());
        FrontSave save = campaign.dropObsolete();
        Optional<FrontBattle> left = save.findBattle(reference.number());
        if (left.isEmpty()) {
            tellBoth(battle.get(), getText("regionDecided"));
            return;
        }
        askForArmies(new Place(campaign, save, left.get()), findOnline(left.get().invader()),
              findOnline(left.get().defender()));
    }

    /** Ends battles whose players take too long to choose an army. Call it regularly, in an action. */
    public void checkTime() {
        FrontBattleRules rules = getRules();
        if ((rules.armyMinutes() == 0) || !FrontOrders.isEnabled()) {
            return;
        }
        long latest = System.currentTimeMillis() - (rules.armyMinutes() * MINUTE);
        for (SFront campaign : fronts.getCampaigns()) {
            for (FrontBattle battle : campaign.getSave().battles()) {
                if ((battle.stage() == Stage.FORCES) && (battle.since() < latest)) {
                    endLate(new Place(campaign, campaign.getSave(), battle), rules);
                }
            }
        }
    }

    private void endLate(Place place, FrontBattleRules rules) {
        FrontSide late = getChosen(place).containsKey(place.first()) ? place.first().getOpponent() : place.first();
        tellBoth(place.battle(), getText(rules.isLateLosing() ? "lateLoses" : "lateCancelled",
              place.save().getParty(late).name()));
        unlock(place.campaign(), place.battle());
        if (rules.isLateLosing()) {
            finish(place.campaign(), place.battle(), late.getOpponent());
        } else {
            place.campaign().cancelBattle(place.battle().number());
        }
    }

    /**
     * Shows a player the armies for the battle again, for example after they have changed them.
     *
     * @param player the player
     */
    public void showArmies(SPlayer player) {
        boolean isPreparing = findBattle(player).filter(place -> place.battle().stage() == Stage.FORCES).isPresent();
        if (isPreparing) {
            onLogin(player);
        } else {
            tell(player, getText("noArmyNeeded"));
        }
    }

    /**
     * Shows a player who logs in the battle for which they have to choose an army.
     *
     * @param player the player
     */
    public void onLogin(SPlayer player) {
        findBattle(player).filter(place -> place.battle().stage() == Stage.FORCES).ifPresent(place -> {
            FrontSide side = (place.battle().invader() == player.getPlayerId()) ? FrontSide.INVADER
                                   : FrontSide.DEFENDER;
            Chosen first = getChosen(place).get(place.first());
            if (side == place.first()) {
                if (first == null) {
                    offerArmies(place, player, side, FrontArmies.getFirstLimit(place.front(), place.battle(),
                          place.save().forces(), getRules()));
                }
            } else if (first == null) {
                tell(player, getText("opponentChooses"));
            } else {
                offerArmies(place, player, side, FrontArmies.getSecondLimit(place.front(), place.battle(),
                      place.save().forces(), getRules(), first.price()));
            }
        });
    }

    /**
     * Checks a command before it is carried out. Who is ready or has a battle can neither spend anything nor fight somewhere
     * else.
     *
     * @param command  the name of the command
     * @param userName who sent it, not always a player
     *
     * @return the reason for the player if the command is not possible now, otherwise nothing
     */
    public Optional<String> getRefusal(String command, String userName) {
        boolean isClosed = CampaignMonths.isBattleCommand(command) || DowntimeActivity.ofCommand(command).isPresent();
        if (!isClosed || !FrontOrders.isEnabled()) {
            return Optional.empty();
        }
        SPlayer player = CampaignMain.campaignMain.getPlayer(userName);
        if (player == null) {
            return Optional.empty();
        }
        synchronized (this) {
            if (ready.containsKey(player.getPlayerId())) {
                return Optional.of(getText("closedReady"));
            }
        }
        boolean isPreparing = findBattle(player).filter(place -> place.battle().stage() == Stage.FORCES).isPresent();
        return isPreparing ? Optional.of(getText("closedBattle")) : Optional.empty();
    }
}
