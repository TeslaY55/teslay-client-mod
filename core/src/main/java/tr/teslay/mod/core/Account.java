package tr.teslay.mod.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** The Discord account this game is linked to: a token of the main server and a secret only this game knows. */
final class Account {
    private final Path file;
    String token = "";
    String user = "";
    private String secret = "";
    /** The clients this game has seen, in that order, and what the player calls them ("" = "Client 1", "Client 2", ...). */
    private final Map<String, String> clients = new LinkedHashMap<>();

    Account(Path folder) {
        this.file = folder.resolve("teslay-mod.json");
        try {
            JsonObject saved = new JsonParser().parse(new String(Files.readAllBytes(this.file), StandardCharsets.UTF_8)).getAsJsonObject();
            this.token = Bot.text(saved, "token");
            this.user = Bot.text(saved, "user");
            this.secret = Bot.text(saved, "secret");
            if (saved.has("clients")) {
                for (Map.Entry<String, JsonElement> one : saved.getAsJsonObject("clients").entrySet()) {
                    this.clients.put(one.getKey(), one.getValue().getAsString());
                }
            }
        } catch (IOException | RuntimeException none) {
            this.token = "";
        }
        if (this.secret.length() != 64) {
            byte[] bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            this.secret = hex(bytes);
            this.token = "";
        }
    }

    boolean linked() {
        return this.token.length() == 64;
    }

    void save() {
        JsonObject saved = new JsonObject();
        saved.addProperty("token", this.token);
        saved.addProperty("user", this.user);
        saved.addProperty("secret", this.secret);
        JsonObject clients = new JsonObject();
        this.clients.forEach(clients::addProperty);
        saved.add("clients", clients);
        try {
            Files.createDirectories(this.file.getParent());
            Path fresh = this.file.resolveSibling("teslay-mod.json.tmp");
            Files.write(fresh, saved.toString().getBytes(StandardCharsets.UTF_8));
            Files.move(fresh, this.file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException error) {
            // the link lasts until the game closes
        }
    }

    int place(String client) {
        if (!this.clients.containsKey(client)) {
            this.clients.put(client, "");
            save();
        }
        return new ArrayList<>(this.clients.keySet()).indexOf(client);
    }

    String name(String client) {
        int place = place(client);
        String own = this.clients.get(client);
        return own.isEmpty() ? "Client " + (place + 1) : own;
    }

    void rename(String client, String name) {
        this.clients.put(client, name.trim());
        save();
    }

    /** What proves this game to one client; another client cannot use it. */
    String proof(String client) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(this.secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return hex(mac.doFinal(client.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException(error);
        }
    }

    /** The short code the client's screen shows beside its question. */
    String code(String client) {
        try {
            String hash = hex(MessageDigest.getInstance("SHA-256").digest(proof(client).getBytes(StandardCharsets.UTF_8))).toUpperCase(Locale.ROOT);
            return hash.substring(0, 3) + "-" + hash.substring(3, 6);
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException(error);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder();
        for (byte value : bytes) {
            out.append(String.format("%02x", value & 0xFF));
        }
        return out.toString();
    }
}
