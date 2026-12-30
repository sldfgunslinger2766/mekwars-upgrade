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

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.Charset;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;

import megamek.logging.MMLogger;

/**
 * Reads and writes the files of the campaign so that a crash, a full disk or an error cannot destroy them.
 * <ul>
 * <li>The new content goes into a second file ({@code .new}), which then takes the place of the old one in a single step.
 * At every moment there is a complete file.</li>
 * <li>The content before the last change stays in a copy ({@code .bak}), which is used if the file is damaged.</li>
 * <li>A damaged file is kept ({@code .damaged}), so that somebody can look at it.</li>
 * </ul>
 * A file is complete if it ends with the end of a line, which has always been written last. Files that were changed with an
 * editor need it too.
 */
public final class SavedFile {
    private static final MMLogger LOGGER = MMLogger.create(SavedFile.class);

    /** The ending of saved files */
    public static final String ENDING = ".dat";
    private static final String BACKUP_ENDING = ".bak";
    private static final String NEW_ENDING = ".new";
    private static final String DAMAGED_ENDING = ".damaged";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    /** What {@link java.io.PrintStream} and {@link java.io.FileReader} use, with which older versions saved and read */
    private static final Charset CHARSET = Charset.defaultCharset();

    /** Windows does not replace a file that a virus scanner is reading, so this is tried again. */
    private static final int REPLACE_ATTEMPTS = 10;
    private static final long REPLACE_PAUSE_MILLISECONDS = 50;

    /** Whoever holds it takes no other lock, so it can be used while other locks are held. */
    private static final Object LOCK = new Object();

    private SavedFile() {}

    /**
     * Replaces the content of a file. If this fails, the file still has its old content.
     *
     * @param file the file, which need not exist, in a folder that exists
     * @param text the complete new content
     *
     * @throws IOException if the content could not be saved
     */
    public static void write(Path file, String text) throws IOException {
        byte[] content = text.getBytes(CHARSET);
        synchronized (LOCK) {
            byte[] oldContent = Files.exists(file) ? Files.readAllBytes(file) : new byte[0];
            if ((oldContent.length > 0) && Arrays.equals(oldContent, content)) {
                // the time shows when a player was last there
                Files.setLastModifiedTime(file, FileTime.fromMillis(System.currentTimeMillis()));
                return;
            }
            if (oldContent.length > 0) {
                replace(getBackup(file), oldContent, false);
            }
            replace(file, content, true);
        }
    }

    /**
     * Reads a file while nobody is writing it.
     *
     * @param file the file
     *
     * @return its content, complete or not
     *
     * @throws IOException if the file cannot be read
     */
    public static byte[] readBytes(Path file) throws IOException {
        synchronized (LOCK) {
            return Files.readAllBytes(file);
        }
    }

    /**
     * Reads a file.
     *
     * @param file the file
     *
     * @return its content
     *
     * @throws DamagedSaveException if the file is empty or its end is missing
     * @throws IOException          if the file cannot be read at the moment
     */
    public static String read(Path file) throws IOException {
        String text = new String(readBytes(file), CHARSET);
        if (text.isBlank() || (text.charAt(0) == '\0')) {
            throw new DamagedSaveException("The file is empty.");
        }
        if (!text.endsWith("\n") && !text.endsWith("\r")) {
            throw new DamagedSaveException("The end of the file is missing. If the file was changed with an editor, add "
                                                 + "an empty line at the end.");
        }
        return text;
    }

    /**
     * Reads a file, or its backup if the file is damaged. The backup then takes the place of the file.
     *
     * @param file the file
     *
     * @return its content
     *
     * @throws DamagedSaveException if the backup is damaged or missing, too. The damaged file has been copied.
     * @throws IOException          if the file cannot be read at the moment
     */
    public static String readOrRestore(Path file) throws IOException {
        try {
            return read(file);
        } catch (DamagedSaveException ex) {
            LOGGER.error("The file {} is damaged: {}", file, ex.getMessage());
            keepDamaged(file);
            String text;
            try {
                text = readBackup(file);
            } catch (IOException backupProblem) {
                ex.addSuppressed(backupProblem);
                throw ex;
            }
            restore(file);
            return text;
        }
    }

    /**
     * Reads the content that a file had before the last change.
     *
     * @param file the file, not its backup
     *
     * @return the content
     *
     * @throws IOException if there is no backup, or it is damaged
     */
    static String readBackup(Path file) throws IOException {
        Path backup = getBackup(file);
        if (Files.notExists(backup)) {
            throw new FileNotFoundException("There is no " + backup);
        }
        return read(backup);
    }

    /**
     * Gives a file the content of its backup. Copy the file with {@link #keepDamaged} first.
     *
     * @param file the file, not its backup
     *
     * @throws IOException if this is not possible
     */
    static void restore(Path file) throws IOException {
        synchronized (LOCK) {
            replace(file, Files.readAllBytes(getBackup(file)), true);
        }
        LOGGER.warn("The backup {} has replaced the damaged file.", getBackup(file));
    }

    /**
     * Copies a damaged file, unless the same version of it was copied before.
     *
     * @param file the file
     *
     * @return the copy
     *
     * @throws IOException if the file cannot be copied
     */
    public static Path keepDamaged(Path file) throws IOException {
        synchronized (LOCK) {
            LocalDateTime time = LocalDateTime.ofInstant(Files.getLastModifiedTime(file).toInstant(),
                  ZoneId.systemDefault());
            Path copy = withEnding(file, "." + TIME.format(time) + DAMAGED_ENDING);
            if (Files.notExists(copy)) {
                Files.copy(file, copy);
            }
            return copy;
        }
    }

    /**
     * Deletes a file and its backup, so that the backup cannot come back later.
     *
     * @param file the file, which need not exist
     *
     * @throws IOException if the file cannot be deleted
     */
    public static void delete(Path file) throws IOException {
        synchronized (LOCK) {
            Files.deleteIfExists(file);
            Files.deleteIfExists(getBackup(file));
        }
    }

    /**
     * @param fileName the name of a file in a folder of the campaign
     *
     * @return {@code true} if the file only exists while another one is written, or was left by a crash
     */
    public static boolean isTemporary(String fileName) {
        return fileName.endsWith(NEW_ENDING);
    }

    static Path getBackup(Path file) {
        return withEnding(file, BACKUP_ENDING);
    }

    private static Path withEnding(Path file, String ending) {
        String name = file.getFileName().toString();
        String start = name.endsWith(ENDING) ? name.substring(0, name.length() - ENDING.length()) : name;
        return file.resolveSibling(start + ending);
    }

    /**
     * Writes a second file and puts it in the place of the first.
     *
     * @param isForced {@code true} to wait until the content is on the disk, in case the computer loses its power
     */
    private static void replace(Path file, byte[] content, boolean isForced) throws IOException {
        Path newFile = file.resolveSibling(file.getFileName() + NEW_ENDING);
        try {
            try (FileChannel channel = FileChannel.open(newFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                  StandardOpenOption.TRUNCATE_EXISTING)) {
                ByteBuffer buffer = ByteBuffer.wrap(content);
                while (buffer.hasRemaining()) {
                    channel.write(buffer);
                }
                if (isForced) {
                    channel.force(true);
                }
            }
            moveOver(newFile, file);
        } catch (IOException ex) {
            try {
                Files.deleteIfExists(newFile);
            } catch (IOException deletionProblem) {
                ex.addSuppressed(deletionProblem);
            }
            throw ex;
        }
    }

    private static void moveOver(Path newFile, Path file) throws IOException {
        for (int attempt = 1; ; attempt++) {
            try {
                Files.move(newFile, file, StandardCopyOption.ATOMIC_MOVE);
                return;
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(newFile, file, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (FileSystemException ex) {
                if (attempt == REPLACE_ATTEMPTS) {
                    throw ex;
                }
                pause(ex);
            }
        }
    }

    private static void pause(FileSystemException problem) throws FileSystemException {
        try {
            Thread.sleep(REPLACE_PAUSE_MILLISECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw problem;
        }
    }
}
