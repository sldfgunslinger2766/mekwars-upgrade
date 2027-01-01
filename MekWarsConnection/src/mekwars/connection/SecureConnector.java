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
package mekwars.connection;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509ExtendedTrustManager;

/**
 * Opens encrypted connections to servers.
 * <p>
 * Servers normally have a certificate that they made themselves. It is accepted if its fingerprint is in the
 * {@link KnownServers}; the {@link TrustQuestion} decides about others. A certificate that an authority has issued for
 * the address of the server is always accepted, as in a web browser.
 */
public final class SecureConnector {
    /** The only version of TLS in use: there are no older clients that would need another one */
    static final String PROTOCOL = "TLSv1.3";
    private static final int HANDSHAKE_TIMEOUT = 15_000;
    /** The seconds after which a connection is closed even if the other side does not take the last data */
    private static final int LINGER_SECONDS = 5;

    private final KnownServers knownServers;
    private final TrustQuestion question;
    private final KeyStore authorities;

    /**
     * @param knownServers the servers that are already trusted
     * @param question     decides about others
     */
    public SecureConnector(KnownServers knownServers, TrustQuestion question) {
        this(knownServers, question, null);
    }

    /**
     * @param authorities the certificates that count as authorities, or {@code null} for those of Java
     */
    SecureConnector(KnownServers knownServers, TrustQuestion question, KeyStore authorities) {
        this.knownServers = knownServers;
        this.question = question;
        this.authorities = authorities;
    }

    /**
     * Connects to a server. Nothing is sent before the server has proved who it is.
     *
     * @param host           the address of the server
     * @param port           its port
     * @param connectTimeout how long to wait for an answer, in milliseconds
     *
     * @return the encrypted connection, without a timeout for reading
     *
     * @throws UntrustedServerException if the certificate of the server is not trusted
     * @throws IOException              if there is no encrypted connection
     */
    public Socket connect(String host, int port, int connectTimeout) throws IOException {
        try {
            return connectOnce(host, port, connectTimeout);
        } catch (UntrustedServerException server) {
            // The connection is closed while somebody thinks about it, because the server does not wait that long
            if (knownServers.isFixed() || !question.isTrusted(server)) {
                throw server;
            }
            knownServers.add(host, server.getFingerprint());
        }
        return connectOnce(host, port, connectTimeout);
    }

    /**
     * Connects once to find out whether a server is trusted, for programs that then use HTTPS.
     *
     * @param host           the address of the server
     * @param port           its port
     * @param connectTimeout how long to wait for an answer, in milliseconds
     *
     * @return the server, which makes sure that later connections reach the same one
     *
     * @throws IOException if the server is not trusted or does not answer
     */
    public TrustedServer confirm(String host, int port, int connectTimeout) throws IOException {
        String fingerprint;
        try (SSLSocket socket = (SSLSocket) connect(host, port, connectTimeout)) {
            fingerprint = Fingerprint.of(socket.getSession().getPeerCertificates()[0]);
        } catch (CertificateException ex) {
            throw new IOException("The certificate of the server is damaged", ex);
        }
        return new TrustedServer(fingerprint,
              createFactory(new ServerCheck(host, port, KnownServers.only(fingerprint))));
    }

    private SSLSocket connectOnce(String host, int port, int connectTimeout) throws IOException {
        ServerCheck check = new ServerCheck(host, port, knownServers);
        Socket plainSocket = new Socket();
        try {
            plainSocket.connect(new InetSocketAddress(host, port), connectTimeout);
            plainSocket.setSoTimeout(HANDSHAKE_TIMEOUT);
            SSLSocket socket = (SSLSocket) createFactory(check).createSocket(plainSocket, host, port, true);
            socket.setEnabledProtocols(new String[] { PROTOCOL });
            // Without it, certificates of authorities would count for every address
            SSLParameters parameters = socket.getSSLParameters();
            parameters.setEndpointIdentificationAlgorithm("HTTPS");
            socket.setSSLParameters(parameters);
            socket.startHandshake();
            socket.setSoTimeout(0);
            socket.setSoLinger(true, LINGER_SECONDS);
            return socket;
        } catch (IOException | RuntimeException ex) {
            plainSocket.close();
            if (check.failure != null) {
                throw check.failure;
            }
            throw ex;
        }
    }

    private static SSLSocketFactory createFactory(ServerCheck check) throws IOException {
        try {
            SSLContext context = SSLContext.getInstance(PROTOCOL);
            context.init(null, new TrustManager[] { check }, null);
            return context.getSocketFactory();
        } catch (GeneralSecurityException ex) {
            throw new IOException("Encryption is not available", ex);
        }
    }

    /** Checks the certificate of one server. */
    private final class ServerCheck extends X509ExtendedTrustManager {
        private final String host;
        private final int port;
        private final KnownServers trusted;
        private volatile IOException failure;

        private ServerCheck(String host, int port, KnownServers trusted) {
            this.host = host;
            this.port = port;
            this.trusted = trusted;
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType, Socket socket)
              throws CertificateException {
            String fingerprint = Fingerprint.of(chain[0]);
            try {
                String known = trusted.getFingerprint(host);
                boolean isTrusted = fingerprint.equals(known)
                                          || (!trusted.isFixed() && isIssuedByAuthority(chain, authType, socket));
                if (!isTrusted) {
                    failure = new UntrustedServerException(host, port, fingerprint, known != null);
                }
            } catch (IOException ex) {
                failure = ex;
            }
            if (failure != null) {
                throw new CertificateException(failure);
            }
        }

        private boolean isIssuedByAuthority(X509Certificate[] chain, String authType, Socket socket) {
            try {
                TrustManagerFactory factory =
                      TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
                factory.init(authorities);
                for (TrustManager manager : factory.getTrustManagers()) {
                    if (manager instanceof X509ExtendedTrustManager authorityCheck) {
                        authorityCheck.checkServerTrusted(chain, authType, socket);
                        return true;
                    }
                }
                return false;
            } catch (GeneralSecurityException ex) {
                // the normal case: the server made its certificate itself
                return false;
            }
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType, SSLEngine engine)
              throws CertificateException {
            throw new CertificateException("Not supported");
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            throw new CertificateException("Not supported");
        }

        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType, Socket socket)
              throws CertificateException {
            throw new CertificateException("Not supported");
        }

        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType, SSLEngine engine)
              throws CertificateException {
            throw new CertificateException("Not supported");
        }

        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            throw new CertificateException("Not supported");
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
            return new X509Certificate[0];
        }
    }
}
