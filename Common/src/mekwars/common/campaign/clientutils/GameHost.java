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
package mekwars.common.campaign.clientutils;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.StringTokenizer;
import java.util.TreeMap;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;

import megamek.common.enums.GamePhase;
import megamek.common.event.*;
import megamek.common.event.board.GameBoardChangeEvent;
import megamek.common.event.board.GameBoardNewEvent;
import megamek.common.event.entity.GameEntityChangeEvent;
import megamek.common.event.entity.GameEntityNewEvent;
import megamek.common.event.entity.GameEntityNewOffboardEvent;
import megamek.common.event.entity.GameEntityRemoveEvent;
import megamek.common.event.player.GamePlayerChangeEvent;
import megamek.common.event.player.GamePlayerChatEvent;
import megamek.common.event.player.GamePlayerConnectedEvent;
import megamek.common.event.player.GamePlayerDisconnectedEvent;
import megamek.common.game.Game;
import megamek.common.units.Entity;
import megamek.common.units.IBuilding;
import megamek.logging.MMLogger;
import megamek.server.Server;
import mekwars.common.MMGame;
import mekwars.common.campaign.Buildings;
import mekwars.common.campaign.battle.BattleFactRecorder;
import mekwars.common.campaign.battle.BattleFacts;
import mekwars.common.campaign.bot.PlayerBots;
import mekwars.common.campaign.clientutils.protocol.CConnector;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.operations.BattleRole;
import mekwars.common.campaign.operations.BattleTicket;
import mekwars.common.campaign.operations.BotSurrenderRule;
import mekwars.common.campaign.operations.GameMasterPermission;
import mekwars.common.campaign.operations.HiddenUnitsLimit;
import mekwars.common.campaign.operations.MapAllowance;
import mekwars.common.commands.IProtCommand;
import mekwars.common.util.RouterPorts;

/**
 * Base class for anything in MekWars that hosts a MegaMek {@link Server} instance and needs to talk back to the MekWars
 * campaign server about the game in progress (e.g. reporting unit destruction/salvage, auto-saving, relaying chat). It
 * implements MegaMek's {@link GameListener} so it can be registered as a listener on the embedded {@link Server}'s
 * {@link megamek.common.game.Game}, and implements {@link IGameHost} so other MekWars code can query host
 * status/permissions without depending on a concrete subclass.
 * <p>
 * Concrete subclasses (e.g. the full GUI client and the headless dedicated host) must supply the abstract hooks
 * ({@link #isKeepingDamage()}, {@link #sendServerGameUpdate()}, {@link #sendGameReport()},
 * {@link #getUser(String)}) and are responsible for actually starting/stopping the embedded {@link #myServer}.
 * <p>
 * Most of the {@link GameListener} callbacks here are unimplemented stubs (see individual methods) — only the handlers
 * that MekWars actually cares about (turn/phase change, entity removal, victory) do real work.
 */
public abstract class GameHost implements GameListener, IGameHost {
    private static final MMLogger LOGGER = MMLogger.create(GameHost.class);
    /** The start of the message that tells the campaign server who gets or loses the role of the game master */
    public static final String GAME_MASTER_REPORT = "GMR";

    /**
     * The username of the account running this host. Public (rather than private/protected) because the RGTS command
     * reaches in directly to set server status — a known hack, not idiomatic encapsulation.
     */
    public String myUsername = "";// public b/c used in RGTS command to set server status. HACK!

    /** Registry of protocol commands ("/..." style commands) this host understands, keyed by command name. */
    protected TreeMap<String, IProtCommand> ProtCommands;

    /** The client-side configuration store (settings loaded from mwconfig.txt). */
    protected IClientConfig Config;

    /** The socket connection wrapper used to talk to the MekWars campaign server. */
    protected CConnector Connector;

    /** The embedded MegaMek game server this host is running, or null if no game is currently hosted. */
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.campaign.clientutils.GameHost");

    protected volatile Server myServer = null;
    /** Opens the port of the hosted game in the router, if the user wants that */
    private final RouterPorts routerPorts = new RouterPorts(Path.of("data", "open-router-ports.txt"));
    /** The port that {@link #openRouterPort} was last asked to open, or 0 */
    private volatile int routerPort = 0;
    /** How many units each side may hide; the campaign server sends it */
    private volatile HiddenUnitsLimit hiddenUnitsLimit = HiddenUnitsLimit.UNLIMITED;
    /** Runs the hosted game, or the last one; {@code null} before the first */
    private volatile CampaignGameManager gameManager;
    /** Whether the campaign server has the result of the battle that was decided last */
    private boolean isResultReported = false;
    /** Notes when the units are crippled or destroyed or leave; {@code null} until it is needed */
    private BattleFactRecorder factRecorder;
    /** Whether the host is about to close */
    private volatile boolean isClosing = false;
    /** {@code true} from the order to restart until it happens */
    private volatile boolean isRestartPlanned = false;
    private static final long TICKET_WAIT_MILLIS = 5_000;
    /** So that two threads cannot both plan a restart; the lock of the host may be held for long */
    private static final Object RESTART_LOCK = new Object();
    /** Time for the last messages to the server before a restart */
    private static final long RESTART_DELAY_MILLIS = 5_000;
    private static final long TICKET_CHECK_MILLIS = 50;
    /** The secrets with which this player joins hosts, by the name of the host in lower case */
    private final Map<String, String> battleTickets = new ConcurrentHashMap<>();
    /** Map of hostname to {@link MMGame} for every MekWars game server known to this host. */
    protected TreeMap<String, MMGame> servers = new TreeMap<>();// hostname,mmgame
    /** Nothing uses this buffer; pass incoming data to {@code doParseDataInput} instead. */
    @Deprecated(since = "0.8.0.0", forRemoval = true)
    protected Vector<String> decodeBuffer = new Vector<>(1, 1);

    /** Template describing the buildings available for the current map/game, used when reporting building state. */
    protected Buildings buildingTemplate = null;

    /** Maximum age, in days, of a saved-game backup file before {@link #purgeOldLogs()} deletes it. */
    protected int savedGamesMaxDays = 30; // max number of days a save game can be before
    // its deleted.

    /** The last game phase observed by {@link #gameTurnChange(GameTurnChangeEvent)}, used to detect phase changes. */
    protected GamePhase currentPhase = GamePhase.DEPLOYMENT;
    /** Number of turns that have elapsed in the currently hosted game. */
    protected int turn = 0;

    /**
     * {@link GameListener} callback for a player connecting to the embedded MegaMek server. Currently unimplemented
     * (no-op stub) — MekWars does not react to this event directly.
     */
    @Override
    public void gamePlayerConnected(GamePlayerConnectedEvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * {@link GameListener} callback for a player disconnecting from the embedded MegaMek server. Currently
     * unimplemented (no-op stub).
     */
    @Override
    public void gamePlayerDisconnected(GamePlayerDisconnectedEvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * {@link GameListener} callback for a change to a player's game-side state (team, color, etc.). Currently
     * unimplemented (no-op stub).
     */
    @Override
    public void gamePlayerChange(GamePlayerChangeEvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * {@link GameListener} callback for in-game chat sent through the MegaMek server. Currently unimplemented (no-op
     * stub); MekWars chat is instead routed through {@link #sendChat(String)}/{@link #serverSend(String)}.
     */
    @Override
    public void gamePlayerChat(GamePlayerChatEvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * {@link GameListener} callback fired when the game advances to a new turn. On the very first turn (turn 0) this
     * reports the host as "Running" to the campaign server. On subsequent turns, if the "paranoid_autosave" game option
     * is enabled and the game phase has changed since the last check, it triggers a full server game update via
     * {@link #sendServerGameUpdate()}. {@link #turn} is incremented unconditionally on every call (including the very
     * first) as long as {@link #myServer} is non-null.
     */
    @Override
    public void gameTurnChange(GameTurnChangeEvent e) {
        if (myServer != null) {

            if (turn == 0) {
                serverSend(String.format("SHS|%s|Running", getUsername()));
            } else if ((myServer.getGame().getPhase() != currentPhase) &&
                             myServer.getGame().getOptions().booleanOption("paranoid_autosave")) {
                sendServerGameUpdate();
                currentPhase = myServer.getGame().getPhase();
            }

            turn += 1;

        }
    }

    /**
     * Callback fired when the game phase changes (note: unlike the other listener callbacks in this class, this one is
     * not marked {@code @Override} in the source, though it is still invoked by the same event-dispatch mechanism).
     * Always sends a full server game update via {@link #sendServerGameUpdate()} — this is the main auto-reporting
     * hook, since reporting phases are when unit deaths/destruction become visible. Any exception raised while
     * reporting is caught and logged rather than propagated.
     * <p>
     * When the battle begins, this also prepares the deployment of hidden units; see {@link HiddenDeployment}.
     */
    public void gamePhaseChange(GamePhaseChangeEvent e) {
        if (e.getNewPhase().isVictory()) {
            setResultReported(false);
        }
        if ((myServer != null) && e.getNewPhase().isExchange()) {
            // the players have left the lounge, and MegaMek has not planned the deployment yet
            prepareHiddenUnits();
            if (gameManager != null) {
                gameManager.revokeInvalidGameMaster();
            }
        }
        reportFacts(e);
        try {

            /*
             * Reporting phases show deaths - units that try to stand and blow their ammo, units that have ammo
             * explode from the head, etc. This is also an opportune time to correct issues with the gameRemoveEntity
             * ISU's. Removals happen ASAP, even if the removal condition and final condition of the unit are
             * different (i.e. - remove on Engine crits even when a CT core comes later in the round).
             */
            if (myServer != null) {
                sendServerGameUpdate();
            }

        }// end try
        catch (Exception ex) {
            LOGGER.error(ex, "Error reporting game: {}", ex.getMessage());
        }
    }

    private synchronized BattleFactRecorder getFactRecorder() {
        if (factRecorder == null) {
            factRecorder = new BattleFactRecorder();
        }
        return factRecorder;
    }

    /** Tells the campaign server what has happened to the units in the phase that has ended. */
    private void reportFacts(GamePhaseChangeEvent event) {
        Server server = myServer;
        if ((server == null) || !(server.getGame() instanceof Game game)) {
            return;
        }
        try {
            getFactRecorder().changePhase(game, event.getOldPhase(), event.getNewPhase())
                  .ifPresent(facts -> serverSend(facts.toMessage()));
        } catch (RuntimeException exception) {
            // the battle must go on
            LOGGER.error(exception, "Unable to report the facts of the battle");
        }
    }

    /**
     * @param limit how many units each side may hide in the battle on this host
     */
    public void setHiddenUnitsLimit(HiddenUnitsLimit limit) {
        hiddenUnitsLimit = limit;
    }

    /**
     * Creates what runs a new game. Nobody can be its game master until the campaign server permits it.
     *
     * @return the game manager for the new game
     */
    protected CampaignGameManager createGameManager() {
        gameManager = new CampaignGameManager((playerName, isGameMaster) -> {
            LOGGER.info("Game master {}: {}", playerName, isGameMaster);
            serverSend(String.format("%s|%s|%s", GAME_MASTER_REPORT, playerName, isGameMaster));
        });
        return gameManager;
    }

    /**
     * @param permission whether a player may become the game master in the battle on this host
     */
    public void setGameMasterPermission(GameMasterPermission permission) {
        CampaignGameManager manager = gameManager;
        if (manager != null) {
            manager.setGameMasterPermission(permission);
        }
    }

    /**
     * @param rule when bots may give up the battle on this host
     */
    public void setBotSurrenderRule(BotSurrenderRule rule) {
        CampaignGameManager manager = gameManager;
        if (manager != null) {
            manager.setBotSurrenderRule(rule);
        }
    }

    /**
     * @param role what a player may do in the battle on this host
     */
    public void setBattleRole(BattleRole role) {
        CampaignGameManager manager = gameManager;
        if (manager != null) {
            manager.setBattleRole(role);
        }
    }

    /**
     * @param allowance how many new maps a player may ask for in the battle on this host
     */
    public void setMapAllowance(MapAllowance allowance) {
        CampaignGameManager manager = gameManager;
        if (manager != null) {
            manager.setMapAllowance(allowance);
        }
    }

    /**
     * @param ticket the secret with which this player joins the battle on a host
     */
    public void setBattleTicket(BattleTicket ticket) {
        battleTickets.put(ticket.hostName().toLowerCase(Locale.ROOT), ticket.ticket());
    }

    /**
     * Forgets the ticket for a host. Call this before joining, because a restarted campaign server has new tickets.
     *
     * @param hostName the name of the host
     */
    protected void clearBattleTicket(String hostName) {
        battleTickets.remove(hostName.toLowerCase(Locale.ROOT));
    }

    /**
     * Waits a moment for the campaign server, which sends the ticket when the player joins the host.
     *
     * @param hostName the name of the host
     *
     * @return the secret for this host, or an empty text if none arrived
     *
     * @throws InterruptedException if the thread is interrupted
     */
    public String awaitBattleTicket(String hostName) throws InterruptedException {
        String key = hostName.toLowerCase(Locale.ROOT);
        long end = System.nanoTime() + (TICKET_WAIT_MILLIS * 1_000_000);
        while (!battleTickets.containsKey(key) && (System.nanoTime() < end)) {
            Thread.sleep(TICKET_CHECK_MILLIS);
        }
        return battleTickets.getOrDefault(key, "");
    }

    /**
     * Starts a new battle, which only the players can join whom the campaign server announces.
     *
     * @param password the password of the game, or an empty text
     * @param port     the port for the players
     *
     * @return the server of the battle
     *
     * @throws IOException if the port is not available
     */
    protected Server createServer(String password, int port) throws IOException {
        setResultReported(false);
        return new CampaignServer(password, port, createGameManager());
    }

    /** Gets ready to open ports in the router. Call this at the start, after the settings are read. */
    protected void prepareRouterPorts() {
        routerPorts.prepareLater(isOpeningRouterPorts());
    }

    private boolean isOpeningRouterPorts() {
        return Config.isParam("UPNP");
    }

    /**
     * Opens the port of a hosted game in the router, if the setting UPNP is on. This returns at once; the user gets a
     * message later.
     *
     * @param port the port of the game
     */
    protected void openRouterPort(int port) {
        if (!isOpeningRouterPorts()) {
            return;
        }
        routerPort = port;
        routerPorts.openLater(port).thenAcceptAsync(result -> {
            LOGGER.info("Port {} in the router: {}", port, result);
            showHostMessage(String.format(MESSAGES.getString("routerPort." + result), port));
            if (result.isOpen()) {
                String address = routerPorts.getExternalAddress();
                if ((address != null) && !RouterPorts.isPublic(address)) {
                    LOGGER.warn("The router has no address of its own in the internet, but {}", address);
                    showHostMessage(String.format(MESSAGES.getString("routerPort.notPublic"), port));
                }
            }
        });
    }

    /** Closes the port of the hosted game in the router, if {@link #openRouterPort} opened it. */
    protected void closeRouterPort() {
        int port = routerPort;
        routerPort = 0;
        if (port != 0) {
            routerPorts.closeLater(port);
        }
    }

    /**
     * Tells the user something about the hosted game. Hosts without a window only have the log.
     *
     * @param message the message
     */
    protected void showHostMessage(String message) {
        LOGGER.info(message);
    }

    private void prepareHiddenUnits() {
        try {
            hideUnits();
            for (Entity unit : HiddenDeployment.prepare((Game) myServer.getGame(), hiddenUnitsLimit)) {
                String text = MESSAGES.getString("hiddenUnits.limit." + hiddenUnitsLimit.type());
                myServer.sendServerChat(unit.getOwnerId(), String.format(text, unit.getDisplayName(),
                      hiddenUnitsLimit.value()));
            }
        } catch (RuntimeException exception) {
            LOGGER.error(exception, "Unable to prepare the hidden units");
        }
    }

    /**
     * Hides units of a bot that plays on this host, when the battle begins. Players hide their units themselves, in the
     * lounge.
     */
    protected void hideUnits() {}

    /**
     * Restarts this program in a few seconds, in a thread of its own. The caller can hold the lock of this host, which
     * must not be kept for that long. Does nothing if a restart is planned already.
     *
     * @param restart ends this program and starts it again; returns only if that fails
     */
    public void planRestart(Runnable restart) {
        planRestart(restart, RESTART_DELAY_MILLIS);
    }

    void planRestart(Runnable restart, long delayMillis) {
        synchronized (RESTART_LOCK) {
            if (isRestartPlanned) {
                return;
            }
            isRestartPlanned = true;
        }
        Thread.ofPlatform().name("Restart").start(() -> {
            try {
                Thread.sleep(delayMillis);
                restart.run();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } finally {
                // only reached if this program goes on
                isRestartPlanned = false;
            }
        });
    }

    /**
     * @return {@code true} if this program restarts in a few seconds and takes no more commands
     */
    public boolean isRestartPlanned() {
        return isRestartPlanned;
    }

    /**
     * {@link GameListener} callback for a textual game report becoming available. Currently unimplemented (no-op stub);
     * MekWars instead builds its own report via {@link #sendGameReport()}.
     */
    @Override
    public void gameReport(GameReportEvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * {@link GameListener} callback fired when the MegaMek game ends. Currently unimplemented (no-op stub); note this
     * is distinct from {@link #gameVictory(PostGameResolution)}, which is where MekWars actually reacts to the game
     * concluding.
     */
    @Override
    public void gameEnd(GameEndEvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * {@link GameListener} callback fired when a new game board is loaded. Currently unimplemented (no-op stub).
     */
    @Override
    public void gameBoardNew(GameBoardNewEvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * {@link GameListener} callback fired when the game board changes (e.g. terrain/building damage). Currently
     * unimplemented (no-op stub).
     */
    @Override
    public void gameBoardChanged(GameBoardChangeEvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * {@link GameListener} callback fired when the game's rule options/settings change. Currently unimplemented (no-op
     * stub).
     */
    @Override
    public void gameSettingsChange(GameSettingsChangeEvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * {@link GameListener} callback fired for a map-related query from the server. Currently unimplemented (no-op
     * stub).
     */
    @Override
    public void gameMapQuery(GameMapQueryEvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * {@link GameListener} callback fired when a new entity (unit) is added to the game. Currently unimplemented (no-op
     * stub).
     */
    @Override
    public void gameEntityNew(GameEntityNewEvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * {@link GameListener} callback fired when a new off-board entity (e.g. off-board artillery) is added to the game.
     * Currently unimplemented (no-op stub).
     */
    @Override
    public void gameEntityNewOffboard(GameEntityNewOffboardEvent arg0) {
        // TODO Auto-generated method stub

    }

    /*
     * When an entity is removed from play, check the reason. If the unit is ejected, captured or devastated and the
     * player is involved in the game at hand, report the removal to the server. The server stores these reports in
     * pilotTree and deathTree to auto-resolve games after a player disconnects. NOTE: This sends the first possible
     * removal condition, which means that a unit which is simultaneously head killed and then CT cored will show as
     * salvageable.
     */

    /**
     * {@link GameListener} callback fired whenever an entity leaves play (destroyed, ejected, captured, fled, etc.).
     * Skips reporting for units of the bot of a player, which the campaign does not know. For every other removal, it serializes
     * the entity's in-progress status (see {@link SerializeEntity#serializeEntity}) and sends it to the campaign server
     * as an "IPU" (in-progress update) command via {@link #serverSend(String)}. See the caveat above: because only the
     * first removal condition is reported, a unit that is both head-killed and later CT-cored in the same resolution
     * can be reported as merely "salvageable".
     *
     * @param e the removal event, including the removed entity and its removal condition
     */
    public void gameEntityRemove(GameEntityRemoveEvent e) {
        // only send if the player is actually involved in the game

        // get the entity
        Entity removedE = e.getEntity();
        try {
            getFactRecorder().remove(removedE);
        } catch (RuntimeException exception) {
            LOGGER.error(exception, "Unable to note the removal of {}", removedE.getDisplayName());
        }
        if (PlayerBots.isBotOfPlayer(removedE.getOwner())) {
            return;
        }

        String toSend = SerializeEntity.serializeEntity(removedE, true, false, isKeepingDamage());
        serverSend(String.format("IPU|%s", toSend));
    }

    /**
     * {@link GameListener} callback fired when an entity's state changes (e.g. movement, damage). Currently
     * unimplemented (no-op stub).
     */
    @Override
    public void gameEntityChange(GameEntityChangeEvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * {@link GameListener} callback fired when a new game action (e.g. attack, movement) is submitted. Currently
     * unimplemented (no-op stub).
     */
    @Override
    public void gameNewAction(GameNewActionEvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * {@link IGameHost}/{@link GameListener} callback fired when the server requests feedback from a client (Client
     * Feedback Request). Currently unimplemented (no-op stub) at this level; subclasses that need to respond to CFRs
     * must override this.
     */
    @Override
    public void gameClientFeedbackRequest(GameCFREvent arg0) {
        // TODO Auto-generated method stub

    }

    /**
     * @return whether units of this host's campaign keep their damage after a battle, so that the reports must contain it.
     *       Must be supplied by subclasses.
     */
    protected abstract boolean isKeepingDamage();

    /**
     * Encodes and sends a raw command string to the campaign server over {@link #Connector}. The message is
     * Base64-encoded (see {@link CConnector#encode(String)}) and wrapped in the protocol's "comm" envelope. Any
     * exception during sending is caught and logged rather than propagated (a send failure is silently swallowed from
     * the caller's perspective).
     *
     * @param s the raw command payload to send
     */
    public void serverSend(String s) {
        try {
            Connector.send(String.format("%scomm\t%s", IClient.PROTOCOL_PREFIX, CConnector.encode(s)));
        } catch (Exception e) {
            LOGGER.error(e, "Error sending to server: {}", e.getMessage());
        }
    }

    /**
     * Builds and sends a full game-state update to the campaign server (used for auto-saving/reporting on turn and
     * phase changes). Must be supplied by subclasses.
     */
    protected abstract void sendServerGameUpdate();

    /**
     * {@link GameListener} callback fired when the game ends in victory. Triggers the final game report via
     * {@link #reportResult()} and logs that the game has ended.
     */
    @Override
    public void gameVictory(PostGameResolution event) {
        reportResult();
        LOGGER.info("GAME END");
    }

    /** Sends the result of the battle to the campaign server, unless it has it already. */
    protected void reportResult() {
        if (setResultReported(true)) {
            return;
        }
        try {
            // once more, because the connection can have been lost in between
            BattleFacts facts = getFactRecorder().getAll();
            if (facts != null) {
                serverSend(facts.toMessage());
            }
            sendGameReport();
        } catch (RuntimeException exception) {
            // it can be tried again before the host closes
            setResultReported(false);
            throw exception;
        }
    }

    /**
     * Sends the result of a battle that is decided but not reported yet. MegaMek reports it only when all players have
     * left the screen with the result, so closing the host before that would lose it. Call this before the host closes.
     */
    protected void reportBeforeClosing() {
        Server server = myServer;
        if ((server == null) || !server.getGame().getPhase().isVictory()) {
            return;
        }
        isClosing = true;
        try {
            reportResult();
        } catch (RuntimeException exception) {
            LOGGER.error(exception, "Unable to report the result of the battle");
        } finally {
            isClosing = false;
        }
    }

    /**
     * @return {@code true} if the host is about to close, so that it must not restart after its report
     */
    protected boolean isClosing() {
        return isClosing;
    }

    /**
     * @return the previous value
     */
    private synchronized boolean setResultReported(boolean isReported) {
        boolean wasReported = isResultReported;
        isResultReported = isReported;
        return wasReported;
    }

    /**
     * Builds and sends the end-of-game report (kills, salvage, etc.) to the campaign server. Must be supplied by
     * subclasses.
     */
    protected abstract void sendGameReport();

    /**
     * @return true if the current user ({@link #getUsername()}) has a user level of 200 or higher, the convention this
     *       codebase uses for "administrator".
     */
    @Override
    public boolean isAdmin() {
        return getUser(getUsername()).getUserLevel() >= 200;
    }

    /**
     * @return true if the current user ({@link #getUsername()}) has a user level of 100 or higher, the convention this
     *       codebase uses for "moderator or above" (admins also satisfy this check).
     */
    @Override
    public boolean isMod() {
        return getUser(getUsername()).getUserLevel() >= 100;
    }

    /**
     * @return the username of the account running this host (see {@link #myUsername}).
     */
    @Override
    public String getUsername() {
        return myUsername;
    }

    /**
     * Looks up a user by name. Must be supplied by subclasses, which typically hold the authoritative user list.
     *
     * @param name the username to look up
     *
     * @return the matching user, or an implementation-defined result (e.g. null) if not found
     */
    protected abstract IClientUser getUser(String name);

    /**
     * @return the number of buildings still standing on the current game board, counted by exhausting the board's
     *       building enumeration.
     */
    public int getBuildingsLeft() {
        Enumeration<IBuilding> buildings = myServer.getGame().getBoard().getBuildings();
        int buildingCount = 0;
        while (buildings.hasMoreElements()) {
            buildings.nextElement();
            buildingCount++;
        }
        return buildingCount;
    }

    /**
     * Deletes saved-game backup files under {@code ./logs/backup} that are older than {@link #savedGamesMaxDays}. Does
     * nothing if the backup directory does not exist. Note: despite the variable name {@code daysInSeconds}, the value
     * computed is actually in milliseconds (days * 24 * 60 * 60 * 1000), which matches {@link File#lastModified()}'s
     * millisecond epoch time — the name is simply misleading, not a bug. Deletion failures for individual files are
     * caught and logged, not propagated.
     */
    public void purgeOldLogs() {

        long daysInSeconds = ((long) savedGamesMaxDays) * 24 * 60 * 60 * 1000;

        File saveFiles = new File("./logs/backup");
        if (!saveFiles.exists()) {
            return;
        }
        File[] fileList = saveFiles.listFiles();
        if (fileList != null) {
            for (File savedFile : fileList) {
                long lastTime = savedFile.lastModified();
                if (savedFile.exists()
                          && savedFile.isFile()
                          && (lastTime < (System.currentTimeMillis() - daysInSeconds))) {
                    try {
                        LOGGER.info(String.format("Purging File: %s Time: %s purge Time: %s",
                              savedFile.getName(),
                              lastTime,
                              System.currentTimeMillis() -
                                    daysInSeconds));
                        savedFile.delete();
                    } catch (Exception ex) {
                        LOGGER.error(ex, "Error trying to delete these files! {}", savedFile.getName());
                    }
                }
            }
        }
    }

    /**
     * Reads the local {@code ./mmconf/gameoptions.xml} file line by line, joins the lines with "#" separators, and
     * sends the resulting blob to the campaign server as a "servergameoptions" campaign chat command (via
     * {@link #sendChat(String)}), so the server can record what game options this host is using. Read failures are
     * caught and logged; on failure the (possibly partial or empty) packet built so far is still sent.
     */
    public void sendGameOptionsToServer() {
        StringBuilder packet = new StringBuilder();

        try {
            FileInputStream gameOptionsFile = new FileInputStream("./mmconf/gameoptions.xml");
            BufferedReader gameOptions = new BufferedReader(new InputStreamReader(gameOptionsFile));

            while (gameOptions.ready()) {
                packet.append(gameOptions.readLine()).append("#");
            }
            gameOptions.close();
            gameOptionsFile.close();
        } catch (Exception ex) {
            LOGGER.error(ex, "Error sending game options to the server: {}", ex.getLocalizedMessage());
        }

        sendChat(String.format("%sc servergameoptions#%s", IClient.CAMPAIGN_PREFIX, packet));
    }

    /**
     * Sends a (possibly multi-line) chat/command string to the server, one line at a time, via
     * {@link #serverSend(String)} wrapped in a "CH|" (chat) command. Splits on newlines using a {@link StringTokenizer}
     * to support multi-line input; blank/whitespace-only lines are silently dropped and not sent.
     *
     * @param s the chat text or command string to send, possibly containing embedded newlines
     */
    public void sendChat(String s) {
        // Sends the content of the Chatfield to the server
        // We need the StringTokenizer to enable Mulitline comments
        StringTokenizer st = new StringTokenizer(s, "\n");

        while (st.hasMoreElements()) {
            String str = (String) st.nextElement();
            // don't send empty lines
            if (!str.trim().isEmpty()) {
                serverSend(String.format("CH|%s", str));
            }
        }
    }

    /**
     * @return the map of hostname to {@link MMGame} for every MekWars game server known to this host.
     */
    public TreeMap<String, MMGame> getServers() {
        return servers;
    }

    /**
     * HTML-escapes a chat string so that raw HTML tags cannot be injected into the client's chat display (an XSS
     * safeguard). As a special case, strings already containing a MekWars-generated {@code <a href="MEKINFO"} link
     * (used for clickable unit-info links in chat) are returned unescaped, so that internal MekWars markup keeps
     * working. Otherwise escapes {@code &}, {@code <}, and {@code >} via {@link #doEscapeString}.
     *
     * @param str the raw string to escape
     *
     * @return the escaped string, or the original string unchanged if it contains a MEKINFO link
     */
    public String doEscape(String str) {

        if (str.contains("<a href=\"MEKINFO")) {
            return str;
        }

        // This function removes HTML Tags from the Chat, so no code may harm
        // anyone
        str = doEscapeString(str, '&', "&amp;");
        str = doEscapeString(str, '<', "&lt;");
        str = doEscapeString(str, '>', "&gt;");
        return str;
    }

    /**
     * Recursively replaces every occurrence of a single character in a string with a replacement string. Implemented
     * via recursion on the substring following each match rather than iteration, so very long strings with many matches
     * could in principle risk deep recursion/stack growth.
     *
     * @param t         the string to search
     * @param character the character (as an int code point) to replace
     * @param replace   the replacement string to substitute for each occurrence
     *
     * @return a new string with all occurrences replaced
     */
    public String doEscapeString(String t, int character, String replace) {

        // find all occurrences of character in t and replace them with replacement
        int pos = t.indexOf(character);
        if (pos != -1) {
            String res = "";
            if (pos > 0) {
                res += t.substring(0, pos);
            }
            res += replace;
            res += doEscapeString(t.substring(pos + 1), character, replace);
            return res;
        }
        return t;
    }

    /**
     * @return the {@link CConnector} used to communicate with the campaign server.
     */
    public CConnector getConnector() {
        return Connector;
    }
}
