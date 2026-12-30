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
 * Original author - Nathan Morris (urgru@users.sourceforge.net)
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

package mekwars.server.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.zip.ZipOutputStream;

import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.saves.SavedFile;

/**
 * Automatic Backup class to allow the Server Operators to keep backups of data files such as faction.dat planets.dat
 * and the playerfiles.
 * <p>
 * The files of the campaign are few and belong together, so {@link #run()} archives them while the campaign stands
 * still. The {@code data} folder has tens of thousands of files and takes minutes: a thread of its own archives it
 * while the campaign goes on.
 *
 * @author Torren (Jason Tighe) 8.4.05
 */
public class AutomaticBackup extends Thread {
    private static final MMLogger LOGGER = MMLogger.create(AutomaticBackup.class);
    private static final Path BACKUP_FOLDER = Path.of("campaign", "backup");
    /** Ending of an archive that is not complete yet. */
    private static final String INCOMPLETE = ".part";
    /** The thread that archives the {@code data} folder, or {@code null} before the first backup. */
    private static Thread dataBackup;

    String dateTime = "";
    String factionZipFileName = "";
    String planetZipFileName = "";
    String playerZipFileName = "";
    String dataZipFileName = "";
    String dateTimeFormat = "yyyy.MM.dd.HH.mm";
    java.io.FileOutputStream out;
    java.util.zip.ZipOutputStream zipFile;
    long time;

    public AutomaticBackup(long time) {
        super("Automatic Backup");
        this.time = time;
    }


    /**
     * Archives the files of the campaign if it is time to, then starts the backup of the {@code data} folder, which goes
     * on after this method has returned.
     */
    @Override
    public void run() {

        if (this.time < 1) {return;}

        long backupHours = Long.parseLong(CampaignMain.campaignMain.getConfig("AutomaticBackupHours")) *
                                 3600000; //hour in ms
        long lastBackup = Long.parseLong(CampaignMain.campaignMain.getConfig("LastAutomatedBackup"));

        if (lastBackup > time - backupHours) {return;}

        LOGGER.info("Archiving Started at " + time);
        CampaignMain.campaignMain.setArchiving(true);

        java.text.SimpleDateFormat sDF = new java.text.SimpleDateFormat(dateTimeFormat);
        java.util.Date date = new java.util.Date(time);

        java.io.File folder = new java.io.File("./campaign/backup");

        if (!folder.exists()) {folder.mkdir();}

        dateTime = sDF.format(date);

        factionZipFileName = "./campaign/backup/factions" + dateTime + ".zip";
        planetZipFileName = "./campaign/backup/planets" + dateTime + ".zip";
        playerZipFileName = "./campaign/backup/players" + dateTime + ".zip";
        dataZipFileName = "./campaign/backup/data" + dateTime + ".zip";

        try {
            out = new java.io.FileOutputStream(factionZipFileName);
            zipFile = new java.util.zip.ZipOutputStream(out);
            zipBackupFactions();
            zipFile.close();
        } catch (Exception ex) {
            LOGGER.error("Unable to create factions zip file");
            LOGGER.error(ex, "");
        }

        try {
            out = new java.io.FileOutputStream(planetZipFileName);
            zipFile = new java.util.zip.ZipOutputStream(out);
            zipBackupPlanets();
            zipFile.close();
        } catch (Exception ex) {
            LOGGER.error("Unable to create planets zip file");
            LOGGER.error(ex, "");
        }
        try {
            out = new java.io.FileOutputStream(playerZipFileName);
            zipFile = new java.util.zip.ZipOutputStream(out);
            zipBackupPlayers();
            zipFile.close();
        } catch (Exception ex) {
            LOGGER.error("Unable to create player zip file");
            LOGGER.error(ex, "");
        }

        CampaignMain.campaignMain.getConfig().setProperty("LastAutomatedBackup", Long.toString(time));
        CampaignMain.defaultServerOptions.createConfig();
        CampaignMain.campaignMain.setArchiving(false);
        LOGGER.info("Archiving of the campaign ended.");
        startDataBackup();
    }

    /** Starts the backup of the {@code data} folder, unless the last one is still running. */
    private void startDataBackup() {
        synchronized (AutomaticBackup.class) {
            if ((dataBackup != null) && dataBackup.isAlive()) {
                LOGGER.warn("The last backup of the data folder is still running, so this one is left out. Set " +
                                  "AutomaticBackupHours to a higher number if this happens often.");
                return;
            }
            dataBackup = new Thread(this::backUpData, "Automatic Backup of data");
            dataBackup.setDaemon(true);
            dataBackup.start();
        }
    }

    /** Waits until the backup of the {@code data} folder has ended, if one is running. */
    static void waitForDataBackup() throws InterruptedException {
        Thread running;
        synchronized (AutomaticBackup.class) {
            running = dataBackup;
        }
        if (running != null) {
            running.join();
        }
    }

    /**
     * Archives the {@code data} folder. The archive gets its name when it is complete, so that nobody takes the part
     * that a stopped server has left for a backup.
     */
    private void backUpData() {
        deleteIncompleteArchives();
        Path incomplete = Path.of(dataZipFileName + INCOMPLETE);
        try {
            try (ZipOutputStream archive = new ZipOutputStream(new FileOutputStream(incomplete.toFile()))) {
                zipFile = archive;
                zipBackupData();
            }
            Files.move(incomplete, Path.of(dataZipFileName), StandardCopyOption.REPLACE_EXISTING);
            LOGGER.info("Archiving of the data folder ended.");
        } catch (Exception ex) {
            LOGGER.error(ex, "Unable to create data zip file");
            deleteIncompleteArchives();
        }
    }

    private static void deleteIncompleteArchives() {
        try (DirectoryStream<Path> archives = Files.newDirectoryStream(BACKUP_FOLDER, "data*.zip" + INCOMPLETE)) {
            for (Path archive : archives) {
                Files.delete(archive);
            }
        } catch (IOException ex) {
            LOGGER.warn(ex, "Unable to delete an incomplete backup in {}", BACKUP_FOLDER);
        }
    }

    /**
     * @author Torren (Jason Tighe)
     *       <p>
     *       Backup the filename into a nice zip file.
     *
     */

    public void zipBackupFactions() {
        java.io.File folder = new java.io.File("./campaign/factions");

        java.io.File[] files = folder.listFiles();

        for (int i = 0; i < files.length; i++) {
            try {
                addSavedFile(files[i]);
            } catch (java.io.FileNotFoundException fnfe) {
                LOGGER.error("Unable to backup faction file: " + files[i].getName());
            } catch (Exception ex) {
                LOGGER.error("Unable to backup faction files");
                LOGGER.error(ex, "");
            }
        }

    }

    public void zipBackupPlanets() {
        java.io.File folder = new java.io.File("./campaign/planets");

        java.io.File[] files = folder.listFiles();

        try {
            for (File file : files) {
                addSavedFile(file);
            }
        } catch (Exception ex) {
            LOGGER.error("Unable to backup planet files");
            LOGGER.error(ex, "");
        }

    }

    public void zipBackupPlayers() {
        java.io.File folder = new java.io.File("./campaign/players");

        java.io.File[] files = folder.listFiles();

        try {
            for (File file : files) {
                addSavedFile(file);
            }
        } catch (Exception ex) {
            LOGGER.error("Unable to backup player files");
            LOGGER.error(ex, "");
        }

    }

    /**
     * Adds a file to the open zip file. The file is copied in blocks: the campaign stands still while its files are
     * archived, and copying single bytes took many minutes.
     *
     * @param file      the file to add
     * @param entryName its name in the zip file
     *
     * @throws java.io.IOException if the file cannot be read or the zip file cannot be written
     */
    private void addFile(java.io.File file, String entryName) throws java.io.IOException {
        try (java.io.FileInputStream in = new java.io.FileInputStream(file)) {
            zipFile.putNextEntry(new java.util.zip.ZipEntry(entryName));
            in.transferTo(zipFile);
            zipFile.closeEntry();
        }
    }

    /** Adds a file of the campaign. Players can be saved or deleted at the same time. */
    private void addSavedFile(File file) throws IOException {
        if (SavedFile.isTemporary(file.getName()) || !file.exists()) {
            return;
        }
        byte[] content = SavedFile.readBytes(file.toPath());
        zipFile.putNextEntry(new java.util.zip.ZipEntry(file.getName()));
        zipFile.write(content);
        zipFile.closeEntry();
    }

    /** Adds a file of the {@code data} folder. The server is running, so the file can be gone or locked by now. */
    private void addDataFile(File file, String entryName) throws IOException {
        try {
            addFile(file, entryName);
        } catch (java.io.FileNotFoundException ex) {
            LOGGER.error(ex, "Unable to backup data file: {}", entryName);
        }
    }

    public void zipBackupData() {
        zipBackupData("./data");
    }

    public void zipBackupData(String path) {
        java.io.File folder = new java.io.File(path);

        java.io.File[] files = folder.listFiles();

        try {
            for (int i = 0; i < files.length; i++) {
                // not File.getPath(): on Windows it has backslashes, which other systems do not take for folders
                String entryName = path + "/" + files[i].getName();
                if (files[i].isDirectory()) {
                    zipFile.putNextEntry(new java.util.zip.ZipEntry(entryName + "/"));
                    zipBackupData(entryName);
                    continue;
                }

                addDataFile(files[i], entryName);
            }
        } catch (Exception ex) {
            LOGGER.error("Unable to backup server data files: " + path);
            LOGGER.error(ex, "");
        }

    }
}
