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
package mekwars.common.util;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.UnknownHostException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.IntPredicate;

import jakarta.annotation.Nullable;
import megamek.common.net.upnp.UPnP;
import megamek.logging.MMLogger;

/**
 * Opens ports in the router of a home network with UPnP, so that others can connect from the internet, and closes them
 * again.
 * <p>
 * It only closes what it opened itself: a port that the user has forwarded by hand stays as it is, and so does one that
 * belongs to another computer. Routers keep an open port for good, so the opened ones are noted in a file. If the
 * program is killed, the next start closes them.
 * <p>
 * The router can take seconds to answer. Methods whose names end with {@code Later} return at once and do their work in
 * a thread of their own, in the order of the calls.
 */
public final class RouterPorts {
    private static final MMLogger LOGGER = MMLogger.create(RouterPorts.class);

    /** What became of a request to open a port. */
    public enum Result {
        /** The port is open until this program closes it. */
        OPENED,
        /** The user has already forwarded the port to this computer. It stays open. */
        ALREADY_OPEN,
        /** The router forwards the port to another computer. */
        OCCUPIED,
        /** The router did not open the port. */
        REFUSED,
        /** There is no router that answers; UPnP is usually turned off in it. */
        NO_ROUTER;

        /** @return {@code true} if others can connect to the port through the router */
        public boolean isOpen() {
            return (this == OPENED) || (this == ALREADY_OPEN);
        }
    }

    /** The router, which tests replace. All methods can block for some seconds. */
    interface Router {
        boolean isAvailable();

        boolean isMapped(int port);

        boolean isMappedHere(int port);

        boolean open(int port);

        boolean close(int port);

        @Nullable String getExternalAddress();

        @Nullable String getLocalAddress();
    }

    /** The router that MegaMek finds. */
    private static final class MegaMekRouter implements Router {
        @Override
        public boolean isAvailable() {
            return UPnP.isUPnPAvailable();
        }

        @Override
        public boolean isMapped(int port) {
            return UPnP.isMappedTCP(port);
        }

        @Override
        public boolean isMappedHere(int port) {
            return UPnP.isMappedTCPToLocalClient(port);
        }

        @Override
        public boolean open(int port) {
            return UPnP.openPortTCP(port);
        }

        @Override
        public boolean close(int port) {
            return UPnP.closePortTCP(port);
        }

        @Override
        public @Nullable String getExternalAddress() {
            return UPnP.getExternalIP();
        }

        @Override
        public @Nullable String getLocalAddress() {
            return UPnP.getLocalIP();
        }
    }

    private final Path recordFile;
    private final Router router;
    private final IntPredicate isUnused;
    /** The ports that this program opened and has to close */
    private final Set<Integer> openedPorts = new TreeSet<>();
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "Router Ports");
        thread.setDaemon(true);
        return thread;
    });
    private boolean isHookAdded = false;
    private boolean isEnding = false;

    /**
     * @param recordFile where to note the opened ports
     */
    public RouterPorts(Path recordFile) {
        this(recordFile, new MegaMekRouter(), RouterPorts::isUnused);
    }

    /**
     * @param recordFile where to note the opened ports
     * @param router     the router
     * @param isUnused   checks that no program of this computer listens on a port
     */
    RouterPorts(Path recordFile, Router router, IntPredicate isUnused) {
        this.recordFile = recordFile;
        this.router = router;
        this.isUnused = isUnused;
    }

    /**
     * @param value the value of a setting
     *
     * @return {@code true} if it turns the setting on
     */
    public static boolean isOn(@Nullable String value) {
        return (value != null) && value.trim().matches("(?i)true|yes|on");
    }

    /**
     * @param address an IP address
     *
     * @return {@code true} if it is one of the internet; {@code false} for those of home networks and for those that
     *       providers share among several customers, who cannot be reached from outside
     */
    public static boolean isPublic(@Nullable String address) {
        if ((address == null) || address.isBlank()) {
            return false;
        }
        try {
            InetAddress parsed = InetAddress.getByName(address);
            byte[] bytes = parsed.getAddress();
            // 100.64.0.0/10, see RFC 6598
            boolean isShared = (bytes.length == 4) && (bytes[0] == 100) && ((bytes[1] & 0xC0) == 64);
            return !isShared && !isLocal(parsed) && !parsed.isAnyLocalAddress();
        } catch (UnknownHostException exception) {
            return false;
        }
    }

    /**
     * @param address an IP address
     *
     * @return {@code true} if only this computer or its network can use it
     */
    public static boolean isLocal(InetAddress address) {
        return address.isLoopbackAddress() || address.isSiteLocalAddress() || address.isLinkLocalAddress();
    }

    /**
     * Gets ready at the start of the program: closes ports that were left open when it was last killed, and looks for the
     * router, so that the first port opens without delay.
     *
     * @param isWanted {@code true} if the user wants to open ports
     */
    public void prepareLater(boolean isWanted) {
        runLater(() -> {
            closeLeftovers();
            if (isWanted) {
                router.isAvailable();
            }
        });
    }

    /**
     * Opens a port. Until the program ends or {@link #closeLater(int)} is called, it stays open.
     *
     * @param port the TCP port
     *
     * @return what became of it
     */
    public CompletableFuture<Result> openLater(int port) {
        CompletableFuture<Result> result = new CompletableFuture<>();
        result.completeOnTimeout(Result.NO_ROUTER, 1, TimeUnit.MINUTES);
        boolean isPlanned = runLater(() -> {
            try {
                result.complete(open(port));
            } catch (RuntimeException exception) {
                LOGGER.error(exception, "Unable to open a port in the router");
                result.complete(Result.REFUSED);
            }
        });
        if (!isPlanned) {
            result.complete(Result.REFUSED);
        }
        return result;
    }

    /**
     * Closes a port, if this program opened it.
     *
     * @param port the TCP port
     */
    public void closeLater(int port) {
        runLater(() -> close(port));
    }

    /**
     * Repeats a task in the thread of this class.
     *
     * @param task    the task
     * @param minutes the time between two runs
     */
    public void repeat(Runnable task, int minutes) {
        executor.scheduleWithFixedDelay(() -> {
            try {
                task.run();
            } catch (RuntimeException exception) {
                LOGGER.error(exception, "Unable to check the router");
            }
        }, minutes, minutes, TimeUnit.MINUTES);
    }

    private boolean runLater(Runnable task) {
        try {
            executor.execute(task);
            return true;
        } catch (RejectedExecutionException exception) {
            // the program ends
            return false;
        }
    }

    /** @return the address of the router in the internet, or {@code null} if it is not known; can block */
    public @Nullable String getExternalAddress() {
        return router.getExternalAddress();
    }

    /** @return the address of this computer in its network, or {@code null} if there is no router; can block */
    public @Nullable String getLocalAddress() {
        return router.getLocalAddress();
    }

    synchronized Result open(int port) {
        if (isEnding) {
            return Result.REFUSED;
        }
        if (!router.isAvailable()) {
            return Result.NO_ROUTER;
        }
        if (router.isMappedHere(port)) {
            if (!openedPorts.contains(port) && !readRecord().contains(port)) {
                return Result.ALREADY_OPEN;
            }
            noteOpened(port);
            return Result.OPENED;
        }
        if (router.isMapped(port)) {
            return Result.OCCUPIED;
        }

        // before the port is open, so that no crash can leave one that nobody knows of
        changeRecord(port, true);
        // a router can also open the port and answer too late
        if (!router.open(port) && !router.isMappedHere(port)) {
            changeRecord(port, false);
            return Result.REFUSED;
        }
        noteOpened(port);
        return Result.OPENED;
    }

    private void noteOpened(int port) {
        openedPorts.add(port);
        if (!isHookAdded) {
            isHookAdded = true;
            Runtime.getRuntime().addShutdownHook(new Thread(this::closeAll, "Router Ports Shutdown"));
        }
    }

    synchronized void close(int port) {
        if (openedPorts.remove(port)) {
            closeInRouter(port);
        }
    }

    private void closeInRouter(int port) {
        // somebody can have given the port to another computer since
        if (!router.isMappedHere(port) || router.close(port)) {
            changeRecord(port, false);
        } else {
            LOGGER.warn("The router did not close port {}. The next start tries it again.", port);
        }
    }

    /** Closes everything when the program ends. */
    synchronized void closeAll() {
        isEnding = true;
        executor.shutdown();
        new ArrayList<>(openedPorts).forEach(this::close);
    }

    /** Closes the ports that this program left open when it was killed, unless another program uses them now. */
    synchronized void closeLeftovers() {
        List<Integer> leftovers = readRecord().stream()
              .filter(port -> !openedPorts.contains(port) && isUnused.test(port))
              .toList();
        if (!leftovers.isEmpty() && router.isAvailable()) {
            leftovers.forEach(this::closeInRouter);
        }
    }

    /** Opens the ports again that the router has forgotten, for example after a restart of the router. */
    public synchronized void reopen() {
        if (isEnding) {
            return;
        }
        List<Integer> forgotten = openedPorts.stream().filter(port -> !router.isMapped(port)).toList();
        forgotten.forEach(router::open);
    }

    private static boolean isUnused(int port) {
        try (ServerSocket socket = new ServerSocket(port)) {
            return socket.isBound();
        } catch (IOException exception) {
            return false;
        }
    }

    private Set<Integer> readRecord() {
        Set<Integer> ports = new TreeSet<>();
        if (Files.exists(recordFile)) {
            try {
                Files.readAllLines(recordFile).stream().map(String::trim)
                      .filter(line -> line.matches("\\d{1,5}"))
                      .map(Integer::valueOf)
                      .filter(port -> (port > 0) && (port <= 65535))
                      .forEach(ports::add);
            } catch (IOException exception) {
                LOGGER.warn("Unable to read {}: {}", recordFile, exception.getMessage());
            }
        }
        return ports;
    }

    private void changeRecord(int port, boolean isOpen) {
        Set<Integer> ports = readRecord();
        boolean isChanged = isOpen ? ports.add(port) : ports.remove(port);
        if (!isChanged) {
            return;
        }
        try {
            if (ports.isEmpty()) {
                Files.deleteIfExists(recordFile);
            } else {
                Files.write(recordFile, ports.stream().map(String::valueOf).toList());
            }
        } catch (IOException exception) {
            LOGGER.warn("Unable to note the open ports of the router in {}: {}", recordFile, exception.getMessage());
        }
    }
}
