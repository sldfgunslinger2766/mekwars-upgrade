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
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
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

package mekwars.common.persistence;

import java.io.BufferedReader;
import java.io.EOFException;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import megamek.codeUtilities.MathUtility;

/**
 * Reads the simple {@code name=value} line-oriented text format written by {@link BinWriter}, used to persist
 * fields of common data classes (e.g. save-game / campaign state) to disk.
 * <p>
 * Currently handled value types are: boolean, int, String, and double. Each read call consumes exactly one line
 * from the underlying stream and expects that line's key (the text before {@code '='}) to match the
 * {@code debugName} passed in, which acts both as a field identifier and a sanity check that the reader and writer
 * agree on field order.
 *
 * @author Imi (immanuel.scholz@gmx.de)
 */
public class BinReader {
    private final BufferedReader in;

    /**
     * Wraps {@code in} in a {@link BufferedReader} for line-based reading.
     *
     * @param in the underlying character stream to read {@code name=value} lines from
     */
    public BinReader(Reader in) {
        this.in = new BufferedReader(in);
    }

    /**
     * Reads the next line as an integer field.
     *
     * @param debugName expected field name; must match the key on the next line
     *
     * @return the parsed integer, or {@code 0} if the value is not a number
     */
    public int readInt(String debugName) {
        return MathUtility.parseInt(read(debugName), 0);
    }

    /**
     * Reads the next line from the stream and validates that its {@code key=value} key matches {@code debugName}.
     *
     * @param debugName expected field name; must match the key on the next line
     *
     * @return the raw value portion of the line (everything after the first {@code '='})
     *
     * @throws UncheckedIOException if the stream has ended, reading fails or times out, or the next line is not the
     *                              expected field
     */
    public String read(String debugName) {
        try {
            return readLine(debugName);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Reads the next line as a String field, failing if it cannot be read.
     * <p>
     * Unlike {@link #read(String)}, this throws a checked exception. Use it for network data, where callers read until
     * an exception tells them that the server has stopped sending.
     *
     * @param debugName expected field name; must match the key on the next line
     *
     * @return the value portion of the line (everything after the first {@code '='})
     *
     * @throws EOFException if the stream has ended
     * @throws IOException  if reading fails or times out, or if the next line is not the expected field
     */
    public String readLine(String debugName) throws IOException {
        String line = in.readLine();
        if (line == null) {
            throw new EOFException("Stream ended while reading " + debugName);
        }

        String prefix = debugName + '=';
        if (!line.startsWith(prefix)) {
            throw new IOException("Expected field " + debugName + " but read: " + line);
        }

        return line.substring(prefix.length());
    }

    /**
     * Reads all lines of an answer that does not say how many there are.
     *
     * @param debugName expected field name of every line
     * @param endName   field name of the line that follows the answer; it is read, too
     *
     * @return the value portions of the lines, without the last one; may be empty
     *
     * @throws EOFException if the stream ends before the last line, so that the answer is not complete
     * @throws IOException  if reading fails or times out, or if there is a line of another field
     */
    public List<String> readLines(String debugName, String endName) throws IOException {
        List<String> lines = new ArrayList<>();
        String line;
        while ((line = in.readLine()) != null) {
            if (line.startsWith(endName + '=')) {
                return lines;
            }
            if (!line.startsWith(debugName + '=')) {
                throw new IOException("Expected field " + debugName + " but read: " + line);
            }
            lines.add(line.substring(debugName.length() + 1));
        }
        throw new EOFException("Stream ended after " + lines.size() + " lines of " + debugName);
    }

    /**
     * Reads the next line as a double field.
     *
     * @param debugName expected field name; must match the key on the next line
     *
     * @return the parsed double, or {@code 0.0} if the value is not a number
     */
    public double readDouble(String debugName) {
        return MathUtility.parseDouble(read(debugName), 0.0);
    }

    /**
     * Reads the next line as a boolean field. Any value other than {@code "false"} (case-insensitive), {@code "0"},
     * or empty is treated as {@code true}.
     *
     * @param debugName expected field name; must match the key on the next line
     *
     * @return the parsed boolean
     */
    public boolean readBoolean(String debugName) {
        String string = read(debugName);

        return !string.equalsIgnoreCase("false") && !string.equals("0") && !string.isEmpty();
    }

    /**
     * Closes the underlying input stream.
     */
    public void close() throws IOException {
        in.close();
    }
}
