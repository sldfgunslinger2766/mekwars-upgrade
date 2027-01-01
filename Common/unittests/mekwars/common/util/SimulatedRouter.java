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
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.MulticastSocket;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Answers in the network like a home router with UPnP, so that tests can use the real search and the real messages of
 * MegaMek. It keeps the rules in memory and forwards nothing. It only answers programs of this computer, which find it
 * at the address of this computer.
 */
final class SimulatedRouter implements AutoCloseable {
    private static final String SERVICE = "urn:schemas-upnp-org:service:WANIPConnection:1";
    private static final String SEARCH_ADDRESS = "239.255.255.250";
    private static final int SEARCH_PORT = 1900;
    private static final int NO_SUCH_RULE = 714;
    private static final int RULE_OF_ANOTHER = 718;
    private static final int FAILED = 501;

    /** A rule of the router, for one TCP port of it. */
    record Rule(String address, int port, String description) {}

    final Map<Integer, Rule> rules = new ConcurrentHashMap<>();
    volatile String externalAddress = "203.0.113.5";
    /** Answers all requests to open or close a port with an error */
    volatile boolean isRefusing = false;
    /** How long it takes to answer after it has opened a port */
    volatile int openingMillis = 0;

    private final MulticastSocket searchSocket;
    private final HttpServer httpServer;
    private final ExecutorService executor = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "Simulated Router");
        thread.setDaemon(true);
        return thread;
    });

    SimulatedRouter() throws IOException {
        httpServer = HttpServer.create(new InetSocketAddress(0), 0);
        httpServer.createContext("/description.xml", this::describe);
        httpServer.createContext("/control", this::control);
        httpServer.setExecutor(executor);
        httpServer.start();

        searchSocket = new MulticastSocket(null);
        // Windows has a service of its own on this port
        searchSocket.setReuseAddress(true);
        searchSocket.bind(new InetSocketAddress(SEARCH_PORT));
        InetSocketAddress group = new InetSocketAddress(SEARCH_ADDRESS, SEARCH_PORT);
        for (NetworkInterface network : NetworkInterface.networkInterfaces().toList()) {
            try {
                if (network.isUp() && network.supportsMulticast()) {
                    searchSocket.joinGroup(group, network);
                }
            } catch (IOException exception) {
                // an interface without IPv4; the others are enough
                continue;
            }
        }
        executor.execute(this::answerSearches);
    }

    private static boolean isThisComputer(InetAddress address) throws SocketException {
        return NetworkInterface.getByInetAddress(address) != null;
    }

    private void answerSearches() {
        while (!searchSocket.isClosed()) {
            try {
                DatagramPacket request = new DatagramPacket(new byte[2048], 2048);
                searchSocket.receive(request);
                String text = new String(request.getData(), 0, request.getLength(), StandardCharsets.US_ASCII);
                if (text.startsWith("M-SEARCH") && text.contains(SERVICE) && isThisComputer(request.getAddress())) {
                    answer(request);
                }
            } catch (IOException exception) {
                // closed, or a search that cannot be answered
                continue;
            }
        }
    }

    private void answer(DatagramPacket request) throws IOException {
        String address = request.getAddress().getHostAddress();
        String location = "http://" + address + ":" + httpServer.getAddress().getPort() + "/description.xml";
        byte[] answer = ("HTTP/1.1 200 OK\r\nCACHE-CONTROL: max-age=120\r\nST: " + SERVICE + "\r\nUSN: uuid:test::"
                               + SERVICE + "\r\nEXT:\r\nSERVER: Test UPnP/1.1\r\nLOCATION: " + location
                               + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII);
        // MegaMek wants the answer from the address that the answer names
        try (DatagramSocket socket = new DatagramSocket(new InetSocketAddress(request.getAddress(), 0))) {
            socket.send(new DatagramPacket(answer, answer.length, request.getSocketAddress()));
        }
    }

    private void describe(HttpExchange exchange) throws IOException {
        send(exchange, 200, """
              <?xml version="1.0"?>
              <root xmlns="urn:schemas-upnp-org:device-1-0"><device>
              <deviceType>urn:schemas-upnp-org:device:InternetGatewayDevice:1</deviceType>
              <deviceList><device><serviceList><service>
              <serviceType>%s</serviceType><controlURL>/control</controlURL>
              </service></serviceList></device></deviceList></device></root>
              """.formatted(SERVICE));
    }

    private void control(HttpExchange exchange) throws IOException {
        String request = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (!isThisComputer(exchange.getRemoteAddress().getAddress())) {
            sendError(exchange, FAILED);
            return;
        }
        String header = exchange.getRequestHeaders().getFirst("SOAPAction");
        String action = header.replaceAll("^.*#|\"$", "");
        switch (action) {
            case "GetExternalIPAddress" ->
                  sendResult(exchange, action, "<NewExternalIPAddress>" + externalAddress + "</NewExternalIPAddress>");
            case "GetSpecificPortMappingEntry" -> {
                Rule rule = rules.get(getPort(request, "NewExternalPort"));
                if (rule == null) {
                    sendError(exchange, NO_SUCH_RULE);
                } else {
                    sendResult(exchange, action, "<NewInternalPort>" + rule.port() + "</NewInternalPort>"
                          + "<NewInternalClient>" + rule.address() + "</NewInternalClient><NewEnabled>1</NewEnabled>"
                          + "<NewPortMappingDescription>" + rule.description() + "</NewPortMappingDescription>"
                          + "<NewLeaseDuration>0</NewLeaseDuration>");
                }
            }
            case "AddPortMapping" -> addRule(exchange, action, request);
            case "DeletePortMapping" -> {
                if (isRefusing) {
                    sendError(exchange, FAILED);
                } else if (rules.remove(getPort(request, "NewExternalPort")) == null) {
                    sendError(exchange, NO_SUCH_RULE);
                } else {
                    sendResult(exchange, action, "");
                }
            }
            default -> sendError(exchange, 401);
        }
    }

    private void addRule(HttpExchange exchange, String action, String request) throws IOException {
        Rule rule = new Rule(getValue(request, "NewInternalClient"), getPort(request, "NewInternalPort"),
              getValue(request, "NewPortMappingDescription"));
        int externalPort = getPort(request, "NewExternalPort");
        Rule oldRule = rules.get(externalPort);
        if (isRefusing || !"TCP".equals(getValue(request, "NewProtocol"))) {
            sendError(exchange, FAILED);
            return;
        }
        if ((oldRule != null) && !oldRule.address().equals(rule.address())) {
            sendError(exchange, RULE_OF_ANOTHER);
            return;
        }
        rules.put(externalPort, rule);
        try {
            Thread.sleep(openingMillis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        sendResult(exchange, action, "");
    }

    private static String getValue(String request, String name) {
        Matcher matcher = Pattern.compile("<" + name + ">([^<]*)</").matcher(request);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static int getPort(String request, String name) {
        return Integer.parseInt(getValue(request, name));
    }

    private static void sendResult(HttpExchange exchange, String action, String values) throws IOException {
        send(exchange, 200, envelope("<u:" + action + "Response xmlns:u=\"" + SERVICE + "\">" + values + "</u:" + action
                                           + "Response>"));
    }

    /** Real routers report errors with the HTTP status 500. */
    private static void sendError(HttpExchange exchange, int code) throws IOException {
        send(exchange, 500, envelope("<s:Fault><faultcode>s:Client</faultcode><faultstring>UPnPError</faultstring>"
              + "<detail><UPnPError xmlns=\"urn:schemas-upnp-org:control-1-0\"><errorCode>" + code + "</errorCode>"
              + "<errorDescription>Test</errorDescription></UPnPError></detail></s:Fault>"));
    }

    private static String envelope(String body) {
        return "<?xml version=\"1.0\"?><s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\"><s:Body>" + body
                     + "</s:Body></s:Envelope>";
    }

    private static void send(HttpExchange exchange, int status, String text) throws IOException {
        try (exchange) {
            byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/xml; charset=\"utf-8\"");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }

    @Override
    public void close() {
        searchSocket.close();
        httpServer.stop(0);
        executor.shutdownNow();
    }
}
