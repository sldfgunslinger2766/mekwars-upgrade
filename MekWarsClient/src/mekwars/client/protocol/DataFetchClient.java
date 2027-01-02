/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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
package mekwars.client.protocol;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;
import mekwars.client.MWClient;
import mekwars.common.CampaignData;
import mekwars.common.Equipment;
import mekwars.common.House;
import mekwars.common.Influences;
import mekwars.common.Planet;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.clientutils.protocol.ServerConnections;
import mekwars.common.persistence.BinReader;
import mekwars.common.persistence.BinWriter;
import mekwars.common.util.SafeFileName;
import mekwars.common.util.UpdaterLauncher;

/**
 * Calls to the data retrieving server and gets data for planets and factions
 *
 * @author Imi (immanuel.scholz@gmx.de)
 */

public class DataFetchClient {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.client.protocol.DataFetchClient");
    private static final MMLogger LOGGER = MMLogger.create(DataFetchClient.class);

    /** How long the server may pause in an answer of unknown length, in milliseconds. */
    private static final int ANSWER_TIMEOUT = 30_000;

    private String hostAddr;
    private String cacheDir;
    private CampaignData data;
    private java.util.Map<Integer, Influences> changesSinceLastRefresh;
    private java.util.Date lastTimestamp = null;
    // private Date latestTimeStamp = null;
    private int dataPort = 4867;
    private java.net.Socket dataSocket = null;
    private int socketDelayTime = 2000;

    /**
     * Constructor. This will not setup the connection. To actually transfer data use the get*() methods. Remember to
     * set the host address before calling any get* methods. This cannot be set here, because DataFetchClient is used
     * with xstream and persistance and we want the users to change the address in the config, not the cache file.
     */
    public DataFetchClient(int dataport, int socketDelayTime) {
        dataPort = dataport;
        changesSinceLastRefresh = new java.util.concurrent.ConcurrentHashMap<>();

        if (socketDelayTime > 0) {
            this.socketDelayTime = socketDelayTime;
        } else {
            this.socketDelayTime = 2000;
        }

    }

    /**
     * Transfer the server configuration files. Used to set up verious portions of the GUI, determing proper Money/Flu
     * names, and more.
     */
    public void getServerConfigData(MWClient mwclient) throws java.io.IOException {

        /*
         * Look for an existing serverconfig.txt in the appropriate data dir. If
         * it exists, MD5 is and request the MD5 of its server side analog.
         *
         * If the MD5's don't match, or the local file doesnt exist, force a
         * refresh from the data feeder.
         */
        boolean timestampMatch = false;
        boolean localConfigExists = false;
        java.io.File localConfig = new java.io.File(cacheDir + "/campaignconfig.txt");

        // loacl read first
        if (localConfig.exists()) {

            // note that the config exists
            localConfigExists = true;

            // get the local timetamp
            String localConfigTimestamp = "";

            try {
                java.io.FileInputStream in = new java.io.FileInputStream(cacheDir + "/campaignconfig.txt");
                java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(in));
                String tempTime = br.readLine();
                br.close();
                in.close();

                localConfigTimestamp = tempTime.substring(11);// remove
                // "#Timestamp="
            } catch (Exception e) {
                LOGGER.error("Problems reading timestamp from local configuration.");
            }

            // now get the Server MD5
            String serverConfigTimestamp = "error";
            try {
                BinReader in = openConnection("ConfigTimestamp");
                serverConfigTimestamp = in.readLine("ConfigTimestamp");
            } catch (Exception e) {
                LOGGER.error("Problems connecting to server to get config timestamp.");
            }

            LOGGER.info("Local Config: {} Server Config: {}", localConfigTimestamp, serverConfigTimestamp);
            if (localConfigTimestamp.equals(serverConfigTimestamp)) {
                timestampMatch = true;
                try {
                    java.io.FileInputStream configFile = new java.io.FileInputStream(cacheDir + "/campaignconfig.txt");
                    mwclient.getServerConfigs().load(configFile);
                    configFile.close();
                } catch (Exception ex) {
                    timestampMatch = false;
                }
            }

        }// end if(localConfigExists, get MD5)

        /*
         * If the config is missing, or the timestamps dont match, update
         */
        if (!timestampMatch || !localConfigExists) {

            // Get the new config first, so that the old file stays if the server does not answer.
            try {
                Files.write(Path.of(cacheDir, "campaignconfig.txt"), requestFile("ServerConfig", "ConfigLine"));

                // read in the "complete" config
                try {
                    java.io.FileInputStream configFile = new java.io.FileInputStream(cacheDir + "/campaignconfig.txt");
                    mwclient.getServerConfigs().load(configFile);
                    configFile.close();
                } catch (Exception ex) {
                    LOGGER.error(ex, "");
                }
            }

            // failed to open connection. try to load local defaults.
            catch (Exception exe) {
                if (!mwclient.getConfig().isParam("DEDICATED")) {
                    Object[] options = { "Exit", "Continue" };
                    int selectedValue = javax.swing.JOptionPane.showOptionDialog(null,
                          MESSAGES.getString("noCampaignconfigTxtThisUsuallyMeans"),
                          MESSAGES.getString("startupError"),
                          javax.swing.JOptionPane.DEFAULT_OPTION,
                          javax.swing.JOptionPane.ERROR_MESSAGE,
                          null,
                          options,
                          options[0]);
                    if (selectedValue == 0) {
                        System.exit(0);// exit, if they so choose
                    }
                }
            }// end catch(Connection Failure)

        }// end if(!md5Match || !localConfigExists)
    }

    /**
     * Transfer the Black Market Settings Only called from Admin.ComponentDisplayDialog
     */
    public void getBlackMarketSettings(MWClient mwclient) throws java.io.IOException {

        // open the connection to the server, and write out the config
        try {

            BinReader in = openConnection("BMSetting");

            int count = in.readInt("BMSetting");

            // keep reading until there is an error.
            try {
                for (; count > 0; count--) {

                    Equipment bme = new Equipment();

                    bme.setEquipmentInternalName(in.readLine("BMSetting"));
                    bme.setMinCost(in.readDouble("BMSetting"));
                    bme.setMaxCost(in.readDouble("BMSetting"));
                    bme.setMinProduction(in.readInt("BMSetting"));
                    bme.setMaxProduction(in.readInt("BMSetting"));

                    // updated is used for when the data is update in the
                    // dialog.
                    bme.setUpdated(false);
                    mwclient.getBlackMarketEquipmentList().put(bme.getEquipmentInternalName(), bme);
                }
            } catch (Exception e) {
                LOGGER.error(e, "");
            }// end catch for read-in
        }

        // failed to open connection. try to load local defaults.
        catch (Exception exe) {
            LOGGER.error(exe, "");
        }// end catch(Connection Failure)
    }

    /**
     * Transfers server wide banned ammo data from the server to the client.
     *
     */
    public void getBannedAmmoData(MWClient mwclient) throws java.io.IOException {

        boolean timestampMatch = false;
        java.io.File localban = new java.io.File(cacheDir + "/banammo.dat");
        if (localban.exists()) {

            // get the local timetamp
            String localListTimestamp = "";

            try {
                java.io.FileInputStream in = new java.io.FileInputStream(localban);
                java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(in));
                localListTimestamp = br.readLine();
                br.close();
                in.close();

                BinReader binreader = openConnection("BannedAmmoTimeStamp");
                String serverTimeStamp = binreader.readLine("BannedAmmoTimeStamp");

                LOGGER.error("Local Ban: " + localListTimestamp + " Server Ban: " + serverTimeStamp);
                if (localListTimestamp.equals(serverTimeStamp)) {
                    timestampMatch = true;
                }
            } catch (Exception e) {
                LOGGER.error("Problems reading timestamp from local banammo.dat.");
            }

        }

        List<String> lines = List.of();
        if (!timestampMatch) {
            try {
                lines = requestLines("BannedAmmo", "BannedAmmo");
            } catch (java.io.IOException ex) {
                LOGGER.error(ex, "The server did not send all banned ammunition. The saved list stays.");
            }
        }

        // clear the hash so we can add all the new stuff --Torren
        mwclient.clearBanAmmo();
        if (!lines.isEmpty()) {
            lines.stream().skip(1).forEach(mwclient::loadBanAmmo);
            mwclient.saveBannedAmmo(lines.getFirst()); // the timestamp
        } else {// load from the banned file.
            try {
                java.io.FileInputStream fis = new java.io.FileInputStream(mwclient.getCacheDir() + "/banammo.dat");
                java.io.BufferedReader dis = new java.io.BufferedReader(new java.io.InputStreamReader(fis));
                while (dis.ready()) {
                    String line = dis.readLine();
                    mwclient.loadBanAmmo(line);
                }
                dis.close();
                fis.close();
            } catch (Exception ex) {
                LOGGER.error(ex, "");
            }
        }

    }

    /**
     * Transfers server wide banned targeting systems from the server to the client.
     *
     */
    public void getBanTargetingData(MWClient mwclient) throws java.io.IOException {

        boolean timestampMatch = false;
        java.io.File localban = new java.io.File(cacheDir + "/bantargeting.dat");
        if (localban.exists()) {

            // get the local timetamp
            String localListTimestamp = "";

            try {
                java.io.FileInputStream in = new java.io.FileInputStream(localban);
                java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(in));
                localListTimestamp = br.readLine();
                br.close();
                in.close();

                BinReader binreader = openConnection("BanTargetingTimeStamp");
                String serverTimeStamp = binreader.readLine("BanTargetingTimeStamp");

                LOGGER.error("Local BanT: " + localListTimestamp + " Server BanT: " + serverTimeStamp);
                if (localListTimestamp.equals(serverTimeStamp)) {
                    timestampMatch = true;
                }
            } catch (Exception e) {
                LOGGER.error("Problems reading timestamp from local bantargeting.dat.");
            }

        }

        // clear the hash so we can add all the new stuff --Torren
        //client.clearBanTargeting();
        if (!timestampMatch) { // BanTargeting
            List<String> lines = requestLines("BanTargeting", "BanTargeting");
            // the first line is the timestamp; without any bans there may be no line
            if (lines.size() > 1) {
                mwclient.loadBanTargeting(lines.get(1));
            }
            mwclient.saveBannedTargetingSystems(lines.isEmpty() ? "-1" : lines.getFirst());
        } else {// load from the banned file.
            try {
                java.io.FileInputStream fis = new java.io.FileInputStream(mwclient.getCacheDir() + "/bantargeting.dat");
                java.io.BufferedReader dis = new java.io.BufferedReader(new java.io.InputStreamReader(fis));
                dis.readLine();
                mwclient.loadBanTargeting(dis.readLine());
                dis.close();
                fis.close();
            } catch (Exception ex) {
            }
        }

    }

    /**
     * Check Server version against client if it doesn't match you can't connect
     *
     */
    public void checkServerVersion(IClient client) throws java.io.IOException {

        boolean mustUpdate = false;
        String clientVersion = MWClient.CLIENT_VERSION;

        clientVersion = clientVersion.substring(0, clientVersion.lastIndexOf("."));

        BinReader binreader = openConnection("ServerVersion");
        String serverVersion = binreader.readLine("ServerVersion");

        serverVersion = serverVersion.substring(0, serverVersion.lastIndexOf("."));

        LOGGER.info("client Version: {} Server Version: {}", clientVersion, serverVersion);
        mustUpdate = !serverVersion.equalsIgnoreCase(clientVersion);

        // If the versions dont match then the client has to update anyways
        if (!mustUpdate) {
            binreader = openConnection("ForceUpdateKey");
            String forceUpdateKey = binreader.readLine("ForceUpdateKey");
            String clientUpdateKey = client.getConfigParam("UPDATEKEY");

            LOGGER.info("Server Key: {}", forceUpdateKey);
            // the server update key starts out blank. So the update only works
            // after a key is set server side.
            if (forceUpdateKey.trim().length() > 1) {
                mustUpdate = !forceUpdateKey.equals(clientUpdateKey);
            }
        }

        if (mustUpdate) {
            int update = javax.swing.JOptionPane.NO_OPTION;
            if (!client.isDedicated()) {
                update = javax.swing.JOptionPane.showConfirmDialog(null,
                      MESSAGES.getString("youHaveAnInvalidVersionOf"),
                      MESSAGES.getString("invalidClientUpdateNow"),
                      javax.swing.JOptionPane.YES_NO_OPTION);

                if (update == javax.swing.JOptionPane.YES_OPTION) {
                    try {
                        client.goodbye();
                        UpdaterLauncher.start("PLAYER");
                        LOGGER.error("Starting Update!");
                    } catch (Exception ex) {
                        LOGGER.error(ex, "");
                    }
                }

            } else {// is Ded
                try {
                    client.stopHost();
                    client.goodbye();
                    UpdaterLauncher.start("DEDICATED");
                } catch (Exception ex) {
                    LOGGER.error(ex, "");
                }

            }

            System.exit(0);

        }
    }

    /**
     * Transfer the server configuration files. Used to set up verious portions of the GUI, determing proper Money/Flu
     * names, and more.
     */
    public void checkForMostRecentOpList() throws java.io.IOException {

        /*
         * Look for an existing OpList.txt in the appropriate data dir. If it
         * exists, MD5 it and request the MD5 of its server side analog.
         *
         * If the timestamps don't match, force a refresh from the data feeder.
         */
        boolean timestampMatch = false;
        java.io.File localList = new java.io.File(cacheDir + "/OpList.txt");
        if (localList.exists()) {

            // get the local timetamp
            String localListTimestamp = "";

            try {
                java.io.FileInputStream in = new java.io.FileInputStream(cacheDir + "/OpList.txt");
                java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(in));
                String tempTime = br.readLine();
                br.close();
                in.close();

                localListTimestamp = tempTime.substring(11);// remove
                // "#Timestamp="
            } catch (Exception e) {
                LOGGER.error("Problems reading timestamp from local OpList.");
            }

            // now get the server list's timestamp ...
            BinReader in = openConnection("OpListTimestamp");
            String serverListTimestamp = in.readLine("OpListTimestamp");
            LOGGER.error("Local OpList: " + localListTimestamp + " Server OpList: " + serverListTimestamp);
            if (localListTimestamp.equals(serverListTimestamp)) {
                timestampMatch = true;
            }

        }// end if(localList.exists)

        /*
         * If the MD5s dont match, update
         */
        if (!timestampMatch) {

            // Get the new list first, so that the old file stays if the server does not answer.
            try {
                Files.write(Path.of(cacheDir, "OpList.txt"), requestFile("OpList", "ListLine"));
            } catch (Exception exe) {
                LOGGER.error(exe, "");
            }
        }// end if(!md5Match)
    }// end getOpListMD5

    /**
     * Transfer trait data. Used to generate the Trait dialogs in Help menu.
     * <p>
     * Regardless of the data sent, if there is a 0% chance for meks to get the trait skill the help menu will not be
     * shown.
     *
     * @see mekwars.common.gui.CMainFrame
     */
    public void getServerTraitFiles() throws java.io.IOException {

        try {
            // MMClient.mwClientLog.clientErrLog("- opening connection to datafeed. requesting Trait Files");
            // for each faction its name, the number of its traits, and the traits
            Iterator<String> lines = requestLines("ServerTrait", "TraitLine").iterator();
            while (lines.hasNext()) {
                String faction = lines.next();
                List<String> traits = new ArrayList<>();
                for (int count = Integer.parseInt(lines.next()); count > 0; count--) {
                    traits.add(lines.next());
                }
                Files.write(Path.of(cacheDir, SafeFileName.of(faction.toLowerCase()) + "traitnames.txt"), traits);
            }
        } catch (Exception ex) {
            LOGGER.error(ex, "");
        }

    }

    /**
     * Transfer the whole planet data xml.
     */
    public CampaignData getAllData() throws java.io.IOException {
        BinReader in = openConnection("All");
        CampaignData data = new CampaignData(in);
        // in.close();
        getAccessLevels(data);
        updateTerrainFeatures(data);
        this.data = data;

        store();

        return data;
    }

    /**
     * Fetches the settings for jungle, snow and other newer terrain types, which are not part of the other data. A
     * server without them closes the connection; the campaign then keeps its values.
     *
     * @param campaignData the campaign to update
     *
     * @return {@code false} if the server has other terrains than the campaign, so that all data must be fetched again
     */
    public boolean updateTerrainFeatures(CampaignData campaignData) {
        try {
            return campaignData.readTerrainFeatures(openConnection("TerrainFeatures"));
        } catch (java.io.IOException | RuntimeException ex) {
            LOGGER.warn("The server did not send the newer terrain settings. Pictures of terrains may lack jungle: {}",
                  ex.getMessage());
            closeDataConnection();
            return true;
        }
    }

    /**
     * Fetches the names of the boards in the {@code data/boards} folder of the server. A server that is too old for this
     * closes the connection.
     *
     * @return the names; empty if the server did not send them
     */
    public java.util.List<String> getBoards() {
        java.util.List<String> boards = new java.util.ArrayList<>();
        try {
            BinReader in = openConnection("BoardList");
            int size = in.readInt("boards.size");
            for (int i = 0; i < size; i++) {
                boards.add(in.read("board"));
            }
            return boards;
        } catch (java.io.IOException | RuntimeException ex) {
            LOGGER.warn("The server did not send its boards: {}", ex.getMessage());
            closeDataConnection();
            return java.util.List.of();
        }
    }

    /**
     * Transfer the data from cache.
     */
    public CampaignData getCacheData(String cachePath) throws java.io.IOException {
        CampaignData data;
        try (java.io.FileReader reader = new java.io.FileReader(cachePath + "/data.dat")) {
            data = new CampaignData(new BinReader(reader));
        }
        this.data = data;
        store();

        return data;
    }

    /**
     * Store itself to disk.
     */
    public void store() {

        if (lastTimestamp != null) {
            try {
                java.io.FileWriter fw = new java.io.FileWriter(cacheDir + "/dataLastUpdated.dat");
                // write the time out in Milliseconds
                // lastTimestamp = latestTimeStamp;

                fw.write(Long.toString(lastTimestamp.getTime()));
                fw.close();
            } catch (java.io.IOException e) {
                LOGGER.error(e, "");
            }
        }
        try (java.io.PrintWriter writer = new java.io.PrintWriter(new java.io.FileWriter(cacheDir + "/data.dat"))) {
            data.binOut(new BinWriter(writer));
        } catch (Exception ex) {
            LOGGER.error(ex, "");
            LOGGER.error("Error saving data.");
        }
    }

    /**
     * Transfer only the differential planets since last timestamp.
     * <p>
     * The planets that changed are noted in {@link #getChangesSinceLastRefresh()}, and blink on the map. After a start
     * of the server it sends all planets again; then only those with another influence than before are noted.
     */
    public boolean getPlanetsUpdate(CampaignData Data) {
        data = Data;
        if (data == null) {
            LOGGER.error("data is null getPlanetsUpdate");
            return false;
        }
        try {
            applyPlanetsUpdate(data, readPlanetsUpdate(data, 60000));
        } catch (java.io.IOException | java.text.ParseException | RuntimeException e) {
            LOGGER.error(e, "");
            return false;
        }
        return true;
    }

    /**
     * What changed on the map since the last request.
     *
     * @param houses    all factions
     * @param planets   the planets that changed, or all of them
     * @param isFull    whether these are all planets
     * @param timestamp the time of the server
     */
    public record PlanetsUpdate(List<House> houses, List<Planet> planets, boolean isFull, java.util.Date timestamp) {
        /** @return {@code true} if nothing on the map has changed */
        public boolean isEmpty() {
            return planets.isEmpty() && !isFull;
        }
    }

    /**
     * Asks for the planets that changed since the last timestamp, without changing any data.
     *
     * @param campaignData the data with the terrains that the planets refer to
     * @param timeout      how long to wait for each part of the answer, in milliseconds
     *
     * @return the changes
     *
     * @throws java.io.IOException      if the server does not answer
     * @throws java.text.ParseException if the answer is wrong
     */
    public PlanetsUpdate readPlanetsUpdate(CampaignData campaignData, int timeout)
          throws java.io.IOException, java.text.ParseException {
        BinReader in = openConnection("PDiff", timeout, true);
        try {
            List<House> houses = new java.util.ArrayList<>();
            int size = in.readInt("houses.size");
            for (int count = 0; count < size; count++) {
                houses.add(new House(in));
            }
            java.util.Date timestamp = new java.text.SimpleDateFormat("yyyyMMddHHmmss").parse(
                  in.readLine("lasttimestamp"));
            boolean isFull = in.readBoolean("FullUpdate");
            List<Planet> planets = new java.util.ArrayList<>();
            size = in.readInt("planets.size");
            for (int count = 0; count < size; count++) {
                Planet planet = new Planet();
                planet.binIn(in, campaignData);
                planets.add(planet);
            }
            return new PlanetsUpdate(houses, planets, isFull, timestamp);
        } catch (java.io.IOException | java.text.ParseException | RuntimeException ex) {
            // the rest of the answer would be taken for the next one
            closeDataConnection();
            throw ex;
        }
    }

    /**
     * Puts changes into the data, and notes them as {@link #getChangesSinceLastRefresh()}.
     *
     * @param campaignData the data to change
     * @param update       the changes
     */
    public void applyPlanetsUpdate(CampaignData campaignData, PlanetsUpdate update) {
        data = campaignData;
        Map<Integer, Influences> before = new HashMap<>();
        for (Planet planet : campaignData.getAllPlanets()) {
            before.put(planet.getId(), planet.getInfluence());
        }
        campaignData.replaceHouses(update.houses());
        for (Planet planet : update.planets()) {
            Influences old = before.get(planet.getId());
            if (!update.isFull() || ((old != null) && !old.isSameAs(planet.getInfluence()))) {
                changesSinceLastRefresh.put(planet.getId(), planet.getInfluence());
            }
        }
        if (update.isFull()) {
            campaignData.replacePlanets(update.planets());
        } else {
            update.planets().forEach(campaignData::addPlanet);
        }
        lastTimestamp = update.timestamp();
        store();
    }

    /** @return the time of the server at the last update of the planets; {@code null} if there was none */
    public @Nullable java.util.Date getLastTimestamp() {
        return lastTimestamp;
    }

    /**
     * Transfer the Access levels of all the commands but only save the ones that matchs the users.
     *
     * @author Torren (Jason Tighe)
     */
    public boolean getAccessLevels(CampaignData Data) {
        try {
            BinReader in = openConnection("CommandAccessLevels");

            Data.importAccessLevels(in);
            // in.close();
        } catch (java.io.IOException e) {
            LOGGER.error(e, "");
            return false;
        } catch (RuntimeException e) {
            LOGGER.error(e, "");
            return false;
        }
        return true;
    }

    /**
     * Requests a file of the server.
     *
     * @param cmd       the data provider command to run
     * @param debugName the field name of the lines
     *
     * @return the lines of the file, at least one
     *
     * @throws IOException if the server does not send the whole file
     */
    private List<String> requestFile(String cmd, String debugName) throws java.io.IOException {
        List<String> lines = requestLines(cmd, debugName);
        if (lines.isEmpty()) {
            throw new java.io.IOException("The server sent nothing for " + cmd);
        }
        return lines;
    }

    /**
     * Requests an answer that does not say how many lines it has. The server keeps the connection open after it, so a
     * second request is sent at once: where its answer begins, the first one is complete.
     *
     * @param cmd       the data provider command to run
     * @param debugName the field name of the lines
     *
     * @return all lines; may be empty
     *
     * @throws IOException if the answer breaks off
     */
    private List<String> requestLines(String cmd, String debugName) throws java.io.IOException {
        // The end does not show in a pause any more, so a slow server gets more time.
        BinReader in = openConnection(cmd, Math.max(socketDelayTime, ANSWER_TIMEOUT), true);
        writeRequest("ServerVersion");
        try {
            List<String> lines = in.readLines(debugName, "lasttimestamp");
            in.readLine("ServerVersion");
            return lines;
        } catch (java.io.IOException ex) {
            closeDataConnection();
            throw ex;
        }
    }

    /** Sends a request over the open connection. */
    private void writeRequest(String cmd) throws java.io.IOException {
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyyMMddHHmmss");
        BinWriter out = new BinWriter(new java.io.PrintWriter(dataSocket.getOutputStream()));
        out.println(cmd, "cmd");
        if (lastTimestamp == null) {
            out.println("", "lasttimestamp");
        } else {
            LOGGER.info("writing timestamp " + sdf.format(lastTimestamp));
            out.println(sdf.format(lastTimestamp), "lasttimestamp");
        }
        out.flush();
    }

    private BinReader openConnection(String cmd) throws java.io.IOException {
        return openConnection(cmd, socketDelayTime, true);
    }

    /**
     * Sends a request to the server, connecting first if necessary.
     *
     * @param cmd     the data provider command to run
     * @param timeout how long to wait for data, in milliseconds
     * @param retry   {@code true} to connect again and repeat the request if the connection turns out to be closed
     *
     * @return a reader for the server's answer
     */
    private BinReader openConnection(String cmd, int timeout, boolean retry) throws java.io.IOException {
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyyMMddHHmmss");
        LOGGER.info("Command: " + cmd);
        if (dataSocket == null ||
                  dataSocket.isClosed() ||
                  dataSocket.isInputShutdown() ||
                  dataSocket.isOutputShutdown()) {
            closeDataConnection();
            LOGGER.info("Trying to connect to " + hostAddr + " at port " + dataPort);
            dataSocket = ServerConnections.open(hostAddr, dataPort);
            dataSocket.setKeepAlive(true);
        } else {// clean out any old data first.
            dataSocket.getOutputStream().flush();
        }
        dataSocket.setSoTimeout(timeout);
        BinReader in = null;
        try {
            writeRequest(cmd);
            in = new BinReader(new java.io.InputStreamReader(dataSocket.getInputStream()));
            // lastTimestamp =
            sdf.parse(in.readLine("lasttimestamp"));
        } catch (java.text.ParseException e) {
            LOGGER.error(e, "");
            LOGGER.info("Timestamp could not be parsed.. left unchanged.");
        } catch (java.io.IOException ex) {
            // The server has closed the connection, or data from an earlier request was left unread.
            closeDataConnection();
            if (!retry) {
                throw ex;
            }
            LOGGER.warn("Lost the data connection. Connecting again to send {}.", cmd);
            return openConnection(cmd, timeout, false);
        }
        return in;
    }

    /**
     * @param hostAddr The hostAddr to set.
     */
    public void setData(String hostAddr, String cacheDir) {
        this.hostAddr = hostAddr;
        this.cacheDir = cacheDir;
    }

    /**
     * @return Returns the changesSinceLastRefresh.
     */
    public java.util.Map<Integer, Influences> getChangesSinceLastRefresh() {
        return changesSinceLastRefresh;
    }

    /**
     * @param lastTimestamp The lastTimestamp to set.
     */
    public void setLastTimestamp(java.util.Date lastTimestamp) {
        this.lastTimestamp = lastTimestamp;
    }

    public void closeDataConnection() {
        try {
            if (dataSocket == null) {
                return;
            }
            LOGGER.info("Closing Socket.");
            dataSocket.close();
            dataSocket = null;
        } catch (Exception ex) {
            LOGGER.error(ex, "");
            dataSocket = null;
        }

    }

}
