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

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;
import mekwars.common.House;
import mekwars.common.campaign.fronts.Front;
import mekwars.common.campaign.fronts.FrontChoice;
import mekwars.common.campaign.fronts.FrontChoiceRules;
import mekwars.common.campaign.fronts.FrontChoiceRules.Mode;
import mekwars.common.campaign.fronts.FrontParty.Kind;
import mekwars.common.campaign.fronts.FrontSave;
import mekwars.common.campaign.fronts.FrontSide;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;

/** Lets the invader choose the next region, and decides if the invader takes too long. */
public final class FrontRegions {
    private static final MMLogger LOGGER = MMLogger.create(FrontRegions.class);

    private final Fronts fronts;

    FrontRegions(Fronts fronts) {
        this.fronts = fronts;
    }

    private static FrontChoiceRules getRules() {
        return FrontOrders.getRules().getFrontChoiceRules();
    }

    private static void tell(String userName, String text) {
        CampaignMain.campaignMain.toUser(text, userName, true);
    }

    private static boolean isVote(FrontSave save, FrontChoiceRules rules) {
        return (save.invader().kind() == Kind.FACTION) && (rules.mode() == Mode.VOTE);
    }

    private static boolean mayChoose(SPlayer player, FrontSave save, FrontChoiceRules rules) {
        if (save.state().choices().isEmpty() || (FrontBattles.findSide(save, player) != FrontSide.INVADER)) {
            return false;
        }
        if (save.invader().kind() == Kind.PLAYER) {
            return true;
        }
        boolean isLeader = player.getHouseFightingFor().isLeader(player.getName());
        int winner = save.choice().winner();
        return switch (rules.mode()) {
            case VOTE -> true;
            case LEADER -> isLeader;
            case WINNER -> (winner == 0) ? isLeader : (winner == player.getPlayerId());
        };
    }

    private static Optional<String> findRegion(SFront campaign, String text) {
        Front front = campaign.getFront();
        return campaign.getSave().state().choices().stream()
                     .filter(key -> key.equalsIgnoreCase(text) || front.regions().get(key).name().equalsIgnoreCase(text))
                     .findFirst();
    }

    private static String getName(SFront campaign, String region) {
        return campaign.getFront().regions().get(region).name();
    }

    /**
     * A player of the invader chooses the next region, or votes for it.
     *
     * @param player the player
     * @param key    the key of the front
     * @param text   the key or the name of the region
     */
    public void choose(SPlayer player, String key, String text) {
        SFront campaign = FrontOrders.findCampaign(player.getName(), key);
        if (campaign == null) {
            return;
        }
        FrontSave save = campaign.getSave();
        FrontChoiceRules rules = getRules();
        if (!mayChoose(player, save, rules)) {
            tell(player.getName(), FrontOrders.getText(save.state().choices().isEmpty() ? "nothingToChoose"
                                                             : "notYourChoice", campaign.getFront().name()));
            return;
        }
        Optional<String> region = findRegion(campaign, text);
        if (region.isEmpty()) {
            offer(campaign, player);
            return;
        }
        if (!isVote(save, rules)) {
            decide(campaign, region.get(), player.getName());
            return;
        }
        try {
            campaign.vote(player.getPlayerId(), region.get());
        } catch (IllegalArgumentException ex) {
            tell(player.getName(), FrontOrders.getText("nothingToChoose", campaign.getFront().name()));
            return;
        }
        tell(player.getName(), FrontOrders.getText("voted", getName(campaign, region.get())));
    }

    /**
     * A member of the staff chooses the next region, whoever could choose otherwise.
     *
     * @param staff who chooses
     * @param key   the key of the front
     * @param text  the key or the name of the region
     */
    public void chooseForInvader(String staff, String key, String text) {
        SFront campaign = FrontOrders.findCampaign(staff, key);
        if (campaign == null) {
            return;
        }
        List<String> choices = campaign.getSave().state().choices();
        Optional<String> region = findRegion(campaign, text);
        if (choices.isEmpty()) {
            tell(staff, FrontOrders.getText("nothingToChoose", campaign.getFront().name()));
        } else if (region.isEmpty()) {
            tell(staff, FrontOrders.getText("noRegion", text, String.join(", ", choices)));
        } else if (decide(campaign, region.get(), staff)) {
            CampaignMain.campaignMain.doSendModMail("NOTE", FrontOrders.getText("staffNote", staff,
                  FrontOrders.getText("chosen", campaign.getFront().name(), campaign.getSave().invader().name(),
                        getName(campaign, region.get()))));
        }
    }

    /** @return {@code false} if the region was decided in another way at this moment */
    private static boolean decide(SFront campaign, String region, @Nullable String userName) {
        try {
            campaign.choose(region);
        } catch (IllegalArgumentException ex) {
            LOGGER.info("The region {} can no longer be chosen on {}", region, campaign.getFront().key());
            if (userName != null) {
                tell(userName, FrontOrders.getText("nothingToChoose", campaign.getFront().name()));
            }
            return false;
        }
        String text = FrontOrders.getText("chosen", campaign.getFront().name(), campaign.getSave().invader().name(),
              getName(campaign, region));
        CampaignMain.campaignMain.doSendToAllOnlinePlayers(FrontOrders.getText("everybody", text), true);
        return true;
    }

    /**
     * Shows all players who are online and may choose the next region of a front what they can choose. Nothing happens if
     * there is no choice.
     *
     * @param campaign the campaign on the front
     */
    void offer(SFront campaign) {
        if (campaign.getSave().state().choices().isEmpty()) {
            return;
        }
        for (House house : CampaignMain.campaignMain.getData().getAllHouses()) {
            ((SHouse) house).getAllOnlinePlayers().values().forEach(player -> offer(campaign, player));
        }
    }

    private static void offer(SFront campaign, SPlayer player) {
        describe(campaign, player).ifPresent(text -> tell(player.getName(), text));
    }

    /**
     * @param campaign the campaign on a front
     * @param player   a player
     *
     * @return the regions with links, or nothing if this player has nothing to choose
     */
    static Optional<String> describe(SFront campaign, SPlayer player) {
        FrontSave save = campaign.getSave();
        FrontChoiceRules rules = getRules();
        if (!mayChoose(player, save, rules)) {
            return Optional.empty();
        }
        boolean isVote = isVote(save, rules);
        Front front = campaign.getFront();
        StringBuilder text = new StringBuilder(FrontOrders.getText(isVote ? "vote" : "choose", front.name()));
        for (String region : save.state().choices()) {
            text.append(FrontOrders.getText("chooseRegion", front.key(), region, getName(campaign, region)));
            if (isVote) {
                text.append(FrontOrders.getText("votes", save.choice().countVotes(region)));
            }
        }
        if (rules.hours() > 0) {
            long end = save.choice().since() + Duration.ofHours(rules.hours()).toMillis();
            long hours = Math.max(1, Duration.ofMillis(end - System.currentTimeMillis()).toHours() + 1);
            text.append(FrontOrders.getText("chooseTime", Math.min(hours, rules.hours())));
        }
        return Optional.of(text.toString());
    }

    /**
     * Shows a player who logs in what they can choose.
     *
     * @param player the player
     */
    void onLogin(SPlayer player) {
        fronts.getCampaigns().forEach(campaign -> offer(campaign, player));
    }

    /**
     * Decides where the invader has taken too long: the region with the most votes, and the dice if there are several or no
     * votes. Call it regularly.
     */
    public void checkTime() {
        FrontChoiceRules rules = getRules();
        if ((rules.hours() == 0) || !FrontOrders.isEnabled()) {
            return;
        }
        long latest = System.currentTimeMillis() - Duration.ofHours(rules.hours()).toMillis();
        for (SFront campaign : fronts.getCampaigns()) {
            FrontSave save = campaign.getSave();
            if (!save.state().choices().isEmpty() && (save.choice().since() <= latest)) {
                List<String> best = findBest(save, isVote(save, rules));
                decide(campaign, best.get(CampaignMain.campaignMain.getRandomNumber(best.size())), null);
            }
        }
    }

    private static List<String> findBest(FrontSave save, boolean isVote) {
        List<String> choices = save.state().choices();
        FrontChoice choice = save.choice();
        int most = isVote ? choices.stream().mapToInt(choice::countVotes).max().orElse(0) : 0;
        return (most == 0) ? choices : choices.stream().filter(region -> choice.countVotes(region) == most).toList();
    }
}
