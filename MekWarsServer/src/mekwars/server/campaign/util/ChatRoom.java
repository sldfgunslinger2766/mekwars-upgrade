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
 * MekWars - Copyright (C) 2009
 *
 * original author: jtighe (torren@users.sourceforge.net)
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

package mekwars.server.campaign.util;

/**
 * A chat room that a player has created, with the names of those who are in it.
 */
public class ChatRoom {

    private java.util.Vector<String> roomList;
    private boolean isPrivate = false;
    private String chatRoomName;
    private String chatRoomOwnerName;

    public ChatRoom(String name, String owner, boolean isPrivate) {
        roomList = new java.util.Vector<String>(10);
        roomList.add(owner.toLowerCase());
        chatRoomOwnerName = owner.toLowerCase();
        this.isPrivate = isPrivate;
        chatRoomName = name;
    }

    public String getRoomName() {
        return chatRoomName;
    }

    public boolean isPrivate() {
        return isPrivate;
    }

    public boolean isOwner(String player) {
        return chatRoomOwnerName.equalsIgnoreCase(player);
    }

    public String getOwnerName() {
        return chatRoomOwnerName;
    }

    public String getRoomList() {
        StringBuffer sb = new StringBuffer("<html>");

        for (String user : roomList) {
            sb.append(user);
            sb.append("<br>");
        }

        sb.append("</html>");

        return sb.toString();
    }

    public java.util.Vector<String> getRoomVector() {
        return roomList;

    }

    public void addPlayer(String player) {
        if (!roomList.contains(player.toLowerCase())) {
            roomList.add(player.toLowerCase());
        }
    }

    public void removePlayer(String player) {
        roomList.remove(player.toLowerCase());
    }
}
