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

package mekwars.updaters;

import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import mekwars.updaters.utils.IOUtil;

/**
 * Replaces a whole file. The new file goes to {@link AutoUpdater#UPDATE_TMP_DIR} first.
 */
public class ReplaceFileDiff extends FileDiff {
    public String localFileOffset_;
    public String remoteFileOffset_;
    public Version version_;

    private final String expectedChecksum;
    private boolean tempFileUpToDate_ = false;

    public ReplaceFileDiff(FileInfo fileInfo, Version version) {
        localFileOffset_ = fileInfo.getLocalOffset();
        remoteFileOffset_ = fileInfo.getRemoteOffset();
        expectedChecksum = fileInfo.getChecksum();
        version_ = version;
    }

    @Override
    public void apply(AutoUpdater updater, Repository repository) throws IOException {
        if (tempFileUpToDate_) {
            return;
        }
        updater.setProgressNote(UpdateMessages.get("updatingFile", Path.of(localFileOffset_).getFileName()));

        Path stagedFile = updater.getStagedFile(localFileOffset_);
        Files.createDirectories(stagedFile.getParent());
        try (InputStream in = version_.getBinaryFile(remoteFileOffset_)) {
            Files.copy(in, stagedFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (URISyntaxException ex) {
            throw new IOException("Not a valid file name: " + remoteFileOffset_, ex);
        }
        if (!IOUtil.getSha256(stagedFile).equals(expectedChecksum)) {
            Files.delete(stagedFile);
            throw new IOException("The download of " + remoteFileOffset_ + " is damaged");
        }
    }

    @Override
    public void setTempFileUpToDate(boolean isLatest) {
        tempFileUpToDate_ = isLatest;
    }
}
