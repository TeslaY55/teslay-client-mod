package tr.teslay.mod.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class Bot {
    public final String client;
    public final String id;
    public final String name;
    public final String server;
    public final String version;
    public final String status;
    public final boolean playable;
    public final boolean busy;
    public final int health;
    public final int food;
    public final long uptime;
    public final int protocol;
    /** The texture its server gave it, or "". */
    public final String skin;

    Bot(String client, JsonObject from) {
        this.client = client;
        this.id = text(from, "id");
        this.name = text(from, "name");
        this.server = text(from, "server");
        this.version = text(from, "version");
        this.status = text(from, "status");
        this.playable = flag(from, "playable");
        this.busy = flag(from, "busy");
        this.health = number(from, "health");
        this.food = number(from, "food");
        this.uptime = number(from, "uptime");
        this.protocol = number(from, "protocol");
        this.skin = text(from, "skin");
    }

    public boolean online() {
        return "online".equals(this.status);
    }

    public boolean running() {
        return !"offline".equals(this.status);
    }

    static String text(JsonObject from, String name) {
        JsonElement value = from.get(name);
        return value == null || !value.isJsonPrimitive() ? "" : value.getAsString();
    }

    static boolean flag(JsonObject from, String name) {
        return "true".equals(text(from, name));
    }

    static int number(JsonObject from, String name) {
        try {
            return (int) Math.ceil(Double.parseDouble(text(from, name)));
        } catch (NumberFormatException none) {
            return -1;
        }
    }
}
