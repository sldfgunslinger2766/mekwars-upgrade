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

/**
 * $Id: AutoUpdater.java,v 1.2 2006/09/04 23:51:15 urgru Exp $
 * <p>
 * Integerated autoupdater into MekWarsAutoupdate --Torren
 * <p>
 * $Log: AutoUpdater.java,v $ Revision 1.2  2006/09/04 23:51:15  urgru + Many more refactors, mostly small, involving
 * loops, generics, and other warnings being thrown in Eclipse 3.2 that weren't caught in 3.1.
 * <p>
 * Revision 1.1  2006/05/22 19:42:35  torren + Added new MekWarsAutoUpdate.jar run in stand alone this can be used to
 * update the client or create a manifest.
 * <p>
 * Revision 1.5  2002/12/04 22:49:24  cactushack76
 * <p>
 * <p>
 * Changed to download new files to temp directory and create a script to copy them over.
 * <p>
 * Changed so that even if a file is not up to date, if the up to date file is in the temporary directory, it won't
 * download it again, but will update the script that will move the files.
 * <p>
 * Revision 1.4  2001/07/17 04:48:33  wurp added capability for autoupdater to update files that it is currently using
 * (e.g. java.exe) by creating an updatefix.bat file to be run after the update is complete.  Currently only works for
 * DOS/WIndows platforms, but will be extended...
 * <p>
 * Revision 1.3  2001/07/04 23:08:00  uid51722 Changed to use * instead of ~ for manifest file delimiter Added
 * capability of adding "<CLEANUP>*dir name" lines to the manifest. This will cause all files under the "dir name"
 * directory tree on the client which are not also in the manifest to be deleted.
 * <p>
 * Revision 1.2  2001/07/04 20:18:09  uid51722 Adding lots of new debug logging Added test to try to use log4j_cfg.prop;
 * log at level INFO to update.log otherwise
 * <p>
 * Revision 1.1.1.1  2001/06/26 03:29:50  wurp no message
 * <p>
 * Revision 1.8  2001/06/23 16:23:59  wurp More log4j migration Fixed sr; replacement of $1 type variables was broken.
 * <p>
 * Revision 1.7  2001/06/20 03:36:05  wurp added log4j. debugging character creation issues.
 * <p>
 * Revision 1.6  2001/04/27 06:37:46  wurp Barest beginnings of party/group/guild/organization support. Progress on real
 * character creation (sending stuff over the wire).
 *
 */

package mekwars.updaters;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import mekwars.updaters.utils.IOUtil;

/**
 * Brings the files of a local folder to the version of a {@link Repository}. All files are downloaded and checked
 * first. If one of them cannot be replaced then, all get their old content back.
 */
public class AutoUpdater {

    /** The folder for the downloaded files. They stay there after a failure, so that the next try is shorter. */
    public static final String UPDATE_TMP_DIR = "update-tmp/files";
    private static final String OLD_FILES_DIR = "update-tmp/old";
    private static final System.Logger LOGGER = System.getLogger(AutoUpdater.class.getName());

    protected SplashWindow splash;
    protected File localDir_;
    private final Path root;

    public AutoUpdater(String localDir, SplashWindow splash) {
        localDir_ = new File(localDir);
        root = localDir_.toPath().toAbsolutePath().normalize();
        this.splash = splash;
    }

    /**
     * Updates a folder without asking.
     *
     * @param args the local folder and the address of the repository
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            usage();
            return;
        }
        update(args[0], args[1], null);
    }

    public static void usage() {
        System.out.println("AutoUpdater: Update a local application from a remote repository.");
        System.out.println();
        System.out.println("Usage:");
        System.out.println(
              "java -cp MekWarsAutoUpdate.jar mekwars.updaters.AutoUpdater <local directory> <repository address>");
    }

    /**
     * Updates a folder to the latest version of a repository without asking.
     *
     * @throws IOException if the update failed; the folder is unchanged then
     */
    public static void update(String localDir, String repositoryName, SplashWindow splash) throws IOException {
        new AutoUpdater(localDir, splash).updateToLatestVersion(new Repository(repositoryName));
    }

    public void updateToLatestVersion(Repository repository) throws IOException {
        try {
            updateToSpecificVersion(repository, repository.getLatestVersion());
        } catch (URISyntaxException ex) {
            throw new IOException("Not a valid address", ex);
        }
    }

    public void updateToSpecificVersion(Repository repository, Version version) throws IOException {
        try {
            VersionManifest manifest = version.getManifest();
            updateFiles(repository, version, manifest.getDiffInfos(this));
            cleanUpLocalFiles(manifest);
        } catch (URISyntaxException ex) {
            throw new IOException("Not a valid version", ex);
        }
    }

    /**
     * Downloads files, and then replaces the local ones.
     *
     * @param repository where the files are
     * @param version    their version
     * @param changes    the files, from {@link VersionManifest#getDiffInfos(AutoUpdater)}
     *
     * @throws IOException if this failed; the local files are unchanged then
     */
    void updateFiles(Repository repository, Version version, List<FileInfo> changes) throws IOException {
        LOGGER.log(System.Logger.Level.INFO, "Updating {0} files to version {1}", changes.size(), version.getName());
        setMaximumSteps(changes.size());
        int stepsCompleted = 0;
        for (FileInfo change : changes) {
            FileDiff diff = repository.getDiff(change, version);
            diff.setTempFileUpToDate(change.getTempFileUpToDate());
            diff.apply(this, repository);
            setProgress(++stepsCompleted);
        }

        setProgressNote(UpdateMessages.get("installing"));
        install(changes);
        LOGGER.log(System.Logger.Level.INFO, "Update finished");
    }

    private void install(List<FileInfo> changes) throws IOException {
        List<Path> replaced = new ArrayList<>();
        try {
            for (FileInfo change : changes) {
                Path localFile = getLocalFile(change.getLocalOffset());
                Path oldFile = getOldFile(localFile);
                Files.createDirectories(oldFile.getParent());
                Files.createDirectories(localFile.getParent());
                Files.deleteIfExists(oldFile);
                if (Files.exists(localFile)) {
                    // On Windows this fails if a program is using the file
                    Files.move(localFile, oldFile);
                }
                replaced.add(localFile);
                Files.move(getStagedFile(change.getLocalOffset()), localFile);
            }
        } catch (IOException ex) {
            restore(replaced, ex);
            throw ex;
        }
        for (Path localFile : replaced) {
            Files.deleteIfExists(getOldFile(localFile));
        }
    }

    private void restore(List<Path> replaced, IOException cause) {
        for (Path localFile : replaced) {
            try {
                Path oldFile = getOldFile(localFile);
                if (Files.exists(oldFile)) {
                    Files.move(oldFile, localFile, StandardCopyOption.REPLACE_EXISTING);
                } else {
                    Files.deleteIfExists(localFile);
                }
            } catch (IOException ex) {
                cause.addSuppressed(ex);
            }
        }
    }

    private Path getOldFile(Path localFile) {
        return root.resolve(OLD_FILES_DIR).resolve(root.relativize(localFile));
    }

    /**
     * Finds the local file for an entry of a manifest.
     *
     * @param offset the path in the manifest
     *
     * @return the absolute path
     *
     * @throws IOException if the path leads out of the folder, which a manifest must not do
     */
    Path getLocalFile(String offset) throws IOException {
        return resolveInside(root, offset);
    }

    /**
     * @param offset the path of a file in the manifest
     *
     * @return where the download of that file goes
     *
     * @throws IOException if the path leads out of the folder
     */
    Path getStagedFile(String offset) throws IOException {
        return resolveInside(root.resolve(UPDATE_TMP_DIR), offset);
    }

    private static Path resolveInside(Path folder, String offset) throws IOException {
        try {
            Path path = folder.resolve(offset).normalize();
            if (path.startsWith(folder) && !path.equals(folder)) {
                return path;
            }
        } catch (InvalidPathException ex) {
            throw new IOException("Not a valid file name: " + offset, ex);
        }
        throw new IOException("This file is outside of the program folder: " + offset);
    }

    /**
     * Tells which files a server cannot change: the player's settings, the start scripts, and Java with the updater,
     * which are in use now.
     *
     * @param localFile the path from {@link #getLocalFile(String)}
     *
     * @return {@code true} to leave the file alone
     */
    boolean isProtected(Path localFile) {
        String path = root.relativize(localFile).toString().replace('\\', '/').toLowerCase(Locale.ROOT);
        boolean isScript = !path.contains("/") && (path.endsWith(".bat") || path.endsWith(".sh"));
        return isScript || path.startsWith("runtime/") || path.startsWith("update-tmp/")
                     || path.startsWith("data/mwconfig.txt") || path.startsWith("data/known-servers.txt");
    }

    public void setProgressNote(String note) {
        if (splash != null) {
            splash.getAnimator().setLabelText(note);
        }
    }

    public void setMaximumSteps(int max) {
        if (splash != null) {
            splash.getProgressBar().setMaximum(max);
        }
    }

    public void setProgress(int stepsCompleted) {
        if (splash != null) {
            splash.getProgressBar().setValue(stepsCompleted);
        }
    }

    /**
     * Deletes the files that do not belong to the version, but only in the folders that the manifest names for this.
     *
     * @param manifest the manifest of the version
     *
     * @throws IOException if the manifest names a folder outside the local one, or a file cannot be deleted
     */
    public void cleanUpLocalFiles(VersionManifest manifest) throws IOException {
        Set<Path> expectedFiles = new HashSet<>();
        for (String offset : manifest.getClientFileStructure()) {
            expectedFiles.add(getLocalFile(offset));
        }
        for (String folder : manifest.getDirectoriesToCleanUp()) {
            for (File file : IOUtil.getTree(getLocalFile(folder).toFile())) {
                Path path = file.toPath();
                if (file.isFile() && !expectedFiles.contains(path) && !isProtected(path)) {
                    Files.delete(path);
                }
            }
        }
    }

    /**
     * @deprecated use {@link Files#newInputStream} with the path of the file
     */
    @Deprecated(since = "0.8.0.0", forRemoval = true)
    public InputStream getLocalFileStream(FileInfo fileInfo) throws IOException {
        return Files.newInputStream(getLocalFile(fileInfo.getLocalOffset()));
    }

    public String getLocalDir() {
        return localDir_.getAbsolutePath();
    }
}
