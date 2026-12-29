package tr.teslay.mod.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The skins of the bots: the one their server gave them, else the one of that name at Mojang, else Steve. */
final class Faces {
    private static final Map<String, Raster> KNOWN = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> ASKED = new ConcurrentHashMap<>();
    private static final int MOST = 1000;
    private static Raster steve;
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "TeslaY skins");
        thread.setDaemon(true);
        return thread;
    });

    private Faces() {}

    static Raster of(Bot bot) {
        boolean served = bot.skin.matches("[0-9a-f]{32,64}");
        String key = served ? bot.skin : "name:" + bot.name;
        Raster known = KNOWN.get(key);
        if (known != null) {
            return known;
        }
        if (ASKED.size() < MOST && (served || bot.name.matches("[A-Za-z0-9_]{3,16}")) && ASKED.putIfAbsent(key, true) == null) {
            WORK.execute(() -> {
                try {
                    String hash = served ? bot.skin : hash(bot.name);
                    if (hash != null) {
                        Raster skin = Png.read(get("https://textures.minecraft.net/texture/" + hash));
                        if (skin.wide >= 64 && skin.tall >= 32) {
                            KNOWN.put(key, skin);
                        }
                    }
                    Thread.sleep(250);
                } catch (IOException | RuntimeException none) {
                    // Steve stays
                } catch (InterruptedException over) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        return steve();
    }

    private static Raster steve() {
        if (steve == null) {
            for (String path : new String[] {"entity/player/wide/steve.png", "entity/steve.png"}) {
                try {
                    steve = Png.read(Type.read("assets/minecraft/textures/" + path));
                    break;
                } catch (IOException missing) {
                    steve = null;
                }
            }
            if (steve == null) {
                steve = new Raster(64, 64);
                java.util.Arrays.fill(steve.pixels, 0xFF4A4358);
            }
        }
        return steve;
    }

    private static String hash(String name) throws IOException {
        JsonObject found = json(get("https://api.mojang.com/users/profiles/minecraft/" + name));
        String id = Bot.text(found, "id");
        if (!id.matches("[0-9a-f]{32}")) {
            return null;
        }
        JsonObject profile = json(get("https://sessionserver.mojang.com/session/minecraft/profile/" + id));
        for (JsonElement property : profile.getAsJsonArray("properties")) {
            JsonObject one = property.getAsJsonObject();
            if ("textures".equals(Bot.text(one, "name"))) {
                JsonObject textures = json(Base64.getDecoder().decode(Bot.text(one, "value"))).getAsJsonObject("textures");
                String url = textures.has("SKIN") ? Bot.text(textures.getAsJsonObject("SKIN"), "url") : "";
                String hash = url.substring(url.lastIndexOf('/') + 1);
                return hash.matches("[0-9a-f]{32,64}") ? hash : null;
            }
        }
        return null;
    }

    private static JsonObject json(byte[] text) {
        return new JsonParser().parse(new String(text, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static byte[] get(String address) throws IOException {
        HttpURLConnection link = (HttpURLConnection) new URL(address).openConnection();
        link.setConnectTimeout(6000);
        link.setReadTimeout(6000);
        link.setInstanceFollowRedirects(false);
        if (link.getResponseCode() != 200) {
            link.disconnect();
            throw new IOException("answer " + link.getResponseCode());
        }
        try (InputStream in = link.getInputStream()) {
            return Type.bytes(in, 1 << 19);
        }
    }
}
