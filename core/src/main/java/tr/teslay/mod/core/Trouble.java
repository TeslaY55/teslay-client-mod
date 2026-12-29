package tr.teslay.mod.core;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import javax.net.ssl.SSLException;

/** Why the main server was not reached: a word for the menu, the whole story in teslay-mod-log.txt. */
final class Trouble {
    private static final int LONGEST = 64 * 1024;

    private Trouble() {
    }

    static String kind(Throwable error) {
        if (error instanceof UnknownHostException) {
            return "net.name";
        }
        if (Socket8.untrusted(error)) {
            return "net.trust";
        }
        if (error instanceof SSLException) {
            return "net.secure";
        }
        if (error instanceof SocketTimeoutException) {
            return "net.slow";
        }
        String said = String.valueOf(error.getMessage());
        return said.startsWith("refused: ") ? "net.refused" : "net.cut";
    }

    static synchronized void write(Path folder, Throwable error) {
        StringBuilder text = new StringBuilder(new Date() + "  Java " + System.getProperty("java.version") + "  " + System.getProperty("os.name") + "\r\n");
        int depth = 0;
        for (Throwable cause = error; cause != null && depth < 6; cause = cause.getCause(), depth++) {
            text.append("  ").append(String.valueOf(cause).replaceAll("\\p{Cntrl}", " ")).append("\r\n");
            for (Throwable other : cause.getSuppressed()) {
                text.append("    ").append(String.valueOf(other.getMessage()).replaceAll("\\p{Cntrl}", " ")).append("\r\n");
            }
        }
        try {
            Path file = folder.resolve("teslay-mod-log.txt");
            Files.createDirectories(folder);
            byte[] before = Files.exists(file) && Files.size(file) < LONGEST ? Files.readAllBytes(file) : new byte[0];
            byte[] now = text.toString().getBytes(StandardCharsets.UTF_8);
            byte[] all = java.util.Arrays.copyOf(before, before.length + now.length);
            System.arraycopy(now, 0, all, before.length, now.length);
            Files.write(file, all);
        } catch (IOException | RuntimeException none) {
            // the menu still shows the short reason
        }
    }
}
