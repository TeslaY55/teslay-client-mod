package tr.teslay.mod.core;

import java.io.BufferedInputStream;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.cert.CertificateException;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;

/** A WebSocket client (RFC 6455) that runs on every Java Minecraft ever shipped with. */
final class Socket8 implements Closeable {
    private static final int LARGEST = 4 << 20;
    private static final SecureRandom RANDOM = new SecureRandom();
    /** Some home networks refuse a few of the addresses DNS gives for the site (188.114.96.7, 188.114.97.7); these serve it as well, and the certificate is checked all the same. */
    private static final String[] SPARE = {"104.21.95.245", "172.67.149.192", "104.16.1.1"};
    private static volatile InetAddress worked;

    static final class Message {
        final boolean binary;
        final byte[] bytes;

        Message(boolean binary, byte[] bytes) {
            this.binary = binary;
            this.bytes = bytes;
        }

        String text() {
            return new String(this.bytes, StandardCharsets.UTF_8);
        }
    }

    private final Socket socket;
    private final DataInputStream in;
    private final OutputStream out;

    /** How one try secures the connection. */
    private enum Way { JAVA, WINDOWS, OLDER }

    Socket8(URI address) throws IOException {
        this(open(address), address);
    }

    private Socket8(Socket socket, URI address) throws IOException {
        this.socket = socket;
        try {
            this.in = new DataInputStream(new BufferedInputStream(socket.getInputStream(), 1 << 16));
            this.out = socket.getOutputStream();
            greet(address);
            socket.setSoTimeout(60000);
        } catch (IOException | RuntimeException error) {
            socket.close();
            throw error;
        }
    }

    private static Socket open(URI address) throws IOException {
        boolean secure = "wss".equals(address.getScheme());
        int port = address.getPort() > 0 ? address.getPort() : secure ? 443 : 80;
        IOException last = null;
        StringBuilder tried = new StringBuilder();
        for (InetAddress target : targets(address.getHost(), secure)) {
            Way way = Way.JAVA;
            while (way != null) {
                Socket plain = new Socket();
                try {
                    plain.setTcpNoDelay(true);
                    plain.setSoTimeout(10000);
                    plain.connect(new InetSocketAddress(target, port), 4000);
                } catch (IOException error) {
                    plain.close();
                    last = error;
                    tried.append(target.getHostAddress()).append(" = ").append(error).append("; ");
                    break;
                }
                try {
                    if (!secure) {
                        return plain;
                    }
                    Socket ready = secured(plain, address.getHost(), port, way);
                    worked = target;
                    return ready;
                } catch (IOException | GeneralSecurityException | RuntimeException error) {
                    plain.close();
                    tried.append(target.getHostAddress()).append(" = ").append(error).append("; ");
                    // A second way that failed too says less than the first one.
                    last = way == Way.JAVA ? error instanceof IOException ? (IOException) error : new SSLException(error) : last;
                    way = way != Way.JAVA ? null : untrusted(error) ? Way.WINDOWS : Way.OLDER;
                }
            }
        }
        if (last == null) {
            throw new UnknownHostException(address.getHost());
        }
        last.addSuppressed(new IOException(tried.toString()));
        throw last;
    }

    private static Set<InetAddress> targets(String host, boolean secure) throws IOException {
        Set<InetAddress> all = new LinkedHashSet<>();
        InetAddress before = worked;
        if (secure && before != null) {
            all.add(before);
        }
        try {
            List<InetAddress> found = Arrays.asList(InetAddress.getAllByName(host));
            all.addAll(found.subList(0, Math.min(found.size(), 4)));
        } catch (UnknownHostException error) {
            if (!secure) {
                throw error;
            }
        }
        if (secure) {
            for (String spare : SPARE) {
                all.add(InetAddress.getByName(spare));
            }
        }
        return all;
    }

    static boolean untrusted(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof CertificateException) {
                return true;
            }
        }
        return false;
    }

    /** Antivirus programs that read web traffic sign it with a certificate only Windows knows, so Windows' own list is asked when Java's says no. */
    private static Socket secured(Socket plain, String host, int port, Way way) throws IOException, GeneralSecurityException {
        TrustManager[] trusted = null;
        if (way == Way.WINDOWS) {
            KeyStore store = KeyStore.getInstance("Windows-ROOT");
            store.load(null, null);
            TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            factory.init(store);
            trusted = factory.getTrustManagers();
        }
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, trusted, null);
        SSLSocket socket = (SSLSocket) context.getSocketFactory().createSocket(plain, host, port, true);
        SSLParameters rules = socket.getSSLParameters();
        rules.setEndpointIdentificationAlgorithm("HTTPS");
        if (way == Way.OLDER) {
            rules.setProtocols(new String[] {"TLSv1.2"});
        }
        socket.setSSLParameters(rules);
        socket.startHandshake();
        return socket;
    }

    private void greet(URI address) throws IOException {
        byte[] key = new byte[16];
        RANDOM.nextBytes(key);
        String host = address.getPort() > 0 ? address.getHost() + ":" + address.getPort() : address.getHost();
        this.out.write(("GET " + address.getRawPath() + " HTTP/1.1\r\nHost: " + host + "\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: "
            + Base64.getEncoder().encodeToString(key) + "\r\nSec-WebSocket-Version: 13\r\nUser-Agent: TeslaY-Mod\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        this.out.flush();
        StringBuilder head = new StringBuilder();
        while (head.length() < 4 || !head.substring(head.length() - 4).equals("\r\n\r\n")) {
            head.append((char) this.in.readUnsignedByte());
            if (head.length() > 8192) {
                throw new IOException("answer too long");
            }
        }
        if (!head.toString().startsWith("HTTP/1.1 101")) {
            throw new IOException("refused: " + head.substring(0, head.indexOf("\r")));
        }
    }

    /** The next message, or null when the other side closed. */
    Message next() throws IOException {
        byte[] joined = new byte[0];
        boolean binary = false;
        while (true) {
            int first = this.in.read();
            if (first < 0) {
                return null;
            }
            int second = this.in.readUnsignedByte();
            long length = second & 0x7F;
            if (length == 126) {
                length = this.in.readUnsignedShort();
            } else if (length == 127) {
                length = this.in.readLong();
            }
            if ((second & 0x80) != 0 || length < 0 || length + joined.length > LARGEST) {
                throw new IOException("unreadable frame");
            }
            byte[] bytes = new byte[(int) length];
            this.in.readFully(bytes);
            int kind = first & 0x0F;
            if (kind == 8) {
                return null;
            } else if (kind == 9) {
                frame(10, bytes, 0, bytes.length);
            } else if (kind <= 2) {
                if (kind != 0) {
                    binary = kind == 2;
                }
                if (joined.length > 0) {
                    byte[] both = java.util.Arrays.copyOf(joined, joined.length + bytes.length);
                    System.arraycopy(bytes, 0, both, joined.length, bytes.length);
                    bytes = both;
                }
                joined = bytes;
                if ((first & 0x80) != 0) {
                    return new Message(binary, joined);
                }
            }
        }
    }

    void text(String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        frame(1, bytes, 0, bytes.length);
    }

    void binary(byte[] bytes, int length) throws IOException {
        frame(2, bytes, 0, length);
    }

    private synchronized void frame(int kind, byte[] bytes, int from, int length) throws IOException {
        byte[] mask = new byte[4];
        RANDOM.nextBytes(mask);
        int head = length < 126 ? 2 : length < 65536 ? 4 : 10;
        byte[] frame = new byte[head + 4 + length];
        frame[0] = (byte) (0x80 | kind);
        frame[1] = (byte) (0x80 | (head == 2 ? length : head == 4 ? 126 : 127));
        for (int i = 0; i < head - 2; i++) {
            frame[head - 1 - i] = i < 4 ? (byte) (length >>> 8 * i) : 0;
        }
        System.arraycopy(mask, 0, frame, head, 4);
        for (int i = 0; i < length; i++) {
            frame[head + 4 + i] = (byte) (bytes[from + i] ^ mask[i & 3]);
        }
        this.out.write(frame);
        this.out.flush();
    }

    @Override
    public void close() {
        try {
            this.socket.close();
        } catch (IOException ignored) {
            // it is gone either way
        }
    }
}
