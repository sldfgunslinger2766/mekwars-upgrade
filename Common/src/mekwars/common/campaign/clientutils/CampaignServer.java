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

import java.io.IOException;
import java.lang.reflect.Field;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicBoolean;

import megamek.common.Player;
import megamek.common.game.BotHonorReport;
import megamek.common.net.connections.AbstractConnection;
import megamek.common.net.enums.PacketCommand;
import megamek.common.net.events.DisconnectedEvent;
import megamek.common.net.events.PacketReceivedEvent;
import megamek.common.net.listeners.ConnectionListener;
import megamek.common.net.packets.InvalidPacketDataException;
import megamek.common.net.packets.Packet;
import megamek.logging.MMLogger;
import megamek.server.Server;

/**
 * Runs a MegaMek battle of the campaign. MegaMek lets everyone join who reaches the port, and lets everyone in the
 * battle replace or reset it. This server admits only the players whom the campaign server has announced, and their
 * bots, and restricts what they can do.
 * <p>
 * The constructor of the superclass already accepts connections. This class must therefore have no fields of its own
 * that {@link #handle} needs; the {@link CampaignGameManager} has them.
 */
public class CampaignServer extends Server {
    private static final MMLogger LOGGER = MMLogger.create(CampaignServer.class);
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.campaign.clientutils.GameHost");
    /** A player can be here before the campaign server has announced them */
    private static final long ADMISSION_WAIT_MILLIS = 5_000;
    private static final long ADMISSION_CHECK_MILLIS = 100;
    /** Instead of the key of a message, if the player needs none */
    private static final String SILENT = "";

    /**
     * @param password    the password of the game, or an empty text
     * @param port        the port for the players
     * @param gameManager knows what the players may do
     *
     * @throws IOException if the port is not available
     */
    public CampaignServer(String password, int port, CampaignGameManager gameManager) throws IOException {
        super(password, port, gameManager);
        filterPauses();
    }

    /**
     * MegaMek pauses the game for everyone who is connected, even before they have joined, and does not ask
     * {@link #handle}. The only way to prevent it is to put a filter in front of its listener for new connections.
     */
    private void filterPauses() {
        try {
            Field field = Server.class.getDeclaredField("connectionListener");
            field.setAccessible(true);
            field.set(this, new PauseFilter((ConnectionListener) field.get(this)));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            LOGGER.error(exception, "Observers can pause this battle, because MegaMek has changed");
        }
    }

    /** Passes on everything but the pauses of those who may not pause the game. */
    private final class PauseFilter extends ConnectionListener {
        private final ConnectionListener listener;

        private PauseFilter(ConnectionListener listener) {
            this.listener = listener;
        }

        @Override
        public void disconnected(DisconnectedEvent event) {
            listener.disconnected(event);
        }

        @Override
        public void packetReceived(PacketReceivedEvent event) {
            boolean isPause = switch (event.getPacket().command()) {
                case PAUSE, UNPAUSE -> true;
                default -> false;
            };
            int connectionId = event.getConnection().getId();
            Player player = isPause ? getPlayer(connectionId) : null;
            boolean isPending = getPendingConnection(connectionId) != null;
            if (!isPause || ((player != null) && !isPending && !getCampaignGameManager().mayOnlyWatch(player))) {
                listener.packetReceived(event);
            } else if ((player != null) && !isPending) {
                sendServerChat(connectionId, MESSAGES.getString("observer.forbidden"));
            }
        }
    }

    /**
     * @return how long to wait until the campaign server announces a player, in milliseconds
     */
    protected long getAdmissionWait() {
        return ADMISSION_WAIT_MILLIS;
    }

    @Override
    protected void handle(int connectionId, Packet packet) {
        if ((packet == null) || isAllowed(connectionId, packet)) {
            super.handle(connectionId, packet);
        }
    }

    private boolean isAllowed(int connectionId, Packet packet) {
        AbstractConnection newConnection = getPendingConnection(connectionId);
        if (newConnection != null) {
            return switch (packet.command()) {
                case CLIENT_VERSIONS, CLOSE_CONNECTION -> true;
                case CLIENT_NAME -> admit(newConnection, packet);
                default -> {
                    LOGGER.warn("Ignored {} from {}, who has not joined", packet.command(),
                          newConnection.getInetAddress());
                    yield false;
                }
            };
        }
        Player player = getPlayer(connectionId);
        if (player == null) {
            return true;
        }
        if (isHandledForBots(player, packet)) {
            return false;
        }
        String refusal = switch (packet.command()) {
            case LOAD_GAME -> "command.forbidden";
            case CHAT -> findChatRefusal(player, packet);
            case CLOSE_CONNECTION -> null;
            case PLAYER_READY -> findReadyRefusal(player);
            case PLAYER_UPDATE -> {
                if (getCampaignGameManager().mayOnlyWatch(player)) {
                    // the client sends it on its own, so there is nothing to tell; it could change the team
                    yield SILENT;
                }
                yield null;
            }
            default -> getCampaignGameManager().mayOnlyWatch(player) ? "observer.forbidden" : null;
        };
        if (SILENT.equals(refusal)) {
            return false;
        }
        if (refusal != null) {
            LOGGER.info("Refused {} from {}: {}", packet.command(), player.getName(), refusal);
            sendServerChat(connectionId, MESSAGES.getString(refusal));
        }
        return refusal == null;
    }

    /**
     * @return {@code true} if MegaMek must not get the packet
     */
    private boolean isHandledForBots(Player player, Packet packet) {
        CampaignGameManager manager = getCampaignGameManager();
        if (packet.data().length == 0) {
            return false;
        }
        Object content = packet.getObject(0);
        if ((packet.command() == PacketCommand.PRINCESS_DISHONORED) && player.isBot()
                  && (content instanceof BotHonorReport report)) {
            manager.setWithdrawingUnits(player, report.withdrawingUnitIds());
        }
        return (packet.command() == PacketCommand.CHAT) && (content instanceof String text)
                     && manager.handleDefeat(player, text);
    }

    private String findReadyRefusal(Player player) {
        if (!getCampaignGameManager().isNeverAwaited(player)) {
            return null;
        }
        // during the battle the client can send it after every report, so one message in the lounge is enough
        return getGame().getPhase().isLounge() ? "observer.ready" : SILENT;
    }

    private String findChatRefusal(Player player, Packet packet) {
        CampaignGameManager manager = getCampaignGameManager();
        // a second value makes the text look like a message of the server
        if ((packet.data().length > 1) && manager.isObserver(player)) {
            return "command.observer";
        }
        return (packet.getObject(0) instanceof String text) ? manager.findCommandRefusal(player, text) : null;
    }

    private CampaignGameManager getCampaignGameManager() {
        return (CampaignGameManager) getGameManager();
    }

    /** Runs in the thread of the connection, so nobody else has to wait. */
    private boolean admit(AbstractConnection connection, Packet packet) {
        String name;
        boolean isBot;
        String ticket;
        try {
            name = packet.getStringValue(0);
            isBot = packet.getBooleanValue(1);
            // clients of MegaMek itself send none
            ticket = (packet.data().length > 2) ? packet.getStringValue(2) : "";
        } catch (InvalidPacketDataException exception) {
            LOGGER.warn("Refused {}, who has no valid name", connection.getInetAddress());
            connection.close();
            return false;
        }

        long end = System.nanoTime() + (getAdmissionWait() * 1_000_000);
        boolean isAdmitted = isAdmitted(connection, name, isBot, ticket);
        try {
            while (!isAdmitted && (System.nanoTime() < end) && !connection.isClosed()) {
                Thread.sleep(ADMISSION_CHECK_MILLIS);
                isAdmitted = isAdmitted(connection, name, isBot, ticket);
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        if (!isAdmitted) {
            LOGGER.warn("Refused {} from {}: not announced by the campaign server, wrong ticket, or the name is in use",
                  name, connection.getInetAddress());
            connection.close();
        } else if (isBot) {
            getCampaignGameManager().rememberBot(name, getAddress(connection));
        }
        return isAdmitted;
    }

    private boolean isAdmitted(AbstractConnection connection, String name, boolean isBot, String ticket) {
        if (isBot) {
            return getCampaignGameManager().mayBotUse(name, getAddress(connection))
                         && (isLoopback(connection) || isAddressOfFighter(connection));
        }
        boolean isNameInUse = getGame().getPlayersList().stream()
                                    .anyMatch(player -> !player.isGhost() && player.getName().equalsIgnoreCase(name));
        return !isNameInUse && getCampaignGameManager().mayJoin(name, ticket);
    }

    /** Players run their bots on their own computer. */
    private boolean isAddressOfFighter(AbstractConnection botConnection) {
        AtomicBoolean isFound = new AtomicBoolean();
        forEachConnection(connection -> {
            Player player = getPlayer(connection.getId());
            if ((player != null) && !player.isBot() && !getCampaignGameManager().isObserver(player)
                      && getAddress(connection).equals(getAddress(botConnection))) {
                isFound.set(true);
            }
        });
        return isFound.get();
    }

    private static boolean isLoopback(AbstractConnection connection) {
        try {
            // this is always an address, so that nothing is looked up
            return InetAddress.getByName(getAddress(connection)).isLoopbackAddress();
        } catch (UnknownHostException exception) {
            return false;
        }
    }

    /** MegaMek returns the name of the computer, which can be empty, a slash and the address. */
    private static String getAddress(AbstractConnection connection) {
        String address = connection.getInetAddress();
        return address.substring(address.lastIndexOf('/') + 1);
    }
}
