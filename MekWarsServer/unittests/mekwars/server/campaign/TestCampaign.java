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

package mekwars.server.campaign;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

import mekwars.common.CampaignData;
import mekwars.server.MWServ;
import mekwars.server.campaign.fronts.Fronts;
import mekwars.server.campaign.operations.OperationManager;

/**
 * A campaign for tests: it has the default settings, keeps the messages to the players, and neither reads nor writes
 * files. It replaces {@link CampaignMain#campaignMain} until it is closed.
 * <p>
 * Methods that this class does not replace are the real ones, and fail where they need state that a constructor of the
 * real campaign sets up. Replace them in the test with the methods of Mockito, on {@link #main()}.
 */
public final class TestCampaign implements AutoCloseable {
    private final CampaignMain previous = CampaignMain.campaignMain;
    private final CampaignMain campaign = mock(CampaignMain.class, CALLS_REAL_METHODS);
    private final Properties options = DefaultTestOptions.create();
    private final CampaignData data = new CampaignData();
    private final MWServ server = mock(MWServ.class);
    private final OperationManager operations = mock(OperationManager.class);
    private final Map<String, SPlayer> players = new HashMap<>();
    private final List<String> messages = new ArrayList<>();

    /** Creates the campaign and makes it the current one. */
    public TestCampaign() {
        doAnswer(call -> options.getProperty(call.getArgument(0), "-1").trim()).when(campaign).getConfig(anyString());
        doAnswer(call -> messages.add(call.getArgument(1) + ": " + call.getArgument(0)))
              .when(campaign).toUser(anyString(), anyString(), anyBoolean());
        doAnswer(call -> messages.add(call.getArgument(0, SHouse.class).getName() + "!: " + call.getArgument(1)))
              .when(campaign).doSendToAllOnlinePlayers(any(SHouse.class), anyString(), anyBoolean());
        doAnswer(call -> messages.add("*: " + call.getArgument(0)))
              .when(campaign).doSendToAllOnlinePlayers(anyString(), anyBoolean());
        doAnswer(call -> messages.add("moderators: " + call.getArgument(1)))
              .when(campaign).doSendModMail(anyString(), anyString());
        doAnswer(call -> messages.add("errors: " + call.getArgument(0)))
              .when(campaign).doSendErrLog(anyString());
        doAnswer(call -> players.get(call.getArgument(0, String.class).toLowerCase(Locale.ROOT)))
              .when(campaign).getPlayer(anyString(), anyBoolean(), anyBoolean());
        doReturn(data).when(campaign).getData();
        doReturn(server).when(campaign).getServer();
        doReturn(operations).when(campaign).getOpsManager();
        doReturn(mock(Fronts.class)).when(campaign).getFronts();
        // tests that depend on chance set the number that they need
        doReturn(0).when(campaign).getRandomNumber(anyInt());
        CampaignMain.campaignMain = campaign;
    }

    /**
     * @return the campaign, whose methods a test can replace
     */
    public CampaignMain main() {
        return campaign;
    }

    /**
     * @return the server, which does nothing
     */
    public MWServ server() {
        return server;
    }

    /**
     * @return the operation manager, which does nothing
     */
    public OperationManager operations() {
        return operations;
    }

    /**
     * Changes a setting of the campaign.
     *
     * @param name  the name of the setting
     * @param value the new value
     *
     * @return this campaign
     */
    public TestCampaign set(String name, Object value) {
        options.setProperty(name, String.valueOf(value));
        return this;
    }

    /**
     * Lets the campaign find a player.
     *
     * @param name   the name of the player
     * @param player the player
     */
    public void addPlayer(String name, SPlayer player) {
        players.put(name.toLowerCase(Locale.ROOT), player);
    }

    /**
     * Creates a player without any state, whom the campaign finds. The test sets up what it needs with Mockito.
     *
     * @param name  the name of the player
     * @param house the faction of the player, who also fights for it
     *
     * @return the player
     */
    public SPlayer mockPlayer(String name, SHouse house) {
        SPlayer player = mock(SPlayer.class);
        when(player.getName()).thenReturn(name);
        when(player.getMyHouse()).thenReturn(house);
        when(player.getHouseFightingFor()).thenReturn(house);
        addPlayer(name, player);
        return player;
    }

    /**
     * Returns what the campaign has sent, in this order. Messages look like {@code Player: text}, those to a faction
     * like {@code Davion!: text}, and those to everybody like {@code *: text}.
     *
     * @return the messages, which a test can clear
     */
    public List<String> messages() {
        return messages;
    }

    /** Brings back the previous campaign. */
    @Override
    public void close() {
        CampaignMain.campaignMain = previous;
    }
}
