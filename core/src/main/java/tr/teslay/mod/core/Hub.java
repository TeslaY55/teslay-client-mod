package tr.teslay.mod.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

/** The connection to the main server: whose account this is, its clients and their bots. Everything here is read and changed on the game's thread. */
public final class Hub {
    private static final String GATEWAY = "wss://teslay.com.tr/pov/ws/mod";
    private static final int PAGE = 50;
    private static final int MOST_PAGES = 20;
    private static final long REST = 60000;

    public enum State { UNLINKED, CONNECTING, READY, FAILED }

    public static final class Client {
        public final String id;
        public String version = "";
        public int active;
        public int total;
        /** "", "pending", "denied", "approved" or "error". */
        public String state = "";
        public String error = "";
        public List<Bot> bots;
        private List<Bot> coming = new ArrayList<>();
        private boolean asking;
        private long askedAt;
        private int page;

        Client(String id) {
            this.id = id;
        }
    }

    final Platform platform;
    private final Account account;
    private final Map<Integer, Consumer<JsonObject>> waiting = new HashMap<>();
    private Socket8 socket;
    private int run;
    private int number;
    private long usedAt;
    private long triedAt;
    private long clientsAt;
    public State state;
    public String error = "";
    public List<Client> clients;
    private Door door;
    /** Not the game's own queue: Minecraft empties that one when it leaves a world. */
    private final Queue<Runnable> tasks = new ConcurrentLinkedQueue<>();

    public Hub(Platform platform) {
        this.platform = platform;
        this.account = new Account(platform.folder());
        this.state = this.account.linked() ? State.CONNECTING : State.UNLINKED;
    }

    static URI address() {
        String test = System.getenv("TESLAY_MOD_GATEWAY");
        return URI.create(test != null && test.startsWith("ws://127.0.0.1:") ? test : GATEWAY);
    }

    public String user() {
        return this.account.user;
    }

    String name(Client client) {
        return this.account.name(client.id);
    }

    void rename(Client client, String name) {
        this.account.rename(client.id, name);
    }

    public String code(Client client) {
        return this.account.code(client.id);
    }

    /** Called every tick; {@code open} while the menu is on the screen. */
    public void tick(boolean open, Client shown) {
        for (Runnable task = this.tasks.poll(); task != null; task = this.tasks.poll()) {
            task.run();
        }
        long now = System.currentTimeMillis();
        if (open) {
            this.usedAt = now;
        } else if (now - this.usedAt > REST) {
            if (this.socket != null) {
                close();
                this.state = this.account.linked() ? State.CONNECTING : State.UNLINKED;
            }
            return;
        }
        if (!this.account.linked()) {
            return;
        }
        if (this.state != State.READY) {
            if (open && this.socket == null && now - this.triedAt > (this.state == State.FAILED ? 4000 : 500)) {
                JsonObject hello = new JsonObject();
                hello.addProperty("t", "auth");
                hello.addProperty("token", this.account.token);
                connect(hello);
            }
            return;
        }
        if (open && now - this.clientsAt > 5000) {
            this.clientsAt = now;
            askClients();
        }
        if (open && shown != null && !shown.asking && now - shown.askedAt > pause(shown)) {
            shown.askedAt = now;
            if ("approved".equals(shown.state)) {
                askBots(shown, shown.page);
            } else {
                knock(shown);
            }
        }
    }

    /** The client may send the main server only so many lines a second. */
    private static long pause(Client client) {
        if (!"approved".equals(client.state)) {
            return 2500;
        }
        return client.page > 0 ? 100 : Math.max(1500, client.total * 10L);
    }

    /** The code of /bağla in Discord. */
    public void link(String code, String name) {
        close();
        JsonObject hello = new JsonObject();
        hello.addProperty("t", "link");
        hello.addProperty("code", code);
        hello.addProperty("name", name);
        connect(hello);
    }

    public void unlink() {
        if (this.state == State.READY) {
            JsonObject bye = new JsonObject();
            bye.addProperty("t", "logout");
            send(bye, answer -> {});
            this.run++;
            this.socket = null;
            this.waiting.clear();
        }
        this.account.token = "";
        this.account.user = "";
        this.account.save();
        this.clients = null;
        this.state = State.UNLINKED;
        this.error = "";
    }

    public void call(Client client, String action, JsonObject params, Consumer<JsonObject> then) {
        JsonObject ask = ask("call", client);
        ask.addProperty("action", action);
        ask.add("params", params);
        send(ask, answer -> {
            client.askedAt = action.equals("bot.get") ? client.askedAt : 0;
            then.accept(answer);
        });
    }

    void later(Runnable task) {
        this.tasks.add(task);
    }

    /** The bot this game is playing, or null. */
    public Bot played() {
        return this.door == null ? null : this.door.bot;
    }

    boolean plays(Bot bot) {
        return this.door != null && this.door.bot.id.equals(bot.id);
    }

    void entered(Door door) {
        this.door = door;
    }

    void left(Door door) {
        if (this.door == door) {
            this.door = null;
            Via.restore();
        }
    }

    /** What opens the way to a bot (the first message of its own connection). */
    JsonObject play(Bot bot) {
        JsonObject hello = new JsonObject();
        hello.addProperty("t", "play");
        hello.addProperty("token", this.account.token);
        hello.addProperty("client", bot.client);
        hello.addProperty("bot", bot.id);
        hello.addProperty("proof", this.account.proof(bot.client));
        return hello;
    }

    private JsonObject ask(String kind, Client client) {
        JsonObject ask = new JsonObject();
        ask.addProperty("t", kind);
        ask.addProperty("client", client.id);
        ask.addProperty("proof", this.account.proof(client.id));
        return ask;
    }

    private void askClients() {
        JsonObject ask = new JsonObject();
        ask.addProperty("t", "clients");
        send(ask, answer -> {
            if (!answer.has("clients")) {
                return;
            }
            List<Client> found = new ArrayList<>();
            for (JsonElement element : answer.getAsJsonArray("clients")) {
                JsonObject from = element.getAsJsonObject();
                String id = Bot.text(from, "id");
                Client client = null;
                for (Client known : this.clients == null ? Collections.<Client>emptyList() : this.clients) {
                    client = known.id.equals(id) ? known : client;
                }
                client = client == null ? new Client(id) : client;
                client.version = Bot.text(from, "version");
                client.active = Math.max(0, Bot.number(from, "activeCount"));
                client.total = Math.max(0, Bot.number(from, "totalCount"));
                found.add(client);
            }
            found.forEach(client -> this.account.place(client.id));
            found.sort(Comparator.comparingInt(client -> this.account.place(client.id)));
            this.clients = found;
        });
    }

    private void knock(Client client) {
        client.asking = true;
        send(ask("hello", client), answer -> {
            client.asking = false;
            if (Bot.flag(answer, "ok")) {
                JsonObject result = answer.getAsJsonObject("result");
                client.state = Bot.text(result, "state");
                client.askedAt = "approved".equals(client.state) ? 0 : client.askedAt;
            } else {
                client.state = "error";
                client.error = Bot.text(answer, "error");
            }
        });
    }

    private void askBots(Client client, int page) {
        client.asking = true;
        JsonObject params = new JsonObject();
        params.addProperty("page", page);
        JsonObject ask = ask("call", client);
        ask.addProperty("action", "list");
        ask.add("params", params);
        send(ask, answer -> {
            client.asking = false;
            if (!Bot.flag(answer, "ok")) {
                client.page = 0;
                client.state = "locked".equals(Bot.text(answer, "error")) ? "" : "error";
                client.error = Bot.text(answer, "error");
                return;
            }
            JsonObject result = answer.getAsJsonObject("result");
            if (page == 0) {
                client.coming = new ArrayList<>();
            }
            for (JsonElement bot : result.getAsJsonArray("bots")) {
                client.coming.add(new Bot(client.id, bot.getAsJsonObject()));
            }
            if (client.coming.size() < Bot.number(result, "total") && page + 1 < MOST_PAGES && result.getAsJsonArray("bots").size() == PAGE) {
                client.page = page + 1;
                return;
            }
            client.page = 0;
            client.bots = client.coming;
            client.total = client.bots.size();
            client.active = 0;
            for (Bot bot : client.bots) {
                client.active += bot.running() ? 1 : 0;
            }
        });
    }

    private void send(JsonObject message, Consumer<JsonObject> then) {
        int n = ++this.number;
        message.addProperty("n", n);
        this.waiting.put(n, then);
        Socket8 to = this.socket;
        String text = message.toString();
        background(() -> {
            try {
                if (to != null) {
                    to.text(text);
                }
            } catch (IOException error) {
                to.close();
            }
        });
    }

    private static void background(Runnable task) {
        Thread thread = new Thread(task, "TeslaY");
        thread.setDaemon(true);
        thread.start();
    }

    private void connect(JsonObject hello) {
        int mine = ++this.run;
        this.triedAt = System.currentTimeMillis();
        this.state = State.CONNECTING;
        this.error = "";
        background(() -> {
            try (Socket8 link = new Socket8(address())) {
                later(() -> {
                    if (mine == this.run) {
                        this.socket = link;
                    } else {
                        link.close();
                    }
                });
                link.text(hello.toString());
                for (Socket8.Message message = link.next(); message != null; message = link.next()) {
                    JsonObject value = new JsonParser().parse(message.text()).getAsJsonObject();
                    later(() -> {
                        if (mine == this.run) {
                            receive(value);
                        }
                    });
                }
            } catch (IOException | RuntimeException error) {
                later(() -> {
                    if (mine != this.run) {
                        return;
                    }
                    background(() -> Trouble.write(this.platform.folder(), error));
                    if (this.state == State.CONNECTING && this.error.isEmpty()) {
                        this.error = Trouble.kind(error);
                    }
                });
            }
            later(() -> ended(mine));
        });
    }

    private void receive(JsonObject message) {
        String kind = Bot.text(message, "t");
        if ("ready".equals(kind)) {
            if (message.has("token")) {
                this.account.token = Bot.text(message, "token");
                this.clients = null;
            }
            this.account.user = Bot.text(message, "user");
            this.account.save();
            this.state = State.READY;
            this.clientsAt = 0;
        } else if ("fail".equals(kind)) {
            this.error = Bot.text(message, "reason");
            if ("token".equals(this.error)) {
                this.account.token = "";
                this.account.save();
            }
        } else if ("answer".equals(kind)) {
            Consumer<JsonObject> then = this.waiting.remove(Bot.number(message, "n"));
            if (then != null) {
                then.accept(message);
            }
        }
    }

    private void ended(int which) {
        if (which != this.run) {
            return;
        }
        close();
        this.state = this.account.linked() ? State.FAILED : State.UNLINKED;
        if (this.error.isEmpty()) {
            this.error = "offline";
        }
    }

    private void close() {
        this.run++;
        if (this.socket != null) {
            this.socket.close();
            this.socket = null;
        }
        List<Consumer<JsonObject>> left = new ArrayList<>(this.waiting.values());
        this.waiting.clear();
        JsonObject gone = new JsonObject();
        gone.addProperty("ok", false);
        gone.addProperty("error", "offline");
        left.forEach(then -> then.accept(gone));
    }
}
