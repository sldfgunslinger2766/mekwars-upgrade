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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import megamek.common.net.enums.PacketCommand;
import megamek.common.net.packets.Packet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests which files a host can write on the computer of a player. */
class BattleClientTest {
    @TempDir
    private Path folder;
    private final BattleClient client = new BattleClient("Hanse", "127.0.0.1", 2346);

    private void receive(String name, Path target) {
        client.handleGameSpecificPacket(new Packet(PacketCommand.SEND_SAVEGAME, name, List.of(1, 2),
              target.toString()));
    }

    private List<String> files() throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(Files::isRegularFile).map(file -> file.getFileName().toString()).toList();
        }
    }

    @Test
    void hostCannotWriteAFileOnItsOwn() throws IOException {
        receive("startup.bat", folder);

        assertEquals(List.of(), files());
    }

    @Test
    void requestedGameGoesWhereThePlayerWantsIt() throws IOException {
        Path other = Files.createDirectory(folder.resolve("other"));
        client.sendChat("/localsave battle " + folder.toString().replace(' ', '|'));

        receive("startup.bat", other);

        assertEquals(List.of("battle.sav.gz"), files());
        assertArrayEquals(new byte[] { 1, 2 }, Files.readAllBytes(folder.resolve("battle.sav.gz")));
    }

    @Test
    void oneRequestIsForOneFile() throws IOException {
        client.sendChat("/localsave battle.sav " + folder.toString().replace(' ', '|'));
        receive("battle.sav.gz", folder);
        Files.delete(folder.resolve("battle.sav.gz"));

        receive("battle.sav.gz", folder);

        assertEquals(List.of(), files());
    }

    @Test
    void otherChatRequestsNothing() throws IOException {
        client.sendChat("Please /localsave battle " + folder.toString().replace(' ', '|'));
        receive("battle.sav.gz", folder);

        assertEquals(List.of(), files());
    }

    @Test
    void windowWaitsForARequestedGameOnly() {
        client.setAwaitingSave(true);
        client.sendChat("/localsave battle");
        assertTrue(client.isAwaitingSave());
        client.setAwaitingSave(false);
        assertFalse(client.isAwaitingSave());
    }

    @Test
    void hostsCannotAskForFiles() {
        assertTrue(BattleClient.isFileRequest(PacketCommand.LOAD_SAVEGAME));
        assertTrue(BattleClient.isFileRequest(PacketCommand.SEND_SAVEGAME));
        assertFalse(BattleClient.isFileRequest(PacketCommand.CHAT));
    }
}
