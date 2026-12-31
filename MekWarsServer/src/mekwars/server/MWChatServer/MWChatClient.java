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

/*
 * MekWars - Copyright (C) 2005
 *
 * Original author - Torren (torren@users.sourceforge.net)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

/*
 * Derived from NFCChat, a GPL chat client/server.
 * Original code can be found @ http://nfcchat.sourceforge.net
 * Our thanks to the original authors.
 */

package mekwars.server.MWChatServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;

import megamek.logging.MMLogger;
import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.MWChatServer.commands.ICommands;

/**
 * This is the representation of a client, on the server side. All the IChatClient interface methods are implemented by
 * constructing a message (with the help of CommandMakerRemote), and queuing it up to be sent to the client.
 *
 * @see CommandMakerRemote
 */
public class MWChatClient implements IConnectionListener, ICommands {
    private static final MMLogger LOGGER = MMLogger.create(MWChatClient.class);

    private final long _connectionTime;
    private final String _host;
    private final InetAddress address;
    protected AbstractConnectionHandler _connectionHandler;
    protected MWChatServer _server;
    protected String _userId;
    private int _accessLevel = IAuthenticator.NONE;
    private boolean authenticated;
    private String _clientVersion;
    private String _key = "";

    private boolean _tunneling = false;

    public MWChatClient(MWChatServer server, Socket socket) throws IOException {
        _server = server;
        _connectionTime = System.currentTimeMillis();
        address = socket.getInetAddress();
        _host = address.getHostAddress();

        // constructing our CH in three steps like this
        // looks ugly, but we do it so all FlashMWChatClient
        // has to override is createConnectionHandler.
        _connectionHandler = createConnectionHandler(socket);
        ((ConnectionHandler) _connectionHandler).init();
    }

    public AbstractConnectionHandler createConnectionHandler(Socket socket) throws IOException {
        return new ConnectionHandler(socket, this);
    }

    public boolean getTunneling() {
        return _tunneling;
    }

    /**
     * Get the time (in milliseconds) when the user logged in
     */
    public long getConnectionTime() {
        return _connectionTime;
    }

    /**
     * Get the access level for this user
     *
     * @see IAuthenticator
     */
    public int getAccessLevel() {
        return _accessLevel;
    }

    /** @return whether this connection has passed password authentication */
    public boolean isAuthenticated() {
        return authenticated;
    }

    /**
     * Set the access level for this user
     */
    public void setAccessLevel(int level) {
        _accessLevel = level;
        authenticated = level != IAuthenticator.NONE;
    }

    /**
     * Get the version of the client
     *
     * @return the version of the client
     */
    public String getClientVersion() {
        return _clientVersion;
    }

    /**
     * Set the version of the client
     *
     * @param version the version
     */
    public void setClientVersion(String version) {
        _clientVersion = version;
        //_connectionHandler.setDeflateable(version.startsWith("1.1"));
    }

    /**
     * Get the host the user is connected from
     */
    public String getHost() {
        return _host;
    }

    /**
     * Get the user's id
     */
    public String getUserId() {
        return _userId;
    }

    /**
     * Set the user's id
     */
    public void setUserId(String userId) {
        if ((userId == null) || userId.equalsIgnoreCase("null")) {
            _userId = null;
            _key = null;
            authenticated = false;
            _accessLevel = IAuthenticator.NONE;
            return;
        }
        // it's possible for this to be called multiple times
        // w/ same userId thanks to the way MWChatServer & auth work.
        if (_userId == null || !_userId.equals(userId)) {
            _userId = userId;
            _key = getKey(userId);
        }
    }

    public static String getKey(String userId) {
        return userId.toLowerCase();
    }

    /**
     * Do not call this method!
     * <p>
     * The proper way to kill a connection is with MWChatServer.SignOff(). Only the MWChatServer should call this.
     */
    public void die() {
        _connectionHandler.shutdown(false);
    }

    /** Called once by the connection when it has ended, for whatever reason. */
    void connectionClosed() {
        _server.connectionClosed(address);
    }

    /**
     * Lets the client send longer messages after it has signed on.
     *
     * @param maximumLength the characters that a message may have
     */
    void setMaximumLineLength(int maximumLength) {
        if (_connectionHandler instanceof ConnectionHandler handler) {
            handler.setMaximumLineLength(maximumLength);
        }
    }

    public MWChatServer getServer() {
        return _server;
    }

    /**
     * from the IConnectionListener interface delegated to CommandProcessorRemote.process()
     *
     * @see CommandProcessorRemote#process
     */
    @Override
    public void incomingMessage(String msg) {
        CommandProcessorRemote.process(msg, this);
    }

    /**
     * from the IConnectionListener interface call signOff on the server
     *
     * @see MWChatServer#signOff
     */
    @Override
    public void socketClosed() {
        // tell the server that the user is gone
        _server.signOff(this);
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void ackSignOn(String myName) {
        if (_connectionHandler == null) {
            System.err.println("connection handler is null");
            return;
        }

        _connectionHandler.queueMessage(CommandMakerRemote.constructSignonAck(myName));
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void connectionLost() {
        // no implementation. if the connection is lost, we can't send a message
        // back
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void ackJoinRoom(String room) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructJoinRoomAck(room));
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void ackPartRoom(String room) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructPartRoomAck(room));
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void messageFromUser(String user, String room, String msg) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructRoomMessage(user, room, msg));
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void roomList(String[] roomList) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructRoomListMessage(roomList));
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void globalUserList(String[] users) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructGlobalUserListMessage(users));
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void roomUserList(String room, String[] users) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructRoomUserListMessage(room, users));
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void userJoinedRoom(String user, String room) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructUserJoinedRoomMessage(user, room));
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void userPartedRoom(String user, String room, boolean signOff) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructUserPartedRoomMessage(user, room, signOff));
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void generalError(String message) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructErrorMessage(message));
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void generalMessage(String message) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructGeneralMessage(message));
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void generalRoomMessage(String room, String message) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructGeneralRoomMessage(room, message));
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void ping(String user, String arg) {
        _connectionHandler.queuePriorityMessage(CommandMakerRemote.constructPing(user, arg));
    }

    /**
     * Construct and queue a message that will be sent back to the client
     */
    public void pong(String user, String arg) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructPong(user, arg));
    }

    /**
     * Create a RoomJoinError message and send it to the client.
     *
     * @param error the error.
     * @param room  the room.
     */
    public void roomJoinError(String error, String room) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructRoomJoinError(error, room));
    }

    /**
     * Create a SignOnError message and send it to the client.
     *
     * @param error the error.
     * @param user  the user.
     */
    public void signOnError(String error, String user) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructSignOnError(error, user));
    }

    /**
     * Create an Error message and send it to the client.
     *
     * @param type the error type.
     * @param arg  anything you'd want to add.
     */
    public void error(String type, String arg) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructError(type, arg));
    }

    /**
     * Create a killed message and send it to the client.
     *
     * @param killer the user that killed this MWChatClient.
     */
    public void killed(String killer, String msg) {
        _connectionHandler.queuePriorityMessage(CommandMakerRemote.constructKilled(killer, msg));
    }

    /**
     * Create an ackkill message and send it to the client. This confirms that this MWChatClient made a kill.
     *
     * @param victim the victim.
     */
    public void ackKill(String victim) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructAckKill(victim));
    }

    /**
     * Send a raw String over the socket.
     */
    public void sendRaw(String s) {
        _connectionHandler.queueMessage(s);
    }

    /**
     * Notify this user that another user has signed on.
     *
     * @param userId the user that signed on.
     */
    public void userSignOn(String userId) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructUserSignOn(userId));
    }

    /**
     * Notify this user that another user has signed off.
     *
     * @param userId the user that signed off.
     */
    public void userSignOff(String userId) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructUserSignOff(userId));
    }

    /**
     * Notify this user that a room was created.
     *
     * @param room the room that was created.
     */
    public void roomCreated(String room) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructRoomCreated(room));
    }

    public String getKey() {
        return _key;
    }

    public void ackMail(String toUser) {
        _connectionHandler.queueMessage(CommandMakerRemote.constructAckMail(toUser));
    }
}
