package tr.teslay.mod.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The whole menu of the mod: the bots on the left, everything about the chosen one on the right. */
public final class Menu extends Board {
    private static final float SIDE_WIDE = 236;
    private static final float ROW = 46;
    private static final int LOGO_EDGE = 44;
    private static final String[] TABS = {"tab.live", "tab.general", "tab.link", "tab.scripts", "tab.replies"};
    private static final Paint TITLE = new Paint();
    private static Raster logo;
    private static Raster[] hearts;
    private static String chosen = "";
    private static String picked = "";

    private final Hub hub;
    private final Runnable shut;
    private final Field code = new Field(10);
    private final Field search = new Field(40);
    private final Field say = new Field(256);
    private final Field rename = new Field(30);
    private String renamed = "";
    private int tab;
    private Form form;
    private boolean fresh;
    private JsonObject live;
    private String liveOf = "";
    private long liveAt;
    private boolean liveAsks;
    private float chatScroll;
    private float chatMost;
    private JsonObject chatOf;
    private float chatRoom;
    private List<Told> chatLines = new ArrayList<>();
    private float chatTall;
    private float chatClock;
    /** Whether the first line has the lit stripe. */
    private boolean chatLit;
    private float listScroll;
    private float listMost;
    private float bodyScroll;
    private float bodyMost;
    private float listLeft;
    private float listRight;
    private String note = "";
    private boolean noteBad;
    private long noteUntil;
    private String sure = "";
    private long sureUntil;
    private float scale = 1;
    private double ratio = 1;

    public Menu(Hub hub, Runnable shut) {
        this.hub = hub;
        this.shut = shut;
        Texts.language(hub.platform.language());
        this.focus = hub.state == Hub.State.UNLINKED ? this.code : null;
        Bot played = hub.played();
        if (played != null) {
            chosen = played.client;
            picked = played.id;
        }
    }

    // the button on Minecraft's own first screen

    private static Raster logo() {
        if (logo == null) {
            try {
                logo = Png.read(Type.read("assets/teslay/icon.png"));
            } catch (IOException missing) {
                logo = new Raster(256, 256);
            }
        }
        return logo;
    }

    private static void logo(Paint paint, float left, float top, float side) {
        int inner = 256 - 2 * LOGO_EDGE;
        paint.image(logo(), left, top, left + side, top + side, LOGO_EDGE, LOGO_EDGE, inner, inner, -1);
    }

    private static float scale(int wide, int tall) {
        float roomy = Math.min(wide / 1140f, tall / 660f);
        return Math.max(roomy, Math.min(1, Math.min(wide / 760f, tall / 430f)));
    }

    /** Left, top, right, bottom in pixels of the screen. */
    private static int[] title(int wide, int tall) {
        float scale = scale(wide, tall);
        return new int[] {wide - Math.round(114 * scale), Math.round(12 * scale), wide - Math.round(12 * scale), Math.round(48 * scale)};
    }

    public static void drawTitleButton(Canvas canvas, int width, int mouseX, int mouseY) {
        int[] box = title(canvas.wide(), canvas.tall());
        float scale = scale(canvas.wide(), canvas.tall());
        boolean lit = onTitleButton(canvas, width, mouseX, mouseY);
        float wide = (box[2] - box[0]) / scale;
        float tall = (box[3] - box[1]) / scale;
        TITLE.begin(scale, 0, 0, box[2] - box[0], box[3] - box[1]);
        TITLE.frame(0, 0, wide, tall, 5, lit ? PURPLE : EDGE, lit ? 0xFF1D1830 : 0xF0110F18);
        logo(TITLE, 9, 6, 24);
        TITLE.text("TeslaY", 41, tall / 2, 14, true, TEXT);
        canvas.show("title", TITLE.end(), box[0], box[1]);
    }

    public static boolean onTitleButton(Canvas canvas, int width, double x, double y) {
        double ratio = (double) canvas.wide() / Math.max(1, width);
        int[] box = title(canvas.wide(), canvas.tall());
        return x * ratio >= box[0] && x * ratio < box[2] && y * ratio >= box[1] && y * ratio < box[3];
    }

    // what is chosen

    public void tick() {
        Hub.Client client = client();
        this.hub.tick(true, client);
        Bot bot = bot(client);
        if (bot != null && this.tab == 0 && !this.fresh && !this.liveAsks && System.currentTimeMillis() - this.liveAt > 1500) {
            askLive(client, bot.id);
        }
    }

    private void askLive(Hub.Client client, String id) {
        this.liveAsks = true;
        this.liveAt = System.currentTimeMillis();
        JsonObject which = new JsonObject();
        which.addProperty("botId", id);
        which.addProperty("live", true);
        this.hub.call(client, "bot.get", which, answer -> {
            this.liveAsks = false;
            if (Bot.flag(answer, "ok") && id.equals(picked)) {
                this.live = answer.getAsJsonObject("result");
                this.liveOf = id;
            }
        });
    }

    private Hub.Client client() {
        List<Hub.Client> all = this.hub.clients;
        if (all == null || all.isEmpty()) {
            return null;
        }
        for (Hub.Client client : all) {
            if (client.id.equals(chosen)) {
                return client;
            }
        }
        chosen = all.get(0).id;
        return all.get(0);
    }

    private Bot bot(Hub.Client client) {
        if (client == null || client.bots == null || !"approved".equals(client.state)) {
            return null;
        }
        for (Bot bot : client.bots) {
            if (bot.id.equals(picked)) {
                return bot;
            }
        }
        if (client.bots.isEmpty()) {
            return null;
        }
        Bot first = client.bots.get(0);
        for (Bot bot : client.bots) {
            first = first.online() || !bot.online() ? first : bot;
        }
        picked = first.id;
        this.form = null;
        return first;
    }

    /** Runs {@code then}, but asks first when that would drop what was typed. */
    private void leaveForm(Runnable then) {
        if (this.form == null || !this.form.changed()) {
            this.fresh = false;
            this.form = null;
            then.run();
        } else if (asks("leave")) {
            this.sure = "";
            this.fresh = false;
            this.form = null;
            then.run();
        } else {
            sure("leave", () -> {});
            note(Texts.of("changed.leave"), true);
        }
    }

    private void pick(Bot bot) {
        if (!bot.id.equals(picked) || this.fresh) {
            leaveForm(() -> {
                picked = bot.id;
                this.bodyScroll = 0;
                this.chatScroll = 0;
                this.liveAt = 0;
                this.say.set("");
            });
        }
    }

    private Form form(Hub.Client client, String id) {
        if (this.form != null && this.form.id.equals(id)) {
            return this.form;
        }
        Form made = new Form(id);
        this.form = made;
        JsonObject which = new JsonObject();
        which.addProperty("botId", id);
        which.addProperty("form", true);
        this.hub.call(client, "bot.get", which, answer -> {
            JsonObject result = Bot.flag(answer, "ok") ? answer.getAsJsonObject("result") : new JsonObject();
            if (result.has("choices")) {
                made.load(result);
                if (id.isEmpty() && client.bots != null && !client.bots.isEmpty()) {
                    made.server.set(client.bots.get(client.bots.size() - 1).server);
                }
            } else {
                made.error = Bot.flag(answer, "ok") ? Texts.of("e.old") : Texts.reason(Bot.text(answer, "error"));
            }
        });
        return made;
    }

    // drawing

    public void draw(Canvas canvas, int width, int height, int mouseX, int mouseY) {
        int wide = canvas.wide();
        int tall = canvas.tall();
        this.scale = scale(wide, tall);
        this.ratio = (double) wide / Math.max(1, width) / this.scale;
        canvas.shade(0x90050409);
        float roomX = wide / this.scale;
        float roomY = tall / this.scale;
        float w = Math.min(roomX - 28, 1000);
        float h = Math.min(roomY - 28, 600);
        float left = Math.round((roomX - w) / 2);
        float top = Math.round((roomY - h) / 2);
        float right = left + w;
        float bottom = top + h;
        int x = Math.round(left * this.scale);
        int y = Math.round(top * this.scale);
        this.paint.begin(this.scale, x, y, Math.round(right * this.scale) - x, Math.round(bottom * this.scale) - y);
        frame((float) (mouseX * this.ratio), (float) (mouseY * this.ratio));
        this.floor = bottom - 6;
        this.paint.frame(left, top, right, bottom, 6, EDGE, BACK);
        Hub.Client client = client();
        if (this.hub.state == Hub.State.UNLINKED) {
            linking(left, top, right, bottom);
        } else if (client == null) {
            nobody(left, top, right, bottom);
        } else {
            side(client, left + 1, top + 1, left + SIDE_WIDE, bottom - 1);
            content(client, left + SIDE_WIDE + 1, top, right, bottom);
        }
        popups(left, top, right, bottom);
        long now = System.currentTimeMillis();
        if (now < this.noteUntil) {
            float half = width(this.note, NORMAL, false) / 2 + 16;
            float middle = client == null ? (left + right) / 2 : (left + SIDE_WIDE + right) / 2;
            this.paint.frame(middle - half, bottom - 48, middle + half, bottom - 14, 4, this.noteBad ? 0xFF7A3A42 : 0xFF2F6B55, 0xFF1D1927);
            words(this.note, middle - half + 16, bottom - 31, NORMAL, false, TEXT);
        }
        canvas.show("menu", this.paint.end(), x, y);
    }

    private void close(float right, float top) {
        boolean lit = over(right - 40, top + 4, right - 4, top + 40);
        cross(right - 22, top + 22, 5, lit ? TEXT : DIM);
        hit(right - 40, top + 4, right - 4, top + 40, "close", () -> leaveForm(this.shut));
    }

    private void linking(float left, float top, float right, float bottom) {
        this.focus = this.code;
        close(right, top);
        float middle = (left + right) / 2;
        float y = (top + bottom) / 2 - 140;
        logo(this.paint, middle - 30, y, 60);
        centered(Texts.of("link.title"), left, right, y + 88, 20, true, TEXT);
        centered(Texts.of("link.1"), left, right, y + 116, NORMAL, false, SOFT);
        boolean busy = this.hub.state == Hub.State.CONNECTING;
        field(this.code, "", middle - 130, y + 144, middle + 30, "ABC-123456");
        button(middle + 38, y + 144, middle + 130, Texts.of(busy ? "link.working" : "link.button"), Look.MAIN, !busy && this.code.value().length() >= 8, this::link);
        List<String> data = lines(Texts.of("link.data"), 460, SMALL, false);
        for (int i = 0; i < data.size(); i++) {
            centered(data.get(i), left, right, bottom - 22 - (data.size() - 1 - i) * 16, SMALL, false, SOFT);
        }
        if (!this.hub.error.isEmpty()) {
            float at = y + 202;
            for (String line : lines(Texts.reason(this.hub.error), 460, NORMAL, false)) {
                centered(line, left, right, at, NORMAL, false, AMBER);
                at += 18;
            }
            if (this.hub.error.startsWith("net.")) {
                centered(Texts.of("net.log", "config/teslay-mod-log.txt"), left, right, at + 6, SMALL, false, DIM);
            }
        }
    }

    private void link() {
        this.hub.link(this.code.value().toUpperCase(Locale.ROOT), this.hub.platform.player());
    }

    private void nobody(float left, float top, float right, float bottom) {
        close(right, top);
        float middle = (left + right) / 2;
        float y = (top + bottom) / 2 - 80;
        logo(this.paint, middle - 26, y, 52);
        boolean failed = this.hub.state == Hub.State.FAILED;
        boolean none = this.hub.clients != null;
        centered(Texts.of(none ? "clients.none" : "connecting"), left, right, y + 82, 17, true, TEXT);
        String under = none ? Texts.of("clients.help") : failed ? Texts.reason(this.hub.error) : "";
        float at = y + 108;
        for (String line : lines(under, 460, NORMAL, false)) {
            centered(line, left, right, at, NORMAL, false, failed && !none ? AMBER : SOFT);
            at += 18;
        }
        String user = "@" + this.hub.user();
        words(user, left + 22, bottom - 24, NORMAL, false, DIM);
        unlink(left + 36 + width(user, NORMAL, false), bottom - 24);
    }

    private void unlink(float left, float middle) {
        boolean asks = asks("unlink");
        link(left, middle, Texts.of(asks ? "unlink.sure" : "unlink"), asks ? RED : SOFT, () -> sure("unlink", () -> {
            this.open = "";
            this.form = null;
            this.hub.unlink();
            this.code.set("");
            this.focus = this.code;
        }));
    }

    // the left side

    private void side(Hub.Client client, float left, float top, float right, float bottom) {
        this.paint.box(left, top, right, bottom, 5, SIDE);
        this.paint.box(right - 6, top, right, bottom, 0, SIDE);
        this.paint.post(right, top, bottom, LINE);
        float head = top + 58;
        if (over(left, top, right, head) || "clients".equals(this.open)) {
            this.paint.box(left, top, right, head, 5, HOVER);
        }
        logo(this.paint, left + 14, top + 14, 30);
        words(fit(this.hub.name(client), right - left - 90, 14, true), left + 56, top + 21, 14, true, TEXT);
        words(Texts.of("client.bots", client.active, client.total), left + 56, top + 39, SMALL, false, SOFT);
        arrow(right - 18, top + 29, "clients".equals(this.open), SOFT);
        this.paint.rule(left, head, right, LINE);
        hit(left, top, right, head, "clients", () -> {
            this.open = "clients";
            this.renamed = "";
        });
        if ("clients".equals(this.open)) {
            popup(() -> clients(left + 6, head + 4, right + 60));
        }
        boolean ready = "approved".equals(client.state) && client.bots != null;
        float first = head + 41;
        float last = bottom - 44;
        glass(left + 23, head + 20, this.focus == this.search ? SOFT : DIM);
        line(this.search, "search", left + 40, head + 2, right - 14, head + 39, Texts.of("search"));
        this.paint.rule(left, head + 40, right, LINE);
        this.listLeft = left;
        this.listRight = right;
        if (ready) {
            bots(client, left, first, right, last);
        }
        this.paint.rule(left, last, right, LINE);
        boolean lit = ready && over(left, last + 1, right, bottom);
        if (lit || this.fresh) {
            this.paint.box(left, last + 1, right, bottom, 5, this.fresh ? PICKED : HOVER);
        }
        plus(left + 28, last + 22, 5, ready ? CYAN : DIM);
        words(Texts.of("new"), left + 56, last + 22, NORMAL, true, ready ? TEXT : DIM);
        if (ready) {
            hit(left, last + 1, right, bottom, Texts.of("new"), () -> {
                if (!this.fresh) {
                    leaveForm(() -> {
                        this.fresh = true;
                        this.tab = 1;
                        this.bodyScroll = 0;
                        this.focus = form(client, "").name;
                    });
                }
            });
        }
    }

    private void clients(float left, float top, float right) {
        List<Hub.Client> all = this.hub.clients;
        float bottom = top + all.size() * 46 + 40;
        this.paint.frame(left, top, right, bottom, 5, EDGE, 0xFF17141F);
        hit(left, top, right, bottom, "", () -> {});
        for (int i = 0; i < all.size(); i++) {
            Hub.Client one = all.get(i);
            float y = top + 1 + i * 46;
            boolean on = one.id.equals(chosen);
            if (on || lit(left, y, right, y + 46)) {
                this.paint.box(left + 1, y, right - 1, y + 46, 4, on ? PICKED : HOVER);
            }
            if (one.id.equals(this.renamed)) {
                field(this.rename, "", left + 8, y + 7, right - 44, this.hub.name(one));
                this.paint.stroke(1.8f, CYAN, right - 28, y + 23, right - 24, y + 27, right - 17, y + 18);
                hit(right - 40, y, right, y + 46, "rename.ok", this::renamed);
                continue;
            }
            hit(left, y, right - 40, y + 46, this.hub.name(one), () -> {
                this.open = "";
                if (!one.id.equals(chosen)) {
                    leaveForm(() -> {
                        chosen = one.id;
                        this.listScroll = 0;
                        this.tab = 0;
                    });
                }
            });
            words(fit(this.hub.name(one), right - left - 70, NORMAL, true), left + 14, y + 15, NORMAL, true, TEXT);
            words(Texts.of("client.bots", one.active, one.total) + "  ·  v" + one.version, left + 14, y + 32, SMALL, false, SOFT);
            pencil(right - 22, y + 23, lit(right - 40, y, right, y + 46) ? TEXT : DIM);
            hit(right - 40, y, right, y + 46, "rename:" + this.hub.name(one), () -> {
                this.renamed = one.id;
                this.rename.set(this.hub.name(one));
                this.rename.key(Key.SELECT_ALL, false);
                this.focus = this.rename;
            });
        }
        this.paint.rule(left + 1, bottom - 39, right - 1, LINE);
        String user = fit("@" + this.hub.user(), 120, NORMAL, false);
        words(user, left + 14, bottom - 20, NORMAL, false, SOFT);
        unlink(left + 28 + width(user, NORMAL, false), bottom - 20);
    }

    private void renamed() {
        for (Hub.Client client : this.hub.clients) {
            if (client.id.equals(this.renamed)) {
                this.hub.rename(client, this.rename.value());
            }
        }
        this.renamed = "";
        this.focus = null;
    }

    private void bots(Hub.Client client, float left, float top, float right, float bottom) {
        String wanted = this.search.value().toLowerCase(Locale.ROOT);
        List<Bot> shown = new ArrayList<>();
        for (Bot bot : client.bots) {
            if (wanted.isEmpty() || (bot.name + " " + bot.server).toLowerCase(Locale.ROOT).contains(wanted)) {
                shown.add(bot);
            }
        }
        if (shown.isEmpty()) {
            wrapped(Texts.of(client.bots.isEmpty() ? "bots.none" : "bots.nomatch"), left + 18, top + 14, right - left - 36, NORMAL, DIM);
        }
        this.listMost = Math.max(0, shown.size() * ROW - (bottom - top));
        this.listScroll = Math.max(0, Math.min(this.listMost, this.listScroll));
        Bot now = this.fresh ? null : bot(client);
        bound(left, top, right, bottom);
        for (int i = 0; i < shown.size(); i++) {
            float y = top + i * ROW - this.listScroll;
            if (y + ROW <= top || y >= bottom) {
                continue;
            }
            Bot bot = shown.get(i);
            boolean on = now != null && now.id.equals(bot.id);
            if (on || over(left, y, right, y + ROW)) {
                this.paint.box(left, y, right, y + ROW, 0, on ? PICKED : HOVER);
            }
            if (on) {
                this.paint.box(left, y, left + 3, y + ROW, 0, CYAN);
            }
            boolean off = !bot.running();
            head(bot, left + 14, y + 9, 28, off);
            words(fit(bot.name, right - left - 84, NORMAL, true), left + 56, y + 15, NORMAL, true, off ? SOFT : TEXT);
            words(fit(bot.server, right - left - 84, SMALL, false), left + 56, y + 32, SMALL, false, DIM);
            if (!off) {
                this.paint.box(right - 22, y + 11, right - 14, y + 19, 4, bot.online() ? GREEN : AMBER);
            }
            hit(left, y, right, y + ROW, bot.name, () -> {
                pick(bot);
                if (this.twice && this.hub.played() == null && playable(bot)) {
                    play(bot);
                }
            });
        }
        bar(right - 5, top, bottom, this.listScroll, this.listMost);
        free();
    }

    private void head(Bot bot, float left, float top, float side, boolean off) {
        Raster skin = Faces.of(bot);
        int by = skin.wide / 64;
        int tint = off ? 0xFF77728A : -1;
        this.paint.image(skin, left, top, left + side, top + side, 8 * by, 8 * by, 8 * by, 8 * by, tint);
        this.paint.image(skin, left, top, left + side, top + side, 40 * by, 8 * by, 8 * by, 8 * by, tint);
    }

    // the right side

    private void content(Hub.Client client, float left, float top, float right, float bottom) {
        close(right, top);
        if (!"approved".equals(client.state)) {
            asked(client, left, top, right, bottom);
            return;
        }
        if (client.bots == null) {
            centered(Texts.of("loading"), left, right, (top + bottom) / 2, NORMAL, false, SOFT);
            return;
        }
        Bot bot = this.fresh ? null : bot(client);
        if (bot == null && !this.fresh) {
            centered(Texts.of("bots.none"), left, right, (top + bottom) / 2 - 20, 15, true, TEXT);
            String label = Texts.of("new");
            float half = Math.max(90, width(label, NORMAL, true) + 32) / 2;
            button((left + right) / 2 - half, (top + bottom) / 2 + 4, (left + right) / 2 + half, label, Look.MAIN, true, () -> press(label));
            return;
        }
        if (bot == null) {
            words(Texts.of("new"), left + 24, top + 34, 20, true, TEXT);
            words(this.hub.name(client), left + 24, top + 58, NORMAL, false, SOFT);
        } else {
            header(client, bot, left, top, right);
        }
        float tabs = top + 82;
        float x = left + 24;
        for (int i = bot == null ? 1 : 0; i < TABS.length; i++) {
            int mine = i;
            String label = Texts.of(TABS[i]);
            float wide = width(label, NORMAL, true);
            boolean on = this.tab == i;
            boolean lit = over(x - 10, tabs, x + wide + 10, tabs + 34);
            words(label, x, tabs + 16, NORMAL, true, on || lit ? TEXT : SOFT);
            if (on) {
                this.paint.box(x, tabs + 33, x + wide, tabs + 35, 0, CYAN);
            }
            hit(x - 10, tabs, x + wide + 10, tabs + 34, label, () -> {
                this.tab = mine;
                this.bodyScroll = 0;
                this.liveAt = 0;
            });
            x += wide + 26;
        }
        this.paint.rule(left, tabs + 35, right, LINE);
        float body = tabs + 36;
        if (bot != null && this.tab == 0) {
            status(client, bot, left + 24, body + 16, right - 24, bottom - 18);
            return;
        }
        Form form = form(client, bot == null ? "" : bot.id);
        if (!form.loaded) {
            String text = form.error.isEmpty() ? Texts.of("loading") : form.error;
            centered(text, left, right, (body + bottom) / 2, NORMAL, false, form.error.isEmpty() ? SOFT : AMBER);
            return;
        }
        float end = bottom - 1;
        if (bot == null || form.changed()) {
            end = bottom - 56;
            footer(client, bot, form, left, end, right);
        }
        bound(left, body, right, end);
        float from = body + 18 - this.bodyScroll;
        float inner = right - 28;
        float y = this.tab == 1 ? general(client, bot, form, left + 24, from, inner)
            : this.tab == 2 ? connection(form, left + 24, from, inner)
            : this.tab == 3 ? scripts(form, left + 24, from, inner) : replies(form, left + 24, from, inner);
        this.bodyMost = Math.max(0, y + 16 - from - (end - body - 18));
        this.bodyScroll = Math.max(0, Math.min(this.bodyMost, this.bodyScroll));
        bar(right - 9, body, end, this.bodyScroll, this.bodyMost);
        free();
    }

    private void asked(Hub.Client client, float left, float top, float right, float bottom) {
        float y = (top + bottom) / 2 - 60;
        if ("pending".equals(client.state)) {
            centered(Texts.of("wait.title"), left, right, y, 17, true, TEXT);
            float at = y + 28;
            for (String line : lines(Texts.of("wait.1"), 420, NORMAL, false)) {
                centered(line, left, right, at, NORMAL, false, SOFT);
                at += 18;
            }
            centered(Texts.of("wait.2"), left, right, at + 18, NORMAL, false, SOFT);
            centered(this.hub.code(client), left, right, at + 50, 26, true, CYAN);
        } else if ("denied".equals(client.state)) {
            centered(Texts.of("denied.title"), left, right, y + 30, 17, true, TEXT);
            centered(Texts.of("denied.1"), left, right, y + 58, NORMAL, false, SOFT);
        } else {
            boolean bad = "error".equals(client.state);
            centered(bad ? Texts.reason(client.error) : Texts.of("asking"), left, right, y + 50, NORMAL, false, bad ? AMBER : SOFT);
        }
    }

    private void header(Hub.Client client, Bot bot, float left, float top, float right) {
        head(bot, left + 24, top + 18, 50, false);
        boolean mine = this.hub.plays(bot);
        float edge = right - 52;
        if (mine) {
            edge = button(edge, top + 27, Texts.of("release"), Look.MAIN, true, () -> this.hub.platform.leave()) - 8;
        } else {
            if (bot.online() && !bot.busy && !bot.playable) {
                edge = button(edge, top + 27, Texts.of("rejoin"), Look.MAIN, true, () -> rejoin(client, bot)) - 8;
            } else if (bot.running()) {
                edge = button(edge, top + 27, Texts.of("play"), Look.MAIN, playable(bot), () -> play(bot)) - 8;
            }
            boolean running = bot.running();
            edge = button(edge, top + 27, Texts.of(running ? "stop" : "start"), running ? Look.PLAIN : Look.MAIN, true,
                () -> act(client, running ? "bot.stop" : "bot.start", ids(bot.id), running ? "stopped" : "started", null)) - 8;
        }
        float room = edge - left - 96;
        words(fit(bot.name, room, 20, true), left + 88, top + 33, 20, true, TEXT);
        String under = bot.server + (bot.version.isEmpty() ? "" : "  ·  " + ("auto".equals(bot.version) ? Texts.of("version.auto") : bot.version));
        words(fit(under, room, NORMAL, false), left + 88, top + 57, NORMAL, false, SOFT);
    }

    private boolean playable(Bot bot) {
        return bot.online() && bot.playable && !bot.busy && !this.hub.plays(bot) && translation(bot).isEmpty();
    }

    /** Why this game cannot speak the bot's version. */
    private String translation(Bot bot) {
        int game = this.hub.platform.protocol();
        if (bot.protocol == game) {
            return "";
        }
        if (this.hub.platform.translates()) {
            return Via.knows(game, bot.protocol) ? "" : "tip.translateold";
        }
        return Via.FORGE ? "tip.translateforge" : Via.needsJava() ? "tip.translatejava" : "tip.translate";
    }

    // the page "Durum"

    private static Raster[] hearts() {
        if (hearts == null) {
            hearts = new Raster[6];
            String[] now = {"heart/container", "heart/full", "heart/half", "food_empty", "food_full", "food_half"};
            int[][] old = {{16, 0}, {52, 0}, {61, 0}, {16, 27}, {52, 27}, {61, 27}};
            for (int i = 0; i < 6; i++) {
                try {
                    hearts[i] = Png.read(Type.read("assets/minecraft/textures/gui/sprites/hud/" + now[i] + ".png"));
                } catch (IOException older) {
                    try {
                        Raster all = Png.read(Type.read("assets/minecraft/textures/gui/icons.png"));
                        hearts[i] = new Raster(9, 9);
                        for (int at = 0; at < 81; at++) {
                            hearts[i].pixels[at] = all.pixels[(old[i][1] + at / 9) * all.wide + old[i][0] + at % 9];
                        }
                    } catch (IOException | RuntimeException none) {
                        hearts[i] = null;
                    }
                }
            }
        }
        return hearts;
    }

    private void bars(float left, float top, int value, int first) {
        Raster[] all = hearts();
        if (all[first] == null || all[first + 1] == null || all[first + 2] == null) {
            words((first == 0 ? "♥ " : "") + value + " / 20", left, top + 9, NORMAL, true, TEXT);
            return;
        }
        for (int i = 0; i < 10; i++) {
            float x = left + i * 16;
            Raster under = all[first];
            this.paint.image(under, x, top, x + 18, top + 18, 0, 0, under.wide, under.tall, -1);
            if (value > i * 2) {
                Raster over = all[first + (value == i * 2 + 1 ? 2 : 1)];
                this.paint.image(over, x, top, x + 18, top + 18, 0, 0, over.wide, over.tall, -1);
            }
        }
    }

    private static String time(long seconds) {
        long minutes = seconds / 60;
        return seconds < 60 ? Texts.of("time.s", seconds) : minutes < 60 ? Texts.of("time.m", minutes)
            : minutes < 1440 ? Texts.of("time.h", minutes / 60, minutes % 60) : Texts.of("time.d", minutes / 1440, minutes / 60 % 24);
    }

    private void status(Hub.Client client, Bot bot, float left, float top, float right, float bottom) {
        JsonObject live = bot.id.equals(this.liveOf) ? this.live : null;
        float y = notices(bot, live, left, top, right);
        if (bot.online() && bot.health >= 0) {
            bars(left, y, bot.health, 0);
            bars(left + 190, y, Math.max(0, bot.food), 3);
            y += 34;
        }
        float column = (right - left) / 4;
        fact("live.up", bot.online() && bot.uptime >= 0 ? time(bot.uptime) : Texts.of(bot.online() ? "online" : bot.running() ? "connectingbot" : "offline.bot"), left, y, column);
        if (live != null) {
            JsonArray at = live.has("at") && live.get("at").isJsonArray() ? live.getAsJsonArray("at") : null;
            fact("live.at", at == null ? "–" : at.get(0).getAsString() + ", " + at.get(1).getAsString() + ", " + at.get(2).getAsString(), left + column, y, column);
            int scripts = Bot.number(live, "scripts");
            JsonArray running = live.getAsJsonArray("running");
            boolean paused = Bot.flag(live, "paused");
            String script = scripts <= 0 ? Texts.of("live.none") : paused ? Texts.of("live.paused") : running.size() == 0 ? Texts.of("live.idle") : running.get(0).getAsString();
            fact("live.scripts", script, left + column * 2, y, column);
            int rules = Bot.number(live, "replies");
            fact("live.replies", rules <= 0 ? Texts.of("live.none") : paused ? Texts.of("live.paused") : Texts.of("live.rules", rules), left + column * 3, y, column);
        }
        y += 48;
        this.paint.rule(left, y, right, LINE);
        float box = bottom - 32;
        chat(live, left, y + 10, right, bot.online() ? box - 10 : bottom);
        if (bot.online()) {
            float edge = button(right, box, Texts.of("send"), Look.PLAIN, !this.say.value().isEmpty(), () -> say(client, bot));
            field(this.say, "", left, box, edge - 8, Texts.of("say"));
        }
    }

    private void fact(String key, String value, float left, float top, float room) {
        words(Texts.of(key), left, top + 7, SMALL, false, SOFT);
        words(fit(value, room - 14, NORMAL, true), left, top + 26, NORMAL, true, TEXT);
    }

    private float notices(Bot bot, JsonObject live, float left, float top, float right) {
        String text = "";
        if (this.hub.plays(bot)) {
            text = Texts.of("tip.mine");
        } else if (bot.busy) {
            text = Texts.of("tip.busy");
        } else if (bot.online() && !bot.playable) {
            text = Texts.of("tip.rejoin");
        } else if (bot.online() && !translation(bot).isEmpty()) {
            text = Texts.of(translation(bot), bot.version);
        }
        float y = top;
        if (!text.isEmpty()) {
            y = wrapped(text, left, y, right - left, NORMAL, this.hub.plays(bot) ? SOFT : AMBER) + 12;
        }
        String waits = this.hub.platform.waits();
        if (!waits.isEmpty() && this.hub.plays(bot)) {
            y = wrapped(Texts.of("waits", waits), left, y - 10, right - left, NORMAL, SOFT) + 12;
        }
        if (live != null && live.has("signin") && live.get("signin").isJsonObject()) {
            JsonObject sign = live.getAsJsonObject("signin");
            String url = Bot.text(sign, "url");
            float end = wrapped(Texts.of("signin", Bot.text(sign, "code")), left, y, right - left, NORMAL, AMBER);
            if (url.startsWith("https://")) {
                float x = link(left, end + 10, Texts.of("signin.open"), CYAN, () -> this.hub.platform.browse(url));
                link(x + 24, end + 10, Texts.of("signin.copy"), SOFT, () -> {
                    this.hub.platform.copy(url);
                    note(Texts.of("copied"), false);
                });
                end += 24;
            }
            y = end + 12;
        }
        return y;
    }

    /** One line of the chat on its stripe. */
    private static final class Told {
        final String clock;
        final List<List<Said.Piece>> rows;
        final float tall;

        Told(String clock, List<List<Said.Piece>> rows) {
            this.clock = clock;
            this.rows = rows;
            this.tall = rows.size() * 19 + 6;
        }
    }

    private static JsonArray said(JsonObject live) {
        return live == null || !live.has("chat") ? new JsonArray() : live.getAsJsonArray("chat");
    }

    /** How many of the old lines are gone from the front of the new ones. */
    private static int gone(JsonArray old, JsonArray now) {
        for (int gone = 0; gone < old.size(); gone++) {
            int same = 0;
            while (gone + same < old.size() && same < now.size() && old.get(gone + same).equals(now.get(same))) {
                same++;
            }
            if (gone + same == old.size()) {
                return gone;
            }
        }
        return 0;
    }

    private void tell(JsonObject live, float room) {
        JsonArray lines = said(live);
        this.chatLit ^= gone(said(this.chatOf), lines) % 2 == 1;
        this.chatOf = live;
        this.chatRoom = room;
        List<Said> all = new ArrayList<>();
        this.chatClock = 0;
        for (JsonElement one : lines) {
            JsonObject line = one.getAsJsonObject();
            String kind = Bot.text(line, "kind");
            int color = "chat".equals(kind) ? TEXT : "kicked".equals(kind) ? SAID_KICK : "script".equals(kind) ? SAID_SCRIPT : SAID_ONLINE;
            Said said = new Said(Bot.text(line, "line"), Bot.text(line, "look"), color);
            all.add(said);
            if (!said.clock.isEmpty()) {
                this.chatClock = Math.max(this.chatClock, width(said.clock, SMALL, false) + 12);
            }
        }
        this.chatLines = new ArrayList<>();
        this.chatTall = 0;
        for (Said said : all) {
            Told told = new Told(said.clock, said.rows(room - this.chatClock, NORMAL));
            this.chatLines.add(told);
            this.chatTall += told.tall;
        }
    }

    private void chat(JsonObject live, float left, float top, float right, float bottom) {
        if (live != this.chatOf || right - left != this.chatRoom) {
            tell(live, right - left);
        }
        if (this.chatLines.isEmpty()) {
            words(Texts.of(live == null ? "loading" : "live.quiet"), left, top + 10, NORMAL, false, DIM);
            this.chatMost = 0;
            return;
        }
        this.chatMost = Math.max(0, this.chatTall - (bottom - top));
        this.chatScroll = Math.max(0, Math.min(this.chatMost, this.chatScroll));
        float y = Math.min(top, bottom - this.chatTall) + this.chatScroll;
        boolean lit = this.chatLit;
        bound(left - 8, top, right + 8, bottom);
        for (Told told : this.chatLines) {
            if (y > top - told.tall && y < bottom) {
                if (lit) {
                    this.paint.box(left - 8, y, right + 8, y + told.tall, 0, HOVER);
                }
                words(told.clock, left, y + 13, SMALL, false, DIM);
                for (int i = 0; i < told.rows.size(); i++) {
                    row(told.rows.get(i), left + this.chatClock, y + 3 + i * 19);
                }
            }
            y += told.tall;
            lit = !lit;
        }
        bar(right + 4, top, bottom, this.chatMost - this.chatScroll, this.chatMost);
        free();
    }

    private void row(List<Said.Piece> row, float x, float y) {
        for (Said.Piece piece : row) {
            float end = x + width(piece.text, NORMAL, piece.is(1));
            this.paint.text(piece.text, x, y + 10, NORMAL, piece.is(1), piece.is(2), piece.color);
            if (piece.is(4)) {
                this.paint.rule(x, y + 16, end, piece.color);
            }
            if (piece.is(8)) {
                this.paint.rule(x, y + 10, end, piece.color);
            }
            x = end;
        }
    }

    // the settings

    private static List<String[]> pairs(String prefix, String... values) {
        List<String[]> all = new ArrayList<>();
        for (String value : values) {
            all.add(new String[] {value, prefix.isEmpty() ? value : Texts.of(prefix + value)});
        }
        return all;
    }

    private static String[] numbers(int from, int to) {
        String[] all = new String[to - from + 1];
        for (int i = 0; i < all.length; i++) {
            all[i] = String.valueOf(from + i);
        }
        return all;
    }

    private float general(Hub.Client client, Bot bot, Form form, float left, float top, float right) {
        float middle = (left + right) / 2;
        float y = top;
        field(form.name, Texts.of("name"), left, y, middle - 10, "TeslaY_AFK");
        field(form.server, Texts.of("server"), middle + 10, y, right, "play.sunucu.com");
        y += 66;
        List<String[]> versions = pairs("", Form.VERSIONS);
        versions.get(0)[1] = Texts.of("version.auto");
        choice("version", Texts.of("version"), left, y, middle - 10, form.version, versions, true, value -> form.version = value);
        choice("auth", Texts.of("auth"), middle + 10, y, right, form.auth, pairs("auth.", "offline", "microsoft"), true, value -> form.auth = value);
        y += 66;
        if ("microsoft".equals(form.auth)) {
            field(form.email, Texts.of("email"), left, y, middle - 10, "ornek@outlook.com");
            y += 66;
        }
        if (bot == null) {
            field(form.count, Texts.of("count"), left, y, left + 110, "1");
            String base = form.name.value().isEmpty() ? "TeslaY_AFK" : form.name.value();
            words(fit(Texts.of("count.hint", base, base.substring(0, Math.min(base.length(), 15)) + "2"), right - left - 130, NORMAL, false), left + 126, y + 34, NORMAL, false, DIM);
            return y + 60;
        }
        check(left, y + 12, Texts.of("enabled"), form.enabled, () -> form.enabled = !form.enabled);
        y += 48;
        this.paint.rule(left, y, right, LINE);
        boolean asks = asks("delete");
        link(left, y + 24, Texts.of(asks ? "delete.sure" : "delete"), RED, () -> sure("delete", () -> {
            this.form = null;
            act(client, "bot.delete", ids(bot.id), "deleted", null);
        }));
        return y + 40;
    }

    private float connection(Form form, float left, float top, float right) {
        float middle = (left + right) / 2;
        float y = top;
        List<String[]> proxies = new ArrayList<>();
        proxies.add(new String[] {"", Texts.of(form.autoProxy ? "proxy.auto" : "proxy.none")});
        proxies.addAll(form.proxies);
        choice("proxy", Texts.of("proxy"), left, y, middle - 10, form.autoProxy ? "" : form.proxy, proxies, !form.autoProxy, value -> form.proxy = value);
        field(form.limit, Texts.of("limit"), middle + 10, y, right, Texts.of("unlimited"));
        y += 66;
        String hint = form.forgetPassword ? "password.gone" : form.hasPassword ? "password.saved" : "password.hint";
        field(form.password, Texts.of("password"), left, y, middle - 10, Texts.of(hint));
        if (form.hasPassword && form.password.text.isEmpty()) {
            link(middle + 10, y + 34, Texts.of(form.forgetPassword ? "password.keep" : "password.remove"), form.forgetPassword ? SOFT : RED, () -> form.forgetPassword = !form.forgetPassword);
        }
        y += 72;
        this.paint.rule(left, y, right, LINE);
        y += 26;
        check(left, y, Texts.of("reconnect"), form.reconnect, () -> form.reconnect = !form.reconnect);
        y += 24;
        if (form.reconnect) {
            float third = (right - left - 40) / 3;
            field(form.least, Texts.of("reconnect.min"), left, y, left + third, "3");
            field(form.most, Texts.of("reconnect.max"), left + third + 20, y, left + third * 2 + 20, "5");
            field(form.tries, Texts.of("reconnect.tries"), right - third, y, right, Texts.of("unlimited"));
            y += 76;
            check(left, y, Texts.of("reconnect.ban"), form.stopOnBan, () -> form.stopOnBan = !form.stopOnBan);
            y += 14;
        }
        return y;
    }

    /** One line of a list that opens; the answer says whether it was turned on or off. */
    private void entry(String title, String under, boolean on, boolean open, float left, float y, float right, Runnable turn, Runnable flip) {
        boolean lit = over(left - 10, y, right + 10, y + 44);
        if (lit) {
            this.paint.box(left - 10, y + 1, right + 10, y + 44, 3, HOVER);
        }
        hit(left - 10, y, right + 10, y + 44, "entry:" + title, flip);
        tick(left, y + 22, on, over(left - 10, y, left + 26, y + 44));
        hit(left - 10, y, left + 26, y + 44, "turn:" + title, turn);
        String name = fit(title, (right - left) * 0.55f, NORMAL, true);
        words(name, left + 30, y + 22, NORMAL, true, on ? TEXT : SOFT);
        float from = left + 46 + width(name, NORMAL, true);
        words(fit(under, right - from - 30, NORMAL, false), from, y + 22, NORMAL, false, DIM);
        arrow(right - 6, y + 22, open, SOFT);
    }

    private float add(String key, float left, float y, Runnable act) {
        plus(left + 7, y + 20, 5, CYAN);
        link(left + 24, y + 20, Texts.of(key), TEXT, act);
        return y + 40;
    }

    private float scripts(Form form, float left, float top, float right) {
        float y = top - 6;
        if (form.scripts.isEmpty()) {
            words(Texts.of("scripts.none"), left, y + 16, NORMAL, false, DIM);
            y += 32;
        }
        for (Form.Script script : new ArrayList<>(form.scripts)) {
            String under = Texts.of("script.commands", script.commands()) + (script.when.isEmpty() ? "" : "  ·  " + Texts.of("when." + script.when));
            entry(script.name.text, under, script.enabled, script.open, left, y, right, () -> script.enabled = !script.enabled, () -> {
                boolean open = !script.open;
                form.scripts.forEach(one -> one.open = false);
                script.open = open;
            });
            y += 45;
            if (script.open) {
                y = script(form, script, left, y + 6, right);
            }
            this.paint.rule(left, y, right, LINE);
        }
        return add("script.add", left, y + 4, () -> {
            form.scripts.forEach(one -> one.open = false);
            form.addScript().open = true;
            this.focus = form.scripts.get(form.scripts.size() - 1).text;
        });
    }

    private float script(Form form, Form.Script script, float left, float top, float right) {
        float third = (right - left - 32) / 3;
        float second = left + third + 16;
        float last = right - third;
        editor(script.text, Texts.of("script.text"), left, top, right, top + 144, Texts.of("script.hint"));
        float y = top + 156;
        field(script.name, Texts.of("script.name"), left, y, left + third, "Script");
        field(script.pause, Texts.of("script.pause"), second, y, second + third, "3");
        choice("when" + form.scripts.indexOf(script), Texts.of("script.when"), last, y, right, script.when, pairs("when.", "", "minute", "hourly", "daily", "weekly", "monthly", "custom"), true, value -> script.when = value);
        y += 64;
        if ("custom".equals(script.when)) {
            field(script.cron, Texts.of("script.cron"), left, y, second + third, "0 30 20 * * *");
            y += 64;
        } else if (!script.when.isEmpty() && !"minute".equals(script.when)) {
            float x = left;
            if ("monthly".equals(script.when)) {
                choice("day", Texts.of("script.day"), x, y, x + third, script.day, pairs("", numbers(1, 31)), true, value -> script.day = value);
                x += third + 16;
            } else if ("weekly".equals(script.when)) {
                choice("weekday", Texts.of("script.weekday"), x, y, x + third, script.weekday, pairs("weekday.", "1", "2", "3", "4", "5", "6", "0"), true, value -> script.weekday = value);
                x += third + 16;
            }
            if (!"hourly".equals(script.when)) {
                choice("hour", Texts.of("script.hour"), x, y, x + third, script.hour, pairs("", numbers(0, 23)), true, value -> script.hour = value);
                x += third + 16;
            }
            choice("minute", Texts.of("script.minute"), x, y, x + third, script.minute, pairs("", numbers(0, 59)), true, value -> script.minute = value);
            y += 64;
        }
        check(left, y + 22, Texts.of("script.loop"), script.loop, () -> script.loop = !script.loop);
        if (script.loop) {
            field(script.again, Texts.of("script.again"), last, y, right, "30");
        }
        y += script.loop ? 62 : 44;
        link(left, y + 6, Texts.of("script.remove"), RED, () -> form.scripts.remove(script));
        return y + 28;
    }

    private float replies(Form form, float left, float top, float right) {
        float y = top - 6;
        if (form.replies.isEmpty()) {
            words(Texts.of("replies.none"), left, y + 16, NORMAL, false, DIM);
            y += 32;
        }
        for (Form.Reply reply : new ArrayList<>(form.replies)) {
            String title = reply.pattern.value().isEmpty() ? Texts.of("reply.new") : reply.pattern.text;
            entry(title, reply.action.text, reply.enabled, reply.open, left, y, right, () -> reply.enabled = !reply.enabled, () -> {
                boolean open = !reply.open;
                form.replies.forEach(one -> one.open = false);
                reply.open = open;
            });
            y += 45;
            if (reply.open) {
                y = reply(form, reply, left, y + 6, right);
            }
            this.paint.rule(left, y, right, LINE);
        }
        return add("reply.add", left, y + 4, () -> {
            form.replies.forEach(one -> one.open = false);
            Form.Reply made = form.addReply();
            made.open = true;
            this.focus = made.pattern;
        });
    }

    private float reply(Form form, Form.Reply reply, float left, float top, float right) {
        float middle = (left + right) / 2;
        float y = top;
        field(reply.pattern, Texts.of("reply.pattern"), left, y, middle - 10, "selam");
        field(reply.action, Texts.of("reply.action"), middle + 10, y, right, "as");
        y += 64;
        field(reply.console, Texts.of("reply.console"), left, y, middle - 10, "");
        field(reply.pause, Texts.of("reply.pause"), middle + 10, y, middle + 130, "0");
        check(middle + 150, y + 34, Texts.of("reply.regex"), reply.regex, () -> reply.regex = !reply.regex);
        y += 66;
        link(left, y + 6, Texts.of("reply.remove"), RED, () -> form.replies.remove(reply));
        return y + 28;
    }

    private void footer(Hub.Client client, Bot bot, Form form, float left, float top, float right) {
        this.paint.rule(left, top, right, LINE);
        String label = form.saving ? Texts.of("saving") : bot != null ? Texts.of("save") : form.bots() == 1 ? Texts.of("create") : Texts.of("create.many", form.bots());
        float edge = button(right - 20, top + 12, label, Look.MAIN, form.whole(), () -> save(client, bot, form)) - 8;
        edge = button(edge, top + 12, Texts.of("cancel"), Look.PLAIN, !form.saving, () -> {
            this.form = null;
            this.fresh = false;
            this.focus = null;
            this.tab = bot == null ? 0 : this.tab;
        });
        if (bot != null) {
            words(fit(Texts.of(bot.running() ? "changed.running" : "changed"), edge - left - 40, NORMAL, false), left + 24, top + 28, NORMAL, false, SOFT);
        }
    }

    // what the buttons do

    private static JsonObject ids(String bot) {
        JsonObject params = new JsonObject();
        JsonArray ids = new JsonArray();
        ids.add(new JsonPrimitive(bot));
        params.add("ids", ids);
        return params;
    }

    private void act(Hub.Client client, String action, JsonObject params, String done, Runnable then) {
        this.hub.call(client, action, params, answer -> {
            boolean ok = Bot.flag(answer, "ok");
            note(ok ? Texts.of(done) : Texts.reason(Bot.text(answer, "error")), !ok);
            if (ok && then != null) {
                then.run();
            }
        });
    }

    private void rejoin(Hub.Client client, Bot bot) {
        act(client, "bot.stop", ids(bot.id), "rejoining", () -> act(client, "bot.start", ids(bot.id), "rejoining", null));
    }

    private void say(Hub.Client client, Bot bot) {
        String text = this.say.value();
        if (text.isEmpty() || !bot.online()) {
            return;
        }
        JsonObject params = ids(bot.id);
        params.addProperty("text", text);
        this.say.set("");
        this.chatScroll = 0;
        act(client, "bot.send", params, "sent", () -> this.liveAt = System.currentTimeMillis() - 1000);
    }

    private void save(Hub.Client client, Bot bot, Form form) {
        form.saving = true;
        this.focus = null;
        JsonObject params = new JsonObject();
        params.add("form", form.out());
        this.hub.call(client, bot == null ? "bot.create" : "bot.edit", params, answer -> {
            form.saving = false;
            if (!Bot.flag(answer, "ok")) {
                note(Texts.reason(Bot.text(answer, "error")), true);
                return;
            }
            note(Texts.of(bot == null ? "created" : "saved"), false);
            JsonObject result = answer.getAsJsonObject("result");
            String id = bot == null ? result.getAsJsonArray("ids").get(0).getAsString() : Bot.text(result, "id");
            if (this.form == form) {
                this.form = null;
                this.fresh = false;
                this.tab = bot == null ? 0 : this.tab;
                wait(client, id);
            }
            if (Bot.flag(result, "stopped")) {
                act(client, "bot.start", ids(id), "rejoining", null);
            }
        });
    }

    /** The list still shows the bots as they were: the bot of the new id is chosen before it is there. */
    private void wait(Hub.Client client, String id) {
        picked = id;
        client.bots = null;
    }

    private void play(Bot bot) {
        try {
            this.hub.platform.join(Via.host(this.hub.platform.protocol(), bot.protocol), Door.open(this.hub, bot), bot);
        } catch (IOException error) {
            note(Texts.of("e.offline"), true);
        }
    }

    public void note(String text, boolean bad) {
        this.note = text;
        this.noteBad = bad;
        this.noteUntil = System.currentTimeMillis() + (bad ? 5000 : 2200);
    }

    /** The words for something a Minecraft version has to say here. */
    public void tell(String key) {
        note(Texts.of(key), true);
    }

    private boolean asks(String what) {
        return this.sure.equals(what) && System.currentTimeMillis() < this.sureUntil;
    }

    private void sure(String what, Runnable then) {
        if (asks(what)) {
            this.sure = "";
            then.run();
        } else {
            this.sure = what;
            this.sureUntil = System.currentTimeMillis() + 3500;
        }
    }

    // input, in Minecraft's units

    public boolean click(double x, double y) {
        return press((float) (x * this.ratio), (float) (y * this.ratio));
    }

    /** The first button (or bot, client, field) with this label; for the tests. */
    public boolean press(String label) {
        for (Hit hit : this.hits) {
            if (hit.label.equals(label) && hit.bottom > hit.top) {
                boolean done = press((hit.left + hit.right) / 2, (hit.top + hit.bottom) / 2);
                release();
                return done;
            }
        }
        return false;
    }

    public String labels() {
        StringBuilder all = new StringBuilder();
        for (Hit hit : this.hits) {
            all.append(hit.label).append(" | ");
        }
        return all + "[" + this.hub.state + " " + this.hub.error + "] " + this.note;
    }

    public void wheel(double amount) {
        float by = (float) -amount * 46;
        if (turned(by)) {
            return;
        }
        if (this.mouseX >= this.listLeft && this.mouseX < this.listRight) {
            this.listScroll = Math.max(0, Math.min(this.listMost, this.listScroll + by));
        } else if (this.tab == 0) {
            this.chatScroll = Math.max(0, Math.min(this.chatMost, this.chatScroll - by));
        } else {
            this.bodyScroll = Math.max(0, Math.min(this.bodyMost, this.bodyScroll + by));
        }
    }

    public void type(String text) {
        if (this.focus != null) {
            this.focus.type(this.focus == this.code ? text.trim() : text);
        }
    }

    public boolean writes() {
        return this.focus != null;
    }

    public void key(Key key, boolean shift) {
        if (key == Key.ESCAPE) {
            if (!this.open.isEmpty()) {
                this.open = "";
                this.renamed = "";
            } else if (this.focus != null && this.hub.state != Hub.State.UNLINKED) {
                this.focus = null;
            } else {
                leaveForm(this.shut);
            }
        } else if (key == Key.PASTE) {
            type(this.hub.platform.clipboard());
        } else if (key == Key.TAB) {
            next();
        } else if (this.focus == null) {
            return;
        } else if (key == Key.COPY || key == Key.CUT) {
            if (!this.focus.marked().isEmpty()) {
                this.hub.platform.copy(this.focus.marked());
                if (key == Key.CUT) {
                    this.focus.key(Key.DELETE, false);
                }
            }
        } else if (key != Key.ENTER) {
            this.focus.key(key, shift);
        } else if (this.focus.many) {
            this.focus.type("\n");
        } else if (this.focus == this.code) {
            press(Texts.of("link.button"));
        } else if (this.focus == this.rename) {
            renamed();
        } else if (this.focus == this.say) {
            press(Texts.of("send"));
            this.focus = this.say;
        } else if (this.focus == this.search) {
            this.focus = null;
        } else {
            next();
        }
    }
}
