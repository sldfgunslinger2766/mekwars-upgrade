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

import java.io.File;
import java.util.concurrent.TimeUnit;

import megamek.MMConstants;
import megamek.client.Client;
import megamek.client.ui.clientGUI.ClientGUI;
import megamek.common.net.enums.PacketCommand;
import megamek.common.net.packets.Packet;
import megamek.logging.MMLogger;

/**
 * Takes part in a battle on the host of another player, whom it does not trust. MegaMek's own client saves every file
 * that a host sends, under any name and in any folder that the host wants. This one accepts a saved game only if the
 * player has asked for it, and only under the name and in the folder that the player has chosen.
 */
public class BattleClient extends Client {
    private static final MMLogger LOGGER = MMLogger.create(BattleClient.class);
    /** The window of the battle stays open until a saved game arrives, which a host can refuse */
    private static final long SAVE_WAIT_NANOS = TimeUnit.SECONDS.toNanos(30);

    /** Where the player wants the next saved game, or {@code null} if the player has not asked for one */
    private volatile File requestedSave;
    private volatile long requestTime;
    /** Proves to the host that this is the player whom the campaign server has announced */
    private volatile String ticket = "";

    /**
     * @param name the name of the player
     * @param host the address of the host
     * @param port the port of the host
     */
    public BattleClient(String name, String host, int port) {
        super(name, host, port);
    }

    /**
     * @param ticket the secret of the campaign server for this player and this host. Set it before connecting.
     */
    public void setTicket(String ticket) {
        this.ticket = ticket;
    }

    @Override
    protected void send(Packet packet) {
        if (packet.command() == PacketCommand.CLIENT_NAME) {
            super.send(new Packet(PacketCommand.CLIENT_NAME, packet.getObject(0), packet.getObject(1), ticket));
        } else {
            super.send(packet);
        }
    }

    /**
     * @param command what a host sends
     *
     * @return {@code true} if a client must not obey, because it would write or send files
     */
    public static boolean isFileRequest(PacketCommand command) {
        return (command == PacketCommand.SEND_SAVEGAME) || (command == PacketCommand.LOAD_SAVEGAME);
    }

    @Override
    public void sendChat(String message) {
        String[] words = message.split("\\s+");
        if (words[0].equals(ClientGUI.CG_CHAT_COMMAND_LOCAL_SAVE)) {
            String name = (words.length > 1) ? words[1] : MMConstants.DEFAULT_SAVEGAME_NAME;
            // the windows of MegaMek replace spaces, which the command cannot have
            String folder = (words.length > 2) ? words[2].replace('|', ' ') : MMConstants.SAVEGAME_DIR;
            requestTime = System.nanoTime();
            requestedSave = new File(folder, getSaveName(name));
        }
        super.sendChat(message);
    }

    private static String getSaveName(String requestedName) {
        String name = new File(requestedName).getName();
        if (name.endsWith(MMConstants.SAVE_FILE_GZ_EXT)) {
            return name;
        }
        boolean isComplete = name.endsWith(MMConstants.SAVE_FILE_EXT);
        return name + (isComplete ? MMConstants.GZ_FILE_EXT : MMConstants.SAVE_FILE_GZ_EXT);
    }

    @Override
    public boolean isAwaitingSave() {
        return super.isAwaitingSave() && ((System.nanoTime() - requestTime) < SAVE_WAIT_NANOS);
    }

    @Override
    protected boolean handleGameSpecificPacket(Packet packet) {
        if (!isFileRequest(packet.command())) {
            return super.handleGameSpecificPacket(packet);
        }
        File save = requestedSave;
        if ((packet.command() != PacketCommand.SEND_SAVEGAME) || (save == null)) {
            LOGGER.warn("Ignored {} from the host, which the player has not asked for", packet.command());
            return true;
        }
        requestedSave = null;
        return super.handleGameSpecificPacket(new Packet(PacketCommand.SEND_SAVEGAME, save.getName(),
              packet.getObject(1), save.getParent()));
    }
}
