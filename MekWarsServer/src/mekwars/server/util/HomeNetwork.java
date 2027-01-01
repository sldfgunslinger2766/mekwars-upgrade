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
package mekwars.server.util;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;
import mekwars.common.util.RouterPorts;

/**
 * Lets players reach a server that runs in a home network: it opens the ports of the server in the router, if the
 * setting UPNP in {@code serverconfig.txt} is on.
 * <p>
 * It also gives each player the right address of a battle whose host is in the network of the server. Players in this
 * network need the address of the computer there, and all others need the one of the router.
 */
public class HomeNetwork {
    private static final MMLogger LOGGER = MMLogger.create(HomeNetwork.class);

    /** The setting in {@code serverconfig.txt} */
    public static final String SETTING = "UPNP";
    /** How often to check for a restart of the router or a new address, in minutes */
    private static final int CHECK_MINUTES = 15;

    private final RouterPorts routerPorts;
    private volatile boolean isEnabled = false;
    /** The address of the router in the internet, and the one of this computer behind it; {@code null} if not known */
    private volatile @Nullable String publicAddress;
    private volatile @Nullable String localAddress;

    public HomeNetwork() {
        this(new RouterPorts(Path.of("data", "open-router-ports.txt")));
    }

    HomeNetwork(RouterPorts routerPorts) {
        this.routerPorts = routerPorts;
    }

    /**
     * Opens the ports of the server. This returns at once; the result is in the log later.
     *
     * @param setting the value of the setting UPNP
     * @param ports   the ports of the server
     */
    public void start(@Nullable String setting, List<Integer> ports) {
        isEnabled = RouterPorts.isOn(setting);
        routerPorts.prepareLater(isEnabled);
        if (!isEnabled) {
            return;
        }
        LOGGER.info("Asking the router to open the ports {}...", ports);
        List<CompletableFuture<Void>> requests = ports.stream().map(this::open).toList();
        CompletableFuture.allOf(requests.toArray(CompletableFuture[]::new)).thenRunAsync(this::readAddresses);
        routerPorts.repeat(() -> {
            routerPorts.reopen();
            readAddresses();
        }, CHECK_MINUTES);
    }

    private CompletableFuture<Void> open(int port) {
        return routerPorts.openLater(port).thenAccept(result -> logResult(port, result));
    }

    private static void logResult(int port, RouterPorts.Result result) {
        switch (result) {
            case OPENED -> LOGGER.info("The router lets players reach port {}.", port);
            case ALREADY_OPEN -> LOGGER.info("The router already forwards port {} to this computer.", port);
            case OCCUPIED -> LOGGER.warn("The router forwards port {} to another computer. Remove this rule in the "
                                               + "router, or change the port.", port);
            case REFUSED -> LOGGER.warn("The router did not open port {}. Forward it by hand.", port);
            case NO_ROUTER -> LOGGER.warn("Port {} is not open: no router with UPnP was found. Turn on UPnP in the "
                                                + "router, or forward the port by hand.", port);
        }
    }

    private void readAddresses() {
        String address = routerPorts.getExternalAddress();
        if (address == null) {
            // the router does not answer now; the last known address is better than none
            return;
        }
        String local = routerPorts.getLocalAddress();
        boolean isNew = !address.equals(publicAddress);
        localAddress = local;
        if (RouterPorts.isPublic(address)) {
            publicAddress = address;
            if (isNew) {
                LOGGER.info("The address of this server for players in the internet: {}", address);
            }
        } else {
            publicAddress = null;
            LOGGER.warn("The router has the address {}, which nobody can reach from the internet. Your provider or a "
                              + "second router is in between. Players need a VPN, or you need an address of your own "
                              + "from your provider.", address);
        }
    }

    /**
     * @return the address of this computer in the network of the router, or {@code null} if it is not known. Computers
     *       with several networks, for example for a VPN, often give another one for their own name.
     */
    public @Nullable String getLocalAddress() {
        return localAddress;
    }

    /**
     * Opens the port of a battle on this computer, if the setting is on.
     *
     * @param port the port
     */
    public void openBattlePort(int port) {
        if (isEnabled) {
            open(port);
        }
    }

    /**
     * Closes the port of a battle again.
     *
     * @param port the port
     */
    public void closeBattlePort(int port) {
        if (isEnabled) {
            routerPorts.closeLater(port);
        }
    }

    /**
     * Finds the address under which a player can join a battle.
     *
     * @param hostAddress the address of the host, as the server knows it
     * @param player      the address from which the player is connected to the server, or {@code null}
     *
     * @return the address for this player, which is the given one unless the host is in the network of the server
     */
    public String getAddressFor(String hostAddress, @Nullable InetAddress player) {
        String router = publicAddress;
        String computer = localAddress;
        // a host can send any text, which must not cause a search for the name of a computer
        boolean isNumeric = hostAddress.matches("[0-9.]+|[0-9a-fA-F:.%]*:[0-9a-zA-Z:.%]*");
        if ((router == null) || (player == null) || !isNumeric) {
            return hostAddress;
        }
        try {
            InetAddress host = InetAddress.getByName(hostAddress);
            if (!RouterPorts.isLocal(host) || player.isLoopbackAddress()) {
                return hostAddress;
            }
            if (!RouterPorts.isLocal(player)) {
                return router;
            }
            return (host.isLoopbackAddress() && (computer != null)) ? computer : hostAddress;
        } catch (UnknownHostException exception) {
            return hostAddress;
        }
    }
}
