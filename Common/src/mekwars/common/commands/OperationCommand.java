/*
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megamek)
 * Copuright (C) 2014 Helge Richter (McWizard)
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


package mekwars.common.commands;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.StringTokenizer;
import java.util.TreeMap;

import megamek.logging.MMLogger;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import mekwars.common.gui.dialogs.opviewer.OperationViewerDialog;
import mekwars.common.util.MMNetXStream;

/**
 * Handles protocol commands related to the "Operation Viewer" (custom scenario/operation definitions synced from
 * server to client and displayed in {@link OperationViewerDialog}). {@link #execute(String)} dispatches on a
 * sub-command token following the prefix:
 * <ul>
 * <li>{@code "add"} — deserializes an XML-encoded {@link java.util.Properties} payload (via {@link MMNetXStream})
 * into a new {@link Operation} and writes it to {@code ./data/operations/xml/<name>.xml}.</li>
 * <li>{@code "view"} — opens an {@link OperationViewerDialog} on a new background thread.</li>
 * <li>{@code "md5"} — brings this client's saved operation XML files in line with a list of
 * {@code opName#md5} pairs sent by the server: files that are outdated or no longer on the server are deleted, the
 * checksum file {@code opsmd5.txt} is rewritten, and the missing operations are requested with {@code getops getall}
 * or {@code getops getsome#<names>}. If nothing is missing, the operation viewer is opened directly.</li>
 * </ul>
 * The class comment on this last branch is self-aware about a known limitation: MD5 mismatches caused by a
 * hand-edited or manually-updated local file are not proactively re-synced ("meh, I can't account for player
 * stupidity"). This class is client-inbound only — {@link #parseReplyArgs(String)} and
 * {@link #parseArguments(String)} are empty stubs.
 *
 * @author Spork
 *       <p>
 *       The OperationCommand class handles the Operation Viewer
 *
 */
public class OperationCommand extends Command {
    private final static MMLogger LOGGER = MMLogger.create(OperationCommand.class);

    /**
     * Constructs a client-side instance bound to {@code client}, as required by the {@link Command} contract.
     */
    public OperationCommand(IClient client) {
        super(client);
    }

    /**
     * Dispatches on the sub-command token ({@code "add"}, {@code "view"}, or {@code "md5"}) following the prefix;
     * see the class-level docs for what each sub-command does. Any other token falls through to the
     * {@code default} case, which only logs at debug level and does nothing.
     *
     * @param input the full raw protocol line, prefix included
     */
    @Override
    public void execute(String input) {
        OperationViewerDialog operationViewerDialog;
        StringTokenizer stringTokenizer = decode(input);
        String cmd = stringTokenizer.nextToken().trim();

        switch (cmd.toLowerCase()) {
            case "add":
                String name = stringTokenizer.nextToken().trim();
                MMNetXStream xml = new MMNetXStream();
                // the rest of the line, as a setting's value may contain the delimiter
                String xmlText = stringTokenizer.nextToken("").substring(IClient.COMMAND_DELIMITER.length());
                Properties properties = (Properties) xml.fromXML(xmlText);
                Operation operation = new Operation(name, new DefaultOperation(), properties);
                String folder = "./data/operations/xml";
                String fileName = String.format("%s.xml", name);
                operation.writeToXmlFile(folder, fileName);
                break;
            case "view":
                operationViewerDialog = new OperationViewerDialog(client.getMainFrame(), client);
                new Thread(operationViewerDialog).start();
                break;
            case "md5":
                // a server without operations sends an empty list
                synchronizeOperations(stringTokenizer.hasMoreTokens() ? stringTokenizer.nextToken() : "");
                break;
            default:
                LOGGER.debug("Default case reached in OperationCommand command");
                break;
        }

    }

    /**
     * Compares the operations saved on this computer with the server's. Files the server no longer has, or has
     * changed, are deleted and the missing ones requested; if nothing is missing, the viewer is opened.
     *
     * @param serverList the server's operations as {@code name#md5#name#md5...}, possibly empty
     */
    private void synchronizeOperations(String serverList) {
        Map<String, String> serverMd5s = new TreeMap<>();
        StringTokenizer tokenizer = new StringTokenizer(serverList, "#");
        while (tokenizer.countTokens() >= 2) {
            String opName = tokenizer.nextToken();
            serverMd5s.put(opName, tokenizer.nextToken());
        }

        Path md5File = Path.of("data/operations/opsmd5.txt");
        Map<String, String> localMd5s = readMd5File(md5File);
        File xmlFolder = new File("data/operations/xml");
        List<String> opsToGet = new ArrayList<>();

        for (Map.Entry<String, String> serverMd5 : serverMd5s.entrySet()) {
            String opName = serverMd5.getKey();
            boolean hasCurrentVersion = serverMd5.getValue().equalsIgnoreCase(localMd5s.get(opName));
            if (!hasCurrentVersion || !new File(xmlFolder, opName + ".xml").exists()) {
                opsToGet.add(opName);
            }
        }

        File[] xmlFiles = xmlFolder.listFiles((folder, name) -> name.endsWith(".xml"));
        if (xmlFiles != null) {
            for (File xmlFile : xmlFiles) {
                String opName = xmlFile.getName().replace(".xml", "");
                if (!serverMd5s.containsKey(opName) || opsToGet.contains(opName)) {
                    xmlFile.delete();
                }
            }
        }

        // Players who edit the downloaded files by hand are not noticed: only the recorded checksums are compared.
        if (!localMd5s.equals(serverMd5s)) {
            writeMd5File(md5File, serverMd5s);
        }

        if (opsToGet.isEmpty()) {
            new Thread(new OperationViewerDialog(client.getMainFrame(), client)).start();
        } else if (opsToGet.size() == serverMd5s.size()) {
            client.sendChat(String.format("%sgetops getall", IClient.CAMPAIGN_PREFIX));
        } else {
            client.sendChat(String.format("%sgetops getsome#%s",
                  IClient.CAMPAIGN_PREFIX,
                  String.join("#", opsToGet)));
        }
    }

    private static Map<String, String> readMd5File(Path md5File) {
        Map<String, String> md5s = new TreeMap<>();
        if (!Files.exists(md5File)) {
            return md5s;
        }

        try {
            for (String line : Files.readAllLines(md5File)) {
                String[] parts = line.split("#");
                if (parts.length == 2) {
                    md5s.put(parts[0], parts[1]);
                }
            }
        } catch (IOException ex) {
            LOGGER.error(ex, "Unable to read {}", md5File);
        }
        return md5s;
    }

    private static void writeMd5File(Path md5File, Map<String, String> md5s) {
        List<String> lines = new ArrayList<>();
        md5s.forEach((opName, md5) -> lines.add(opName + "#" + md5));

        try {
            Files.write(md5File, lines);
        } catch (IOException ex) {
            LOGGER.error(ex, "Unable to write {}", md5File);
        }
    }

    /**
     * No-op. This command is client-inbound only; it is never sent as a request awaiting a coded reply.
     */
    @Override
    public void parseReplyArgs(String s) {

    }

    /**
     * No-op. This command is never dispatched server-side through the {@link ServerCommand} path (see
     * {@link Command} class-level docs), so there are no server-bound arguments to parse.
     */
    @Override
    public void parseArguments(String s) {

    }
}
