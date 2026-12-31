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
package mekwars.server.campaign.saves;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The content of the file that lists unfinished changes to several files. It has the complete new content of each file, so
 * the changes can be made again after a crash, however many of them were made before.
 */
final class PendingChanges {
    private static final String FIRST_LINE = "MekWars pending changes, format 1";
    private static final String LAST_LINE = "end";
    private static final Path CAMPAIGN = Path.of("campaign");
    private static final int DELETED = -1;

    private PendingChanges() {}

    /**
     * @param changes the new content of each file, {@code null} for one that is deleted
     *
     * @return the content of the file with the changes
     */
    static byte[] encode(Map<Path, byte[]> changes) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeUTF(FIRST_LINE);
            out.writeInt(changes.size());
            for (Map.Entry<Path, byte[]> change : changes.entrySet()) {
                // the same on every system, in case the campaign moves to another one
                out.writeUTF(change.getKey().toString().replace('\\', '/'));
                byte[] content = change.getValue();
                if (content == null) {
                    out.writeInt(DELETED);
                } else {
                    out.writeInt(content.length);
                    out.write(content);
                }
            }
            out.writeUTF(LAST_LINE);
        }
        return bytes.toByteArray();
    }

    /**
     * @param bytes the content of the file with the changes
     *
     * @return the new content of each file, {@code null} for one that is deleted
     *
     * @throws DamagedSaveException if the content is not complete, or names a file outside of the campaign
     */
    static Map<Path, byte[]> decode(byte[] bytes) throws DamagedSaveException {
        Map<Path, byte[]> changes = new LinkedHashMap<>();
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            require(FIRST_LINE.equals(in.readUTF()));
            int count = in.readInt();
            for (int i = 0; i < count; i++) {
                Path file = Path.of(in.readUTF());
                require(!file.isAbsolute() && file.equals(file.normalize()) && file.startsWith(CAMPAIGN));
                int length = in.readInt();
                require((length >= DELETED) && (length <= in.available()));
                changes.put(file, (length == DELETED) ? null : in.readNBytes(length));
            }
            require(LAST_LINE.equals(in.readUTF()) && (in.available() == 0));
        } catch (DamagedSaveException ex) {
            throw ex;
        } catch (IOException | InvalidPathException ex) {
            throw new DamagedSaveException("The list of unfinished changes is not complete.", ex);
        }
        return changes;
    }

    private static void require(boolean condition) throws DamagedSaveException {
        if (!condition) {
            throw new DamagedSaveException("The list of unfinished changes makes no sense.");
        }
    }
}
