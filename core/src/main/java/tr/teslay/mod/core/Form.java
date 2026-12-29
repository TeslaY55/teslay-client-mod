package tr.teslay.mod.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** All settings of one bot, as TeslaY Client's own add and edit forms have them. */
final class Form {
    static final String[] VERSIONS = ("auto,26.3,26.2,26.1.2,26.1.1,26.1,1.21.11,1.21.10,1.21.9,1.21.8,1.21.7,1.21.6,1.21.5,1.21.4,1.21.3,1.21.2,1.21.1,1.21,"
        + "1.20.6,1.20.5,1.20.4,1.20.3,1.20.2,1.20.1,1.20,1.19.4,1.19.3,1.19.2,1.19.1,1.19,1.18.2,1.18.1,1.18,1.17.1,1.17,1.16.5,1.16.4,1.16.3,1.16.2,1.16.1,1.16,"
        + "1.15.2,1.15.1,1.15,1.14.4,1.14.3,1.14.2,1.14.1,1.14,1.13.2,1.13.1,1.13,1.12.2,1.12.1,1.12,1.11.2,1.11.1,1.11,1.10.2,1.10.1,1.10,"
        + "1.9.4,1.9.3,1.9.2,1.9.1,1.9,1.8.9,1.8.8,1.8.7,1.8.6,1.8.5,1.8.4,1.8.3,1.8.2,1.8.1,1.8").split(",");

    static final class Script {
        final Field name = new Field(60);
        final Field text = new Field(12000, true);
        final Field pause = new Field(6);
        final Field again = new Field(6);
        final Field cron = new Field(80);
        boolean enabled = true;
        boolean loop = true;
        /** "", "minute", "hourly", "daily", "weekly", "monthly" or "custom". */
        String when = "";
        String minute = "0";
        String hour = "0";
        String day = "1";
        String weekday = "1";
        boolean open;

        int commands() {
            int count = 0;
            for (String line : this.text.text.split("\n")) {
                count += line.trim().isEmpty() ? 0 : 1;
            }
            return count;
        }

        private void time(String cron) {
            String[] words = cron.trim().split("\\s+");
            String[] six = words.length == 5 ? ("0 " + cron.trim()).split("\\s+") : words;
            this.cron.set(cron.trim());
            if (six.length != 6) {
                return;
            }
            this.when = "custom";
            boolean plain = six[0].matches("0|\\*") && six[1].matches("\\d+|\\*") && six[2].matches("\\d+|\\*") && "*".equals(six[4]);
            if (!plain) {
                return;
            }
            boolean noDay = "*".equals(six[3]) && "*".equals(six[5]);
            if (noDay && "*".equals(six[1]) && "*".equals(six[2])) {
                this.when = "minute";
            } else if (noDay && "*".equals(six[2])) {
                this.when = "hourly";
            } else if (!"*".equals(six[1]) && !"*".equals(six[2])) {
                if (noDay) {
                    this.when = "daily";
                } else if ("*".equals(six[3]) && six[5].matches("[0-6]")) {
                    this.when = "weekly";
                    this.weekday = six[5];
                } else if ("*".equals(six[5]) && six[3].matches("\\d+")) {
                    this.when = "monthly";
                    this.day = six[3];
                }
            }
            this.minute = "custom".equals(this.when) || "*".equals(six[1]) ? "0" : six[1];
            this.hour = "custom".equals(this.when) || "*".equals(six[2]) ? "0" : six[2];
        }

        private String time() {
            switch (this.when) {
                case "minute": return "0 * * * * *";
                case "hourly": return "0 " + this.minute + " * * * *";
                case "daily": return "0 " + this.minute + " " + this.hour + " * * *";
                case "weekly": return "0 " + this.minute + " " + this.hour + " * * " + this.weekday;
                case "monthly": return "0 " + this.minute + " " + this.hour + " " + this.day + " * *";
                case "custom": return this.cron.value();
                default: return "";
            }
        }
    }

    static final class Reply {
        final Field pattern = new Field(500);
        final Field action = new Field(500);
        final Field console = new Field(500);
        final Field pause = new Field(8);
        boolean enabled = true;
        boolean regex;
        boolean open;
    }

    /** "" for bots that are not there yet. */
    final String id;
    final Field name = new Field(16);
    final Field server = new Field(200);
    final Field email = new Field(200);
    final Field count = new Field(3).with("1");
    final Field limit = new Field(9);
    final Field password = new Field(120);
    final Field least = new Field(8).with("3");
    final Field most = new Field(8).with("5");
    final Field tries = new Field(4);
    String version = "auto";
    String auth = "offline";
    String proxy = "";
    boolean enabled = true;
    boolean reconnect;
    boolean stopOnBan;
    boolean hasPassword;
    boolean forgetPassword;
    boolean autoProxy;
    final List<Script> scripts = new ArrayList<>();
    final List<Reply> replies = new ArrayList<>();
    /** Id and name of each. */
    final List<String[]> proxies = new ArrayList<>();
    boolean loaded;
    boolean saving;
    String error = "";
    private String before = "";

    Form(String id) {
        this.id = id;
        this.password.secret = true;
    }

    void load(JsonObject answer) {
        JsonObject choices = answer.getAsJsonObject("choices");
        this.autoProxy = Bot.flag(choices, "auto_proxy");
        this.proxies.clear();
        for (JsonElement one : choices.getAsJsonArray("proxies")) {
            this.proxies.add(new String[] {Bot.text(one.getAsJsonObject(), "id"), Bot.text(one.getAsJsonObject(), "name")});
        }
        if (answer.has("form")) {
            JsonObject from = answer.getAsJsonObject("form");
            this.name.set(Bot.text(from, "username"));
            this.server.set(Bot.text(from, "server").replaceFirst(":25565$", ""));
            this.email.set(Bot.text(from, "account_email"));
            this.auth = "microsoft".equals(Bot.text(from, "auth_mode")) ? "microsoft" : "offline";
            String version = Bot.text(from, "mc_version");
            this.version = Arrays.asList(VERSIONS).contains(version) ? version : "auto";
            this.proxy = Bot.text(from, "proxy_id");
            this.enabled = Bot.flag(from, "enabled");
            this.reconnect = Bot.flag(from, "auto_reconnect");
            this.least.set(seconds(from, "reconnect_min_ms"));
            this.most.set(seconds(from, "reconnect_max_ms"));
            this.tries.set(orEmpty(from, "reconnect_max_attempts"));
            this.stopOnBan = Bot.flag(from, "reconnect_stop_on_ban");
            this.limit.set(orEmpty(from, "traffic_limit_mb"));
            this.hasPassword = Bot.flag(from, "has_login_password");
            this.scripts.clear();
            for (JsonElement one : from.getAsJsonArray("scripts")) {
                JsonObject saved = one.getAsJsonObject();
                Script script = new Script();
                script.name.set(Bot.text(saved, "name"));
                script.text.set(Bot.text(saved, "text"));
                script.enabled = Bot.flag(saved, "enabled");
                script.pause.set(Bot.text(saved, "command_delay_secs"));
                script.loop = Bot.flag(saved, "loop_enabled");
                script.again.set(Bot.text(saved, "loop_delay_secs"));
                script.time(Bot.text(saved, "cron"));
                script.text.put(0, false);
                this.scripts.add(script);
            }
            this.replies.clear();
            for (JsonElement one : from.getAsJsonArray("auto_replies")) {
                JsonObject saved = one.getAsJsonObject();
                Reply reply = new Reply();
                reply.pattern.set(Bot.text(saved, "pattern"));
                reply.action.set(Bot.text(saved, "action"));
                reply.console.set(Bot.text(saved, "console"));
                reply.enabled = Bot.flag(saved, "enabled");
                reply.regex = Bot.flag(saved, "regex");
                reply.pause.set(seconds(saved, "delay_ms"));
                this.replies.add(reply);
            }
        }
        this.loaded = true;
        this.before = out().toString();
    }

    boolean changed() {
        return this.loaded && !this.before.equals(out().toString());
    }

    boolean whole() {
        return this.loaded && !this.saving && !this.name.value().isEmpty() && !this.server.value().isEmpty() && (!"microsoft".equals(this.auth) || !this.email.value().isEmpty());
    }

    Script addScript() {
        Script script = new Script();
        script.name.set("Script " + (this.scripts.size() + 1));
        script.pause.set("3");
        script.again.set("30");
        this.scripts.add(script);
        return script;
    }

    Reply addReply() {
        Reply reply = new Reply();
        this.replies.add(reply);
        return reply;
    }

    private static String orEmpty(JsonObject from, String name) {
        String text = Bot.text(from, name);
        return "0".equals(text) ? "" : text;
    }

    private static String seconds(JsonObject from, String name) {
        double value = millis(Bot.text(from, name), 0) / 1000.0 / 1000.0;
        return value == Math.rint(value) ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.3f", value).replaceFirst("0+$", "");
    }

    /** Seconds as the user writes them, in milliseconds. */
    static long millis(String text, long otherwise) {
        try {
            double value = Double.parseDouble(text.trim().replace(',', '.'));
            return value >= 0 && value < 1e9 ? Math.round(value * 1000) : otherwise;
        } catch (NumberFormatException none) {
            return otherwise;
        }
    }

    private static long whole(String text, long otherwise) {
        return millis(text, otherwise * 1000) / 1000;
    }

    int bots() {
        return (int) Math.max(1, Math.min(500, whole(this.count.text, 1)));
    }

    JsonObject out() {
        JsonObject to = new JsonObject();
        if (this.id.isEmpty()) {
            to.addProperty("count", bots());
        } else {
            to.addProperty("id", this.id);
            to.addProperty("enabled", this.enabled);
        }
        to.addProperty("username", this.name.value());
        to.addProperty("server", this.server.value());
        to.addProperty("mc_version", this.version);
        to.addProperty("auth_mode", this.auth);
        to.addProperty("account_email", "microsoft".equals(this.auth) ? this.email.value() : "");
        if (!this.proxy.isEmpty()) {
            to.addProperty("proxy_id", this.proxy);
        }
        to.addProperty("traffic_limit_mb", whole(this.limit.text, 0));
        if (!this.password.value().isEmpty() || this.forgetPassword) {
            to.addProperty("login_password", this.password.value());
        }
        long least = millis(this.least.text, 3000);
        to.addProperty("auto_reconnect", this.reconnect);
        to.addProperty("reconnect_min_ms", least);
        to.addProperty("reconnect_max_ms", Math.max(least, millis(this.most.text, 5000)));
        to.addProperty("reconnect_max_attempts", whole(this.tries.text, 0));
        to.addProperty("reconnect_stop_on_ban", this.stopOnBan);
        JsonArray scripts = new JsonArray();
        for (Script script : this.scripts) {
            JsonObject one = new JsonObject();
            one.addProperty("name", script.name.value());
            one.addProperty("enabled", script.enabled);
            one.addProperty("text", script.text.text);
            one.addProperty("command_delay_secs", Math.max(1, whole(script.pause.text, 3)));
            one.addProperty("loop_enabled", script.loop);
            one.addProperty("loop_delay_secs", Math.max(1, whole(script.again.text, 30)));
            one.addProperty("cron", script.time());
            scripts.add(one);
        }
        to.add("scripts", scripts);
        JsonArray replies = new JsonArray();
        for (Reply reply : this.replies) {
            if (!reply.pattern.value().isEmpty()) {
                JsonObject one = new JsonObject();
                one.addProperty("enabled", reply.enabled);
                one.addProperty("pattern", reply.pattern.text);
                one.addProperty("regex", reply.regex);
                one.addProperty("console", reply.console.text);
                one.addProperty("action", reply.action.text);
                one.addProperty("delay_ms", millis(reply.pause.text, 0));
                replies.add(one);
            }
        }
        to.add("auto_replies", replies);
        return to;
    }
}
