package tr.teslay.mod.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The pieces the menu is made of (buttons, fields, lists to choose from) and what the mouse and the keys do to them. */
abstract class Board {
    static final int BACK = 0xFF110F18;
    static final int SIDE = 0xFF0C0B12;
    static final int LINE = 0xFF272232;
    static final int HOVER = 0xFF1A1724;
    static final int PICKED = 0xFF241C3C;
    static final int INPUT = 0xFF0A0910;
    static final int EDGE = 0xFF332D42;
    static final int KEY = 0xFF262033;
    static final int KEY_LIT = 0xFF322A44;
    static final int TEXT = 0xFFEFEDF5;
    static final int SOFT = 0xFFA8A3B6;
    static final int DIM = 0xFF716B80;
    static final int PURPLE = 0xFF8250EE;
    static final int PURPLE_LIT = 0xFF9468F7;
    static final int CYAN = 0xFF00E5FF;
    static final int GREEN = 0xFF34D399;
    static final int AMBER = 0xFFF5B041;
    /** The colours of the app's console. */
    static final int SAID_ONLINE = 0xFFA7F3D0;
    static final int SAID_SCRIPT = 0xFFC4B5FD;
    static final int SAID_KICK = 0xFFF87171;
    static final int RED = 0xFFF26D78;
    static final float SMALL = 11.5f;
    static final float NORMAL = 13;
    private static final float ROW = 18;
    private static final int LISTED = 9;

    enum Look { MAIN, PLAIN, QUIET, DANGER }

    static final class Hit {
        final float left;
        final float top;
        final float right;
        final float bottom;
        final String label;
        final Runnable act;

        Hit(float left, float top, float right, float bottom, String label, Runnable act) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
            this.label = label;
            this.act = act;
        }

        boolean holds(double x, double y) {
            return x >= this.left && x < this.right && y >= this.top && y < this.bottom;
        }
    }

    private static final class Place {
        final Field field;
        final float left;
        final float top;
        final float right;
        final float bottom;

        Place(Field field, float left, float top, float right, float bottom) {
            this.field = field;
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }
    }

    final Paint paint = new Paint();
    List<Hit> hits = new ArrayList<>();
    private List<Place> places = new ArrayList<>();
    Field focus;
    /** The list that is open, or "". */
    String open = "";
    private Runnable popup;
    private float popupScroll;
    private float popupMost;
    float mouseX;
    float mouseY;
    private boolean held;
    private float clipTop;
    private float clipBottom;
    private long clickedAt;
    private String clicked = "";
    boolean twice;

    void frame(float mouseX, float mouseY) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.hits = new ArrayList<>();
        this.places = new ArrayList<>();
        this.popup = null;
        free();
    }

    /** After everything else of the frame: an open list lies on top. */
    void popups(float left, float top, float right, float bottom) {
        Runnable last = this.popup;
        if (last == null) {
            this.open = "";
            return;
        }
        hit(left, top, right, bottom, "", () -> this.open = "");
        last.run();
        free();
    }

    void bound(float left, float top, float right, float bottom) {
        this.paint.clip(left, top, right, bottom);
        this.clipTop = top;
        this.clipBottom = bottom;
    }

    void free() {
        this.paint.unclip();
        this.clipTop = -1e6f;
        this.clipBottom = 1e6f;
    }

    void hit(float left, float top, float right, float bottom, String label, Runnable act) {
        this.hits.add(new Hit(left, Math.max(this.clipTop, top), right, Math.min(this.clipBottom, bottom), label, act));
    }

    /** The mouse is there and no open list lies between. */
    boolean over(float left, float top, float right, float bottom) {
        return (this.open.isEmpty() || this.popup == null) && inside(left, top, right, bottom);
    }

    private boolean inside(float left, float top, float right, float bottom) {
        return this.mouseX >= left && this.mouseX < right && this.mouseY >= Math.max(top, this.clipTop) && this.mouseY < Math.min(bottom, this.clipBottom);
    }

    // words

    float width(String text, float size, boolean bold) {
        return this.paint.width(text, size, bold);
    }

    String fit(String text, float room, float size, boolean bold) {
        if (width(text, size, bold) <= room) {
            return text;
        }
        int end = text.length();
        while (end > 0 && width(text.substring(0, end) + "…", size, bold) > room) {
            end--;
        }
        return end == 0 ? "" : text.substring(0, end).trim() + "…";
    }

    void words(String text, float x, float middle, float size, boolean bold, int color) {
        this.paint.text(text, x, middle, size, bold, color);
    }

    void centered(String text, float left, float right, float middle, float size, boolean bold, int color) {
        words(text, (left + right - width(text, size, bold)) / 2, middle, size, bold, color);
    }

    List<String> lines(String text, float room, float size, boolean bold) {
        List<String> all = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() > 0 && width(line + " " + word, size, bold) > room) {
                all.add(line.toString());
                line.setLength(0);
            }
            line.append(line.length() == 0 ? "" : " ").append(word);
        }
        all.add(line.toString());
        return all;
    }

    /** The answer is where the text ends. */
    float wrapped(String text, float x, float y, float room, float size, int color) {
        float at = y;
        for (String line : lines(text, room, size, false)) {
            words(line, x, at + 8, size, false, color);
            at += ROW;
        }
        return at;
    }

    // buttons

    /** A button that ends at {@code right}; the answer is where it begins. */
    float button(float right, float top, String label, Look look, boolean active, Runnable act) {
        float left = right - Math.max(64, width(label, NORMAL, true) + 28);
        button(left, top, right, label, look, active, act);
        return left;
    }

    void button(float left, float top, float right, String label, Look look, boolean active, Runnable act) {
        float bottom = top + 32;
        boolean lit = active && over(left, top, right, bottom);
        int back = look == Look.MAIN ? lit ? PURPLE_LIT : PURPLE : look == Look.DANGER ? lit ? 0xFFC93B48 : 0xFFA82B37 : lit ? KEY_LIT : KEY;
        this.paint.box(left, top, right, bottom, 4, active ? back : 0xFF1C1826);
        centered(label, left, right, top + 16, NORMAL, true, active ? TEXT : DIM);
        if (active) {
            hit(left, top, right, bottom, label, act);
        }
    }

    /** Only words; the answer is where they end. */
    float link(float left, float middle, String label, int color, Runnable act) {
        float right = left + width(label, NORMAL, false);
        boolean lit = over(left - 4, middle - 12, right + 4, middle + 12);
        words(label, left, middle, NORMAL, false, color);
        if (lit) {
            this.paint.rule(left, middle + 9, right, color);
        }
        hit(left - 4, middle - 12, right + 4, middle + 12, label, act);
        return right;
    }

    /** The answer is where the label ends. */
    float check(float left, float middle, String label, boolean on, Runnable act) {
        float right = left + 26 + width(label, NORMAL, false);
        boolean lit = over(left - 4, middle - 12, right + 4, middle + 12);
        tick(left, middle, on, lit);
        words(label, left + 26, middle, NORMAL, false, TEXT);
        hit(left - 4, middle - 12, right + 4, middle + 12, label, act);
        return right;
    }

    void tick(float left, float middle, boolean on, boolean lit) {
        if (on) {
            this.paint.box(left, middle - 8, left + 16, middle + 8, 3, lit ? PURPLE_LIT : PURPLE);
            this.paint.stroke(1.8f, TEXT, left + 4, middle + 0.5f, left + 7, middle + 3.5f, left + 12, middle - 3);
        } else {
            this.paint.frame(left, middle - 8, left + 16, middle + 8, 3, lit ? SOFT : EDGE, INPUT);
        }
    }

    void cross(float x, float y, float half, int color) {
        this.paint.stroke(1.5f, color, x - half, y - half, x + half, y + half);
        this.paint.stroke(1.5f, color, x - half, y + half, x + half, y - half);
    }

    void plus(float x, float y, float half, int color) {
        this.paint.stroke(1.6f, color, x - half, y, x + half, y);
        this.paint.stroke(1.6f, color, x, y - half, x, y + half);
    }

    void arrow(float x, float y, boolean up, int color) {
        float tip = up ? -2.2f : 2.2f;
        this.paint.stroke(1.5f, color, x - 4, y - tip, x, y + tip, x + 4, y - tip);
    }

    void glass(float x, float y, int color) {
        this.paint.ring(x - 1, y - 1, 4.4f, 1.5f, color);
        this.paint.stroke(1.5f, color, x + 2.4f, y + 2.4f, x + 5.4f, y + 5.4f);
    }

    void pencil(float x, float y, int color) {
        this.paint.stroke(1.4f, color, x - 5, y + 5, x - 4, y + 1.5f, x + 2.5f, y - 5, x + 5, y - 2.5f, x - 1.5f, y + 4, x - 5, y + 5);
    }

    // lists

    /** A closed list with its label above; {@code options} are pairs of value and words. */
    void choice(String id, String label, float left, float top, float right, String value, List<String[]> options, boolean active, Consumer<String> then) {
        if (!label.isEmpty()) {
            words(label, left, top + 7, SMALL, false, SOFT);
        }
        float box = label.isEmpty() ? top : top + 18;
        String shown = "";
        for (String[] option : options) {
            shown = option[0].equals(value) ? option[1] : shown;
        }
        boolean lit = active && over(left, box, right, box + 32);
        this.paint.frame(left, box, right, box + 32, 4, this.open.equals(id) ? PURPLE : lit ? DIM : EDGE, INPUT);
        words(fit(shown, right - left - 38, NORMAL, false), left + 10, box + 16, NORMAL, false, active ? TEXT : DIM);
        arrow(right - 15, box + 16, this.open.equals(id), active ? SOFT : DIM);
        if (active) {
            hit(left, box, right, box + 32, "list:" + id, () -> {
                this.open = id;
                this.focus = null;
                int at = 0;
                for (int i = 0; i < options.size(); i++) {
                    at = options.get(i)[0].equals(value) ? i : at;
                }
                this.popupScroll = Math.max(0, (at - LISTED / 2) * 30);
            });
        }
        if (this.open.equals(id)) {
            float under = this.clipBottom;
            this.popup = () -> options(left, box, right, Math.min(under, 1e5f), value, options, then);
        }
    }

    /** Where popups have to end; set by the menu. */
    float floor;

    private void options(float left, float box, float right, float under, String value, List<String[]> options, Consumer<String> then) {
        float tall = Math.min(options.size(), LISTED) * 30;
        this.popupMost = options.size() * 30 - tall;
        this.popupScroll = Math.max(0, Math.min(this.popupMost, this.popupScroll));
        float top = box + 36 + tall > this.floor ? Math.max(8, box - 6 - tall) : box + 36;
        free();
        this.paint.frame(left, top - 1, right, top + tall + 1, 4, EDGE, 0xFF17141F);
        this.clipTop = top;
        this.clipBottom = top + tall;
        this.paint.clip(left + 1, top, right - 1, top + tall);
        for (int i = 0; i < options.size(); i++) {
            float y = top + i * 30 - this.popupScroll;
            if (y + 30 <= top || y >= top + tall) {
                continue;
            }
            String[] option = options.get(i);
            boolean on = option[0].equals(value);
            if (on || inside(left, y, right, y + 30)) {
                this.paint.box(left + 1, y, right - 1, y + 30, 0, on ? PICKED : HOVER);
            }
            words(fit(option[1], right - left - 24, NORMAL, false), left + 10, y + 15, NORMAL, false, TEXT);
            hit(left, y, right, y + 30, "option:" + option[1], () -> {
                this.open = "";
                then.accept(option[0]);
            });
        }
        bar(right - 5, top, top + tall, this.popupScroll, this.popupMost);
    }

    /** A popup the menu draws itself. */
    void popup(Runnable draw) {
        this.popupMost = 0;
        this.popup = draw;
    }

    boolean lit(float left, float top, float right, float bottom) {
        return inside(left, top, right, bottom);
    }

    void bar(float x, float top, float bottom, float scroll, float most) {
        if (most > 0.5f) {
            float room = bottom - top - 4;
            float tall = Math.max(18, room * room / (room + most));
            float at = top + 2 + (room - tall) * scroll / most;
            this.paint.box(x, at, x + 3, at + tall, 1.5f, 0xFF4A4358);
        }
    }

    // fields

    void field(Field field, String label, float left, float top, float right, String hint) {
        if (!label.isEmpty()) {
            words(fit(label, right - left, SMALL, false), left, top + 7, SMALL, false, SOFT);
        }
        float box = label.isEmpty() ? top : top + 18;
        boolean on = this.focus == field;
        this.paint.frame(left, box, right, box + 32, 4, on ? PURPLE : over(left, box, right, box + 32) ? DIM : EDGE, INPUT);
        line(field, label.isEmpty() ? hint : label, left + 10, box, right - 10, box + 32, hint);
    }

    /** The text of a field without a box around it. */
    void line(Field field, String name, float left, float top, float right, float bottom, String hint) {
        boolean on = this.focus == field;
        this.places.add(new Place(field, left, top, right, bottom));
        String shown = shown(field);
        float room = right - left;
        float middle = (top + bottom) / 2;
        float at = width(shown.substring(0, field.cursor), NORMAL, false);
        field.slide = Math.max(0, Math.min(field.slide, at - room / 4));
        if (at - field.slide > room - 2) {
            field.slide = at - room + 2;
        }
        float clipTop = this.clipTop;
        float clipBottom = this.clipBottom;
        this.paint.clip(left - 1, Math.max(clipTop, top), right + 1, Math.min(clipBottom, bottom));
        if (on && field.from() != field.to()) {
            float from = left - field.slide + width(shown.substring(0, field.from()), NORMAL, false);
            this.paint.box(from, middle - 9, from + width(shown.substring(field.from(), field.to()), NORMAL, false), middle + 9, 0, 0xFF4B3392);
        }
        if (shown.isEmpty()) {
            words(fit(hint, room, NORMAL, false), left, middle, NORMAL, false, DIM);
        }
        words(shown, left - field.slide, middle, NORMAL, false, TEXT);
        if (on && blink()) {
            this.paint.post(left - field.slide + at, middle - 8, middle + 8, CYAN);
        }
        if (clipTop > -1e5f) {
            this.paint.clip(-1e4f, clipTop, 1e4f, clipBottom);
        } else {
            this.paint.unclip();
        }
        hit(left - 10, top, right + 10, bottom, "field:" + name, () -> take(field));
        drag(field);
    }

    private static boolean blink() {
        return System.currentTimeMillis() / 530 % 2 == 0;
    }

    private static String shown(Field field) {
        if (!field.secret) {
            return field.text;
        }
        StringBuilder dots = new StringBuilder();
        for (int i = 0; i < field.text.length(); i++) {
            dots.append('•');
        }
        return dots.toString();
    }

    private void take(Field field) {
        this.focus = field;
        field.put(at(field), false);
        if (this.twice && !field.many) {
            field.key(Key.SELECT_ALL, false);
        } else {
            this.held = true;
        }
    }

    private void drag(Field field) {
        if (this.held && this.focus == field) {
            int at = at(field);
            if (at != field.cursor) {
                field.put(at, true);
            }
        }
    }

    /** The letter of the field under the mouse. */
    private int at(Field field) {
        for (Place place : this.places) {
            if (place.field != field) {
                continue;
            }
            int from = 0;
            int to = field.text.length();
            if (field.many) {
                int row = (int) Math.max(0, Math.floor((this.mouseY - place.top + field.scroll) / ROW));
                for (; row > 0 && field.lineEnd(from) < to; row--) {
                    from = field.lineEnd(from) + 1;
                }
                to = field.lineEnd(from);
            }
            String shown = shown(field);
            float x = this.mouseX - place.left + field.slide;
            float before = 0;
            for (int i = from; i < to; i++) {
                float next = width(shown.substring(from, i + 1), NORMAL, false);
                if (x < (before + next) / 2) {
                    return i;
                }
                before = next;
            }
            return to;
        }
        return field.cursor;
    }

    /** A field of many lines. */
    void editor(Field field, String label, float left, float top, float right, float bottom, String hint) {
        words(label, left, top + 7, SMALL, false, SOFT);
        float box = top + 18;
        boolean on = this.focus == field;
        this.paint.frame(left, box, right, bottom, 4, on ? PURPLE : over(left, box, right, bottom) ? DIM : EDGE, INPUT);
        float inX = left + 10;
        float inY = box + 7;
        float outX = right - 12;
        float outY = bottom - 7;
        this.places.add(new Place(field, inX, inY, outX, outY));
        String[] rows = field.text.split("\n", -1);
        int start = field.lineStart(field.cursor);
        int row = 0;
        for (int i = 0; i < start; i++) {
            row += field.text.charAt(i) == '\n' ? 1 : 0;
        }
        float tall = outY - inY;
        float most = Math.max(0, rows.length * ROW - tall);
        if (on && field.cursor != field.seen) {
            field.scroll = Math.max(Math.min(field.scroll, row * ROW), (row + 1) * ROW - tall);
        }
        field.seen = field.cursor;
        field.scroll = Math.max(0, Math.min(most, field.scroll));
        float x = width(field.text.substring(start, field.cursor), NORMAL, false);
        field.slide = on && x > outX - inX - 2 ? x - (outX - inX) + 2 : 0;
        float clipTop = this.clipTop;
        float clipBottom = this.clipBottom;
        this.paint.clip(left + 2, Math.max(clipTop, inY - 4), right - 2, Math.min(clipBottom, outY + 4));
        if (field.text.isEmpty()) {
            String[] hints = hint.split("\n");
            for (int i = 0; i < hints.length; i++) {
                words(hints[i], inX, inY + i * ROW + 9, NORMAL, false, DIM);
            }
        }
        int first = 0;
        for (int i = 0; i < rows.length; i++) {
            float y = inY + i * ROW - field.scroll;
            int last = first + rows[i].length();
            if (y > inY - ROW - 4 && y < outY + 4) {
                if (on && field.from() < field.to() && field.from() <= last && field.to() > first) {
                    int from = Math.max(first, field.from());
                    int to = Math.min(last, field.to());
                    float begin = inX - field.slide + width(field.text.substring(first, from), NORMAL, false);
                    this.paint.box(begin, y, begin + width(field.text.substring(from, to), NORMAL, false) + (field.to() > last ? 5 : 0), y + ROW, 0, 0xFF4B3392);
                }
                words(rows[i], inX - field.slide, y + 9, NORMAL, false, TEXT);
                if (on && i == row && blink()) {
                    this.paint.post(inX - field.slide + x, y + 1, y + ROW - 1, CYAN);
                }
            }
            first = last + 1;
        }
        if (clipTop > -1e5f) {
            this.paint.clip(-1e4f, clipTop, 1e4f, clipBottom);
        } else {
            this.paint.unclip();
        }
        bar(right - 7, box + 2, bottom - 2, field.scroll, most);
        field.reach = most;
        hit(left, box, right, bottom, "field:" + label, () -> take(field));
        drag(field);
    }

    // input

    boolean press(float x, float y) {
        this.mouseX = x;
        this.mouseY = y;
        this.focus = null;
        for (int i = this.hits.size() - 1; i >= 0; i--) {
            Hit hit = this.hits.get(i);
            if (hit.holds(x, y)) {
                long now = System.currentTimeMillis();
                this.twice = hit.label.equals(this.clicked) && now - this.clickedAt < 350;
                this.clicked = this.twice ? "" : hit.label;
                this.clickedAt = now;
                hit.act.run();
                return true;
            }
        }
        this.open = "";
        return false;
    }

    public void release() {
        this.held = false;
    }

    /** The wheel over an open list or a long field; {@code by} in units of this board. */
    boolean turned(float by) {
        if (!this.open.isEmpty()) {
            this.popupScroll = Math.max(0, Math.min(this.popupMost, this.popupScroll + by));
            return true;
        }
        for (Place place : this.places) {
            Field field = place.field;
            if (field.many && field.reach > 0 && this.mouseX >= place.left && this.mouseX < place.right && this.mouseY >= place.top && this.mouseY < place.bottom) {
                float to = Math.max(0, Math.min(field.reach, field.scroll + by));
                if (to != field.scroll) {
                    field.scroll = to;
                    return true;
                }
            }
        }
        return false;
    }

    void next() {
        int at = -1;
        for (int i = 0; i < this.places.size(); i++) {
            at = this.places.get(i).field == this.focus ? i : at;
        }
        if (!this.places.isEmpty()) {
            this.focus = this.places.get((at + 1) % this.places.size()).field;
            this.focus.key(this.focus.many ? Key.HOME : Key.SELECT_ALL, false);
        }
    }
}
