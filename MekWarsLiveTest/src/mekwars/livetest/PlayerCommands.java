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
package mekwars.livetest;

import java.awt.Component;
import java.awt.Container;
import java.awt.Frame;
import java.awt.Window;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JEditorPane;
import javax.swing.SwingUtilities;

import megamek.client.Client;
import mekwars.client.MWClient;
import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.CMainFrame;
import mekwars.common.threads.ClientThread;

/**
 * Does in the running client what the test asks for. The test writes one command per line into the file
 * {@code <player>.commands}; the answers are in the log of the player.
 */
final class PlayerCommands implements Runnable {
    private static final int PAUSE = 250;
    private static final int CHAT_ROUNDS = 3;

    private final Path folder;
    private final String player;
    private final Log log;
    private final Map<JEditorPane, String> knownChat = new HashMap<>();
    private MWClient client;
    private BattlePlayer battlePlayer;

    PlayerCommands(Path folder, String player, Log log) {
        this.folder = folder;
        this.player = player;
        this.log = log;
    }

    @Override
    public void run() {
        try {
            client = waitForClient();
            battlePlayer = new BattlePlayer(log);
            log.add("STARTED");
            Path commands = folder.resolve(player + ".commands");
            int done = 0;
            int round = 0;
            while (true) {
                Thread.sleep(PAUSE);
                // A move changes the map in the window. MegaMek may only do that in the window's own thread: in another
                // one, both can change the same list, and the window can hang for good.
                SwingUtilities.invokeAndWait(this::playBattles);
                round++;
                if ((round % CHAT_ROUNDS) == 0) {
                    SwingUtilities.invokeAndWait(this::readChat);
                }
                List<String> lines =
                      Files.exists(commands) ? Files.readAllLines(commands, StandardCharsets.UTF_8) : List.of();
                while (done < lines.size()) {
                    execute(lines.get(done));
                    done++;
                }
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (Exception ex) {
            log.add("STOPPED by an error: " + ex + " at " + ex.getStackTrace()[0]);
        }
    }

    private void playBattles() {
        for (ClientThread battle : new ArrayList<>(client.getMMClients())) {
            battlePlayer.play(battle.getMMClient());
        }
    }

    /** The main window appears when the client has signed on and read all data. */
    private static MWClient waitForClient() throws InterruptedException {
        while (true) {
            Thread.sleep(PAUSE);
            for (Window window : Window.getWindows()) {
                if (window.isShowing() && (window instanceof CMainFrame frame)
                          && (frame.client instanceof MWClient mekWarsClient)) {
                    return mekWarsClient;
                }
            }
        }
    }

    private void execute(String line) {
        String[] words = line.split(" ", 2);
        String argument = (words.length > 1) ? words[1] : "";
        log.add("COMMAND " + words[0] + (argument.contains("register") ? "" : ' ' + argument));
        // Some commands wait for an answer, and the battle must go on meanwhile
        Thread.ofPlatform().daemon().name("Live test command").start(() -> {
            try {
                execute(words[0], argument);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } catch (Exception ex) {
                log.add("ERROR in " + words[0] + ": " + ex);
            }
        });
    }

    private void execute(String command, String argument) throws IOException, InterruptedException {
        switch (command) {
            case "campaign" -> client.sendChat(IClient.CAMPAIGN_PREFIX + "c " + argument);
            case "army" -> createArmy(argument.isBlank() ? Integer.MAX_VALUE : Integer.parseInt(argument));
            case "state" -> logState();
            case "host" -> client.startHost(false, true, false);
            case "stophost" -> client.stopHost();
            case "hosts" -> log.add("HOSTS " + client.getServers().keySet());
            case "join" -> {
                battlePlayer.setReady(false);
                client.startClient(argument, true);
            }
            case "ready" -> battlePlayer.setReady(true);
            case "damage" -> battlePlayer.damage(findBattle());
            case "exchange" -> exchange(Integer.parseInt(argument));
            case "say" -> {
                Client battle = findBattle();
                if (battle == null) {
                    log.add("ERROR in say: there is no battle");
                } else {
                    battle.sendChat(argument);
                }
            }
            case "closebattle" -> closeBattleWindows();
            case "picture" -> savePictures(argument);
            case "exit" -> System.exit(0);
            default -> log.add("ERROR: unknown command " + command);
        }
    }

    /** Exchanges WP for SP. The client has to name the SP, as its window does. */
    private void exchange(int warchestPoints) {
        int supportPoints = client.getPlayer().getWarchest().toSupportPoints(warchestPoints);
        client.sendChat(IClient.CAMPAIGN_PREFIX + "c exchangepoints#support#" + warchestPoints + '#' + supportPoints);
    }

    private Client findBattle() {
        for (ClientThread battle : new ArrayList<>(client.getMMClients())) {
            if ((battle.getMMClient() != null) && battle.getMMClient().isConnected()) {
                return battle.getMMClient();
            }
        }
        return null;
    }

    /** Puts all units into one army. */
    private void createArmy(int mostUnits) throws InterruptedException {
        CPlayer campaignPlayer = client.getPlayer();
        client.sendChat(IClient.CAMPAIGN_PREFIX + "c createarmy#Test");
        for (int i = 0; (i < 40) && campaignPlayer.getArmies().isEmpty(); i++) {
            Thread.sleep(PAUSE);
        }
        int army = campaignPlayer.getArmies().getFirst().getID();
        for (CUnit unit : campaignPlayer.getHangar().stream().limit(mostUnits).toList()) {
            client.sendChat(IClient.CAMPAIGN_PREFIX + "c exm#" + army + ",-1#" + unit.getId());
            Thread.sleep(PAUSE);
        }
        logState();
    }

    private void logState() {
        CPlayer campaignPlayer = client.getPlayer();
        StringBuilder text = new StringBuilder("STATE status=" + client.getMyStatus() + " faction="
                                                     + campaignPlayer.getHouse() + "; money="
                                                     + campaignPlayer.getMoney() + " experience="
                                                     + campaignPlayer.getExp() + " armies="
                                                     + campaignPlayer.getArmies().size() + " units="
                                                     + campaignPlayer.getHangar().size() + " inarmy=");
        text.append(campaignPlayer.getArmies().isEmpty() ? 0
                          : campaignPlayer.getArmies().getFirst().getUnits().size());
        text.append(" startforce=").append(campaignPlayer.getStartForce().isOpen() ? "open" : "closed")
              .append(" month=").append(campaignPlayer.getCampaignMonth().number())
              .append(" downtime=").append(campaignPlayer.getCampaignMonth().isDowntime())
              .append(" wp=").append(campaignPlayer.getWarchest().warchestPoints())
              .append(" sp=").append(campaignPlayer.getSupportPoints());
        for (CUnit unit : new ArrayList<>(campaignPlayer.getHangar())) {
            text.append(" | ").append(unit.getModelName()).append(" #").append(unit.getId()).append(' ')
                  .append(unit.getPilot().getGunnery()).append('/').append(unit.getPilot().getPiloting());
        }
        log.add(text.toString());
    }

    private void savePictures(String name) throws IOException, InterruptedException {
        int number = 0;
        for (Window window : Window.getWindows()) {
            if (window.isShowing() && (window instanceof Frame)) {
                number++;
                Pictures.save(window, folder.resolve(player + '-' + name + '-' + number + ".png"));
            }
        }
        log.add("PICTURES " + number + " of " + name);
    }

    private static void closeBattleWindows() {
        for (Window window : Window.getWindows()) {
            if (window.isShowing() && (window instanceof Frame frame) && frame.getTitle().contains("MegaMek")) {
                SwingUtilities.invokeLater(
                      () -> window.dispatchEvent(new WindowEvent(window, WindowEvent.WINDOW_CLOSING)));
            }
        }
    }

    /** Copies what is new in the chat to the log, with the targets of the links. */
    private void readChat() {
        for (Window window : Window.getWindows()) {
            if (window.isShowing()) {
                List<JEditorPane> panes = new ArrayList<>();
                findPanes(window, panes);
                for (JEditorPane pane : panes) {
                    readChat(pane);
                }
            }
        }
    }

    private void readChat(JEditorPane pane) {
        String text = pane.getText()
                            .replaceAll("(?s)<head>.*?</head>", "")
                            .replaceAll("(?i)<a href=\"([^\"]*)\"[^>]*>", "[$1] ")
                            .replaceAll("<[^>]*>", " ")
                            .replaceAll("\\s+", " ")
                            .trim();
        String known = knownChat.put(pane, text);
        int same = 0;
        while ((known != null) && (same < Math.min(known.length(), text.length()))
                     && (known.charAt(same) == text.charAt(same))) {
            same++;
        }
        if (text.length() > same) {
            log.add("CHAT " + text.substring(same));
        }
    }

    private static void findPanes(Container container, List<JEditorPane> panes) {
        for (Component component : container.getComponents()) {
            if (component instanceof JEditorPane pane) {
                panes.add(pane);
            } else if (component instanceof Container inner) {
                findPanes(inner, panes);
            }
        }
    }
}
