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

import java.text.MessageFormat;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.ResourceBundle;

import jakarta.annotation.Nullable;
import mekwars.common.campaign.fronts.Front;
import mekwars.common.campaign.fronts.FrontParty;
import mekwars.common.campaign.fronts.FrontParty.Kind;
import mekwars.common.campaign.fronts.FrontSave;
import mekwars.common.campaign.fronts.FrontSide;
import mekwars.common.campaign.fronts.FrontState;
import mekwars.common.campaign.fronts.FrontState.Outcome;
import mekwars.common.chaos.ChaosRules;
import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.bot.BotPlayers;

/** Carries out the commands about fronts and writes their messages. */
public final class FrontOrders {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.server.campaign.fronts.messages");
    /** Stands before the name of a player who fights alone; without it, the name is that of a faction. */
    private static final String PLAYER_PREFIX = "player:";

    private FrontOrders() {}

    /** @return {@code true} if the operator has turned on fronts */
    public static boolean isEnabled() {
        return getRules().hasFronts();
    }

    static ChaosRules getRules() {
        return new ChaosRules(CampaignMain.campaignMain::getConfig);
    }

    private static Fronts getFronts() {
        return CampaignMain.campaignMain.getFronts();
    }

    /**
     * @param key       the key of a text about fronts
     * @param arguments what takes the place of {0} and so on
     *
     * @return the text
     */
    public static String getText(String key, Object... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), arguments);
    }

    /**
     * Tells a user how the campaigns on all fronts stand.
     *
     * @param userName the user
     */
    public static void describeAll(String userName) {
        Collection<SFront> campaigns = getFronts().getCampaigns();
        if (campaigns.isEmpty()) {
            tell(userName, getText("noCampaigns"));
            return;
        }
        StringBuilder text = new StringBuilder(getText("campaigns"));
        campaigns.forEach(campaign -> text.append(getText("campaign", campaign.getFront().key(),
              campaign.getFront().name(), describeSides(campaign.getSave()), describePlace(campaign))));
        tell(userName, text.toString());
    }

    /**
     * Tells a user everything about the campaign on a front.
     *
     * @param userName the user
     * @param key      the key of the front
     */
    public static void describe(String userName, String key) {
        SFront campaign = findCampaign(userName, key);
        if (campaign == null) {
            return;
        }
        Front front = campaign.getFront();
        FrontSave save = campaign.getSave();
        FrontState state = save.state();
        List<String> objectives = state.objectives().stream().map(region -> getRegionName(front, region)).toList();
        StringBuilder text = new StringBuilder(getText("details", front.name(), describeSides(save),
              describePlace(campaign)));
        text.append(getText("detailsObjectives", objectives.size(), front.countObjectives(),
              String.join(", ", objectives)));
        text.append(getText("detailsRegions", state.regionsDone(), save.rules().regionLimit()));
        if (campaign.isRunning() && save.rules().hasMomentum()) {
            text.append(getText("detailsMomentum", getHolderName(save)));
        }
        if (state.isReadyForBattle()) {
            text.append(getText("detailsBattles", save.invader().name(), state.invaderWins(), save.defender().name(),
                  state.defenderWins(), save.rules().winsPerRegion()));
            text.append(getText("detailsReady", front.key()));
            text.append(getText("detailsCost", campaign.getCampaign().getHighestCost(state)));
        }
        tell(userName, text.toString());
        SPlayer player = CampaignMain.campaignMain.getPlayer(userName);
        if (player != null) {
            FrontRegions.describe(campaign, player).ifPresent(choice -> tell(userName, choice));
        }
    }

    private static String describeSides(FrontSave save) {
        return getText("sides", save.invader().name(), save.defender().name());
    }

    static String describePlace(SFront campaign) {
        FrontSave save = campaign.getSave();
        FrontState state = save.state();
        if (state.outcome() != Outcome.RUNNING) {
            return describeEnd(save);
        }
        if (!state.region().isEmpty()) {
            return getText("region", getRegionName(campaign.getFront(), state.region()));
        }
        List<String> choices = state.choices().stream().map(region -> getRegionName(campaign.getFront(), region))
                                     .toList();
        return getText("choice", save.invader().name(), String.join(", ", choices));
    }

    private static String describeEnd(FrontSave save) {
        return switch (save.state().outcome()) {
            case INVADER_WINS -> getText("victory", save.invader().name());
            case DEFENDER_WINS -> getText("victory", save.defender().name());
            case DRAW, RUNNING -> getText("draw");
        };
    }

    private static String getRegionName(Front front, String region) {
        return front.regions().get(region).name();
    }

    private static String getHolderName(FrontSave save) {
        int momentum = save.state().momentum();
        if (momentum == 0) {
            return getText("balanced");
        }
        return save.getParty((momentum > 0) ? FrontSide.INVADER : FrontSide.DEFENDER).name();
    }

    /**
     * Shows the staff all fronts, also those without a campaign, and what is wrong with their files.
     *
     * @param staff who asks
     */
    public static void describeForStaff(String staff) {
        Fronts fronts = getFronts();
        StringBuilder text = new StringBuilder(getText("staffFronts"));
        for (Front front : fronts.getDescriptions()) {
            SFront campaign = fronts.getCampaign(front.key());
            String status;
            if (fronts.isLocked(front.key())) {
                status = getText("staffLocked");
            } else if (campaign == null) {
                status = getText("staffUnused", front.invader(), front.defender());
            } else {
                status = getText("staffCampaign", describeSides(campaign.getSave()), describePlace(campaign));
            }
            text.append(getText("staffFront", front.key(), front.name(), status));
        }
        fronts.getProblems().forEach(text::append);
        tell(staff, text.toString());
    }

    /**
     * Shows a player who logs in their battle and what they can choose, and tells a member of the staff if files of the
     * fronts have problems, because nobody is online when the server reads them.
     *
     * @param player a player who logs in
     */
    public static void onLogin(SPlayer player) {
        if (!isEnabled()) {
            return;
        }
        getFronts().getBattles().onLogin(player);
        getFronts().getRegions().onLogin(player);
        int level = CampaignMain.campaignMain.getServer().getUserLevel(player.getName());
        if ((level >= IAuthenticator.MODERATOR) && !getFronts().getProblems().isEmpty()) {
            tell(player.getName(), getText("problems") + String.join("", getFronts().getProblems()));
        }
    }

    /**
     * Begins a campaign.
     *
     * @param staff    who begins it
     * @param key      the key of the front
     * @param invader  the name of the invader, or {@code null} for the faction in the file of the front
     * @param defender the name of the defender, or {@code null} for the faction in the file of the front
     */
    public static void start(String staff, String key, @Nullable String invader, @Nullable String defender) {
        Front front = getFronts().getDescription(key);
        if (front == null) {
            tell(staff, getText("noFront", key));
            return;
        }
        FrontParty invaderParty = findParty(staff, (invader == null) ? front.invader() : invader);
        FrontParty defenderParty = (invaderParty == null) ? null
                                         : findParty(staff, (defender == null) ? front.defender() : defender);
        if (defenderParty == null) {
            return;
        }
        if (invaderParty.isSame(defenderParty)) {
            tell(staff, getText("sameSides", invaderParty.name()));
            return;
        }
        Optional<SFront> campaign = getFronts().start(front, invaderParty, defenderParty, getRules());
        if (campaign.isEmpty()) {
            tell(staff, getText(getFronts().isLocked(key) ? "cannotStartLocked" : "cannotStartRunning", front.name()));
            return;
        }
        announce(staff, getText("started", front.name(), describeSides(campaign.get().getSave()),
              describePlace(campaign.get())));
        getFronts().getRegions().offer(campaign.get());
    }

    private static @Nullable FrontParty findParty(String staff, String name) {
        CampaignMain campaign = CampaignMain.campaignMain;
        if (!name.toLowerCase(Locale.ROOT).startsWith(PLAYER_PREFIX)) {
            // tells the staff itself if there is none
            SHouse faction = campaign.getHouseFromPartialString(name, staff);
            return (faction == null) ? null : new FrontParty(Kind.FACTION, faction.getId(), faction.getName());
        }
        String playerName = name.substring(PLAYER_PREFIX.length()).trim();
        SPlayer player = playerName.isEmpty() ? null : campaign.getPlayer(playerName);
        // a player who was never saved has no number, and bots only exist during a battle
        boolean isUsable = (player != null) && (player.getPlayerId() > 0) && !BotPlayers.isBot(player.getName());
        if (!isUsable) {
            tell(staff, getText("noPlayer", playerName));
            return null;
        }
        return new FrontParty(Kind.PLAYER, player.getPlayerId(), player.getName());
    }

    /**
     * Ends a campaign early.
     *
     * @param staff  who ends it
     * @param key    the key of the front
     * @param result {@code INVADER}, {@code DEFENDER} or {@code DRAW}
     *
     * @throws NoSuchElementException if the result is something else
     */
    public static void end(String staff, String key, String result) {
        FrontSide winner = switch (result.trim().toUpperCase(Locale.ROOT)) {
            case "INVADER" -> FrontSide.INVADER;
            case "DEFENDER" -> FrontSide.DEFENDER;
            case "DRAW" -> null;
            default -> throw new NoSuchElementException(result);
        };
        SFront campaign = findCampaign(staff, key);
        if (campaign == null) {
            return;
        }
        if (!campaign.isRunning()) {
            tell(staff, getText("alreadyEnded", campaign.getFront().name(), describeEnd(campaign.getSave())));
            return;
        }
        campaign.end(winner);
        announce(staff, getText("ended", campaign.getFront().name(), describeSides(campaign.getSave()),
              describeEnd(campaign.getSave())));
    }

    static @Nullable SFront findCampaign(String userName, String key) {
        SFront campaign = getFronts().getCampaign(key);
        if (campaign == null) {
            tell(userName, getText(getFronts().isLocked(key) ? "standsStill" : "noCampaign", key));
        }
        return campaign;
    }

    private static void announce(String staff, String text) {
        CampaignMain.campaignMain.doSendToAllOnlinePlayers(getText("everybody", text), true);
        CampaignMain.campaignMain.doSendModMail("NOTE", getText("staffNote", staff, text));
    }

    private static void tell(String userName, String text) {
        CampaignMain.campaignMain.toUser(text, userName, true);
    }
}
