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

package mekwars.client;

import megamek.logging.MMLogger;

/**
 * @author http://www.anyexample.com
 */
class AePlayWave extends Thread {
    private static final MMLogger LOGGER = MMLogger.create(AePlayWave.class);

    private static final int EXTERNAL_BUFFER_SIZE = 524288; // 128Kb
    private String filename;
    private mekwars.client.AePlayWave.Position curPosition;

    ;

    public AePlayWave(String wavfile) {
        filename = wavfile;
        curPosition = mekwars.client.AePlayWave.Position.NORMAL;
    }

    public AePlayWave(String wavfile, mekwars.client.AePlayWave.Position p) {
        filename = wavfile;
        curPosition = p;
    }

    public static void AePlayWaveNonThreaded(String filename) {

        java.io.File soundFile = new java.io.File(filename);
        if (!soundFile.exists()) {
            LOGGER.error("Wave file not found: " + filename);
            return;
        }

        javax.sound.sampled.AudioInputStream audioInputStream = null;
        try {
            audioInputStream = javax.sound.sampled.AudioSystem.getAudioInputStream(soundFile);
        } catch (javax.sound.sampled.UnsupportedAudioFileException e1) {
            LOGGER.error(e1, "");
            return;
        } catch (java.io.IOException e1) {
            LOGGER.error(e1, "");
            return;
        }

        javax.sound.sampled.AudioFormat format = audioInputStream.getFormat();
        javax.sound.sampled.SourceDataLine auline = null;
        javax.sound.sampled.DataLine.Info info = new javax.sound.sampled.DataLine.Info(
              javax.sound.sampled.SourceDataLine.class, format);

        try {
            auline = (javax.sound.sampled.SourceDataLine) javax.sound.sampled.AudioSystem.getLine(info);
            auline.open(format);
        } catch (javax.sound.sampled.LineUnavailableException e) {
            LOGGER.error(e, "");
            return;
        } catch (Exception e) {
            LOGGER.error(e, "");
            return;
        }

        auline.start();
        int nBytesRead = 0;
        byte[] abData = new byte[EXTERNAL_BUFFER_SIZE];

        try {
            while (nBytesRead != -1) {
                nBytesRead = audioInputStream.read(abData, 0, abData.length);
                if (nBytesRead >= 0) {
                    auline.write(abData, 0, nBytesRead);
                }
            }
        } catch (java.io.IOException e) {
            LOGGER.error(e, "");
            return;
        } finally {
            auline.drain();
            auline.close();
        }
    }

    @Override
    public synchronized void run() {

        java.io.File soundFile = new java.io.File(filename);
        if (!soundFile.exists()) {
            LOGGER.error("Wave file not found: " + filename);
            return;
        }

        javax.sound.sampled.AudioInputStream audioInputStream = null;
        try {
            audioInputStream = javax.sound.sampled.AudioSystem.getAudioInputStream(soundFile);
        } catch (javax.sound.sampled.UnsupportedAudioFileException e1) {
            LOGGER.error(e1, "");
            return;
        } catch (java.io.IOException e1) {
            LOGGER.error(e1, "");
            return;
        }

        javax.sound.sampled.AudioFormat format = audioInputStream.getFormat();
        javax.sound.sampled.SourceDataLine auline = null;
        javax.sound.sampled.DataLine.Info info = new javax.sound.sampled.DataLine.Info(
              javax.sound.sampled.SourceDataLine.class, format);

        try {
            auline = (javax.sound.sampled.SourceDataLine) javax.sound.sampled.AudioSystem.getLine(info);
            auline.open(format);
        } catch (javax.sound.sampled.LineUnavailableException e) {
            LOGGER.error(e, "");
            return;
        } catch (Exception e) {
            LOGGER.error(e, "");
            return;
        }

        if (auline.isControlSupported(javax.sound.sampled.FloatControl.Type.PAN)) {
            javax.sound.sampled.FloatControl pan = (javax.sound.sampled.FloatControl) auline
                                                                                            .getControl(javax.sound.sampled.FloatControl.Type.PAN);
            if (curPosition == mekwars.client.AePlayWave.Position.RIGHT) {
                pan.setValue(1.0f);
            } else if (curPosition == mekwars.client.AePlayWave.Position.LEFT) {
                pan.setValue(-1.0f);
            }
        }

        auline.start();
        int nBytesRead = 0;
        byte[] abData = new byte[EXTERNAL_BUFFER_SIZE];

        try {
            while (nBytesRead != -1) {
                nBytesRead = audioInputStream.read(abData, 0, abData.length);
                if (nBytesRead >= 0) {
                    auline.write(abData, 0, nBytesRead);
                }
            }
        } catch (java.io.IOException e) {
            LOGGER.error(e, "");
            return;
        } finally {
            auline.drain();
            auline.close();
        }
    }

    private enum Position {
        LEFT, RIGHT, NORMAL
    }
}
