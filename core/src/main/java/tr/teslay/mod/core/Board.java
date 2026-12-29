package tr.teslay.mod.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The pieces the menu is made of (buttons, fields, lists to choose from) and what the mouse and the keys do to them. */
abstract class Board {
    static final float PX = Paint.PX;
    /** On the light panel. */
    static final int TEXT = 0xFF3F3F3F;
    static final int SOFT = 0xFF555555;
    static final int DIM = 0xFF7B7B7B;
    static final int AMBER = 0xFF8A4300;
    static final int RED = 0xFF981A1A;
    static final int LINK = 0xFF2A3C9C;
    /** On everything dark. */
    static final int WHITE = 0xFFFFFFFF;
    static final int GREY = 0xFFA8A8A8;
    /** The lesser words on a button. */
    static final int PALE = 0xFFD0D0D0;
    static final int FAINT = 0xFF707070;
    static final int YELLOW = 0xFFFFFF55;
    static final int GREEN = 0xFF55FF55;
    static final int GOLD = 0xFFFFAA00;
    static final int LIGHT_RED = 0xFFFF5555;
    static final int BLACK = 0xFF000000;
    static final int DARK = 0xFF1C1C1C;
    static final int HOVER = 0xFF343434;
    private static final int TIP_HOVER = 0xFF2B1547;
    private static final int TIP_PICKED = 0xFF41206F;
    private static final int MARKED = 0xFF2A35C8;
    /** The colours of the app's console. */
    static final int SAID_ONLINE = 0xFFA7F3D0;
    static final int SAID_SCRIPT = 0xFFC4B5FD;
    static final int SAID_KICK = 0xFFF87171;
    static final float TALL = 20 * PX;
    /** What a button or a field takes of the menu; the button itself is as low as in the game. */
    private static final float SLOT = 32;
    private static final float GAP = (SLOT - TALL) / 2;
    private static final String[] TICK = {"......##", ".....##.", "....##..", "#..##...", "####....", ".##....."};
    private static final String[] CROSS = {"#.....#", "##...##", ".##.##.", "..###..", ".##.##.", "##...##", "#.....#"};
    private static final String[] PLUS = {"...#...", "...#...", "...#...", "#######", "...#...", "...#...", "...#..."};
    private static final String[] DOWN = {"#######", ".#####.", "..###..", "...#..."};
    private static final String[] UP = {"...#...", "..###..", ".#####.", "#######"};
    private static final String[] GLASS = {".####...", "#....#..", "#....#..", "#....#..", ".####...", ".....##.", "......##"};
    private static final String[] PENCIL = {".....##.", "....####", "...####.", "..####..", ".####...", "###.....", "##......"};
    private static final float ROW = 12 * PX;
    private static final int LISTED = 9;
    private static final float OPTION = 18 * PX;

    enum Look { MAIN, PLAIN }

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

    float width(String text) {
        return this.paint.width(text, false);
    }

    String fit(String text, float room) {
        if (width(text) <= room) {
            return text;
        }
        int end = text.length();
        while (end > 0 && width(text.substring(0, end) + "…") > room) {
            end--;
        }
        return end == 0 ? "" : text.substring(0, end).trim() + "…";
    }

    void words(String text, float x, float middle, int color) {
        this.paint.text(text, x, middle, 1, false, false, color);
    }

    /** Twice as big. */
    void title(String text, float x, float middle, int color) {
        this.paint.text(text, x, middle, 2, false, false, color);
    }

    void centeredTitle(String text, float left, float right, float middle, int color) {
        title(text, (left + right) / 2 - width(text), middle, color);
    }

    void centered(String text, float left, float right, float middle, int color) {
        words(text, (left + right - width(text)) / 2, middle, color);
    }

    List<String> lines(String text, float room) {
        List<String> all = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() > 0 && width(line + " " + word) > room) {
                all.add(line.toString());
                line.setLength(0);
            }
            line.append(line.length() == 0 ? "" : " ").append(word);
        }
        all.add(line.toString());
        return all;
    }

    /** The answer is where the text ends. */
    float wrapped(String text, float x, float y, float room, int color) {
        float at = y;
        for (String line : lines(text, room)) {
            words(line, x, at + ROW / 2, color);
            at += ROW;
        }
        return at;
    }

    // buttons

    /** A button that ends at {@code right}; the answer is where it begins. */
    float button(float right, float top, String label, Look look, boolean active, Runnable act) {
        float left = right - Math.max(72, width(label) + 24);
        button(left, top, right, label, look, active, act);
        return left;
    }

    void button(float left, float top, float right, String label, Look look, boolean active, Runnable act) {
        boolean lit = active && over(left, top + GAP, right, top + GAP + TALL);
        this.paint.button(left, top + GAP, right, top + GAP + TALL, active ? lit ? Skin.LIT : Skin.PLAIN : Skin.OFF);
        centered(label, left, right, top + SLOT / 2, active ? look == Look.MAIN ? YELLOW : WHITE : GREY);
        if (active) {
            hit(left, top + GAP, right, top + GAP + TALL, label, act);
        }
    }

    /** Only words; the answer is where they end. */
    float link(float left, float middle, String label, int color, Runnable act) {
        float right = left + width(label);
        boolean lit = over(left - 4, middle - 12, right + 4, middle + 12);
        words(label, left, middle, color);
        if (lit) {
            this.paint.rule(left, middle + 5 * PX, right, color);
        }
        hit(left - 4, middle - 12, right + 4, middle + 12, label, act);
        return right;
    }

    /** The answer is where the label ends. */
    float check(float left, float middle, String label, boolean on, Runnable act) {
        float right = left + 26 + width(label);
        boolean lit = over(left - 4, middle - 12, right + 4, middle + 12);
        tick(left, middle, on, lit);
        words(label, left + 26, middle, TEXT);
        hit(left - 4, middle - 12, right + 4, middle + 12, label, act);
        return right;
    }

    void tick(float left, float middle, boolean on, boolean lit) {
        float half = 7 * PX;
        this.paint.edge(left, middle - half, left + 2 * half, middle + half, lit ? WHITE : GREY, BLACK);
        if (on) {
            this.paint.icon(TICK, left + half, middle, GREEN);
        }
    }

    void cross(float x, float y, int color) {
        this.paint.icon(CROSS, x, y, color);
    }

    void plus(float x, float y, int color) {
        this.paint.icon(PLUS, x, y, color);
    }

    void arrow(float x, float y, boolean up, int color) {
        this.paint.icon(up ? UP : DOWN, x, y, color);
    }

    void glass(float x, float y, int color) {
        this.paint.icon(GLASS, x, y, color);
    }

    void pencil(float x, float y, int color) {
        this.paint.icon(PENCIL, x, y, color);
    }

    void done(float x, float y, int color) {
        this.paint.icon(TICK, x, y, color);
    }

    // lists

    /** A closed list with its label above; {@code options} are pairs of value and words. */
    void choice(String id, String label, float left, float top, float right, String value, List<String[]> options, boolean active, Consumer<String> then) {
        if (!label.isEmpty()) {
            words(label, left, top + 7, SOFT);
        }
        float box = label.isEmpty() ? top : top + 18;
        String shown = "";
        for (String[] option : options) {
            shown = option[0].equals(value) ? option[1] : shown;
        }
        boolean lit = active && (over(left, box, right, box + SLOT) || this.open.equals(id));
        this.paint.button(left, box + GAP, right, box + GAP + TALL, active ? lit ? Skin.LIT : Skin.PLAIN : Skin.OFF);
        words(fit(shown, right - left - 38), left + 10, box + SLOT / 2, active ? WHITE : GREY);
        arrow(right - 14, box + SLOT / 2, this.open.equals(id), active ? WHITE : GREY);
        if (active) {
            hit(left, box, right, box + SLOT, "list:" + id, () -> {
                this.open = id;
                this.focus = null;
                int at = 0;
                for (int i = 0; i < options.size(); i++) {
                    at = options.get(i)[0].equals(value) ? i : at;
                }
                this.popupScroll = Math.max(0, (at - LISTED / 2) * OPTION);
            });
        }
        if (this.open.equals(id)) {
            this.popup = () -> options(left, box, right, value, options, then);
        }
    }

    /** Where popups have to end; set by the menu. */
    float floor;

    private void options(float left, float box, float right, String value, List<String[]> options, Consumer<String> then) {
        float tall = Math.min(options.size(), LISTED) * OPTION;
        this.popupMost = options.size() * OPTION - tall;
        this.popupScroll = Math.max(0, Math.min(this.popupMost, this.popupScroll));
        float edge = 3 * PX;
        float under = box + SLOT;
        float top = under + tall + 2 * edge > this.floor ? Math.max(8, box - edge - tall) : under + edge;
        free();
        this.paint.tip(left, top - edge, right, top + tall + edge);
        this.clipTop = top;
        this.clipBottom = top + tall;
        this.paint.clip(left + edge, top, right - edge, top + tall);
        for (int i = 0; i < options.size(); i++) {
            float y = top + i * OPTION - this.popupScroll;
            if (y + OPTION <= top || y >= top + tall) {
                continue;
            }
            String[] option = options.get(i);
            boolean on = option[0].equals(value);
            if (on || inside(left, y, right, y + OPTION)) {
                tipRow(left, y, right, y + OPTION, on);
            }
            words(fit(option[1], right - left - 24), left + 10, y + OPTION / 2, WHITE);
            hit(left, y, right, y + OPTION, "option:" + option[1], () -> {
                this.open = "";
                then.accept(option[0]);
            });
        }
        bar(right - 9 * PX, top, top + tall, this.popupScroll, this.popupMost);
    }

    /** The row of a dark list under the mouse or the chosen one. */
    void tipRow(float left, float top, float right, float bottom, boolean on) {
        this.paint.box(left + 2 * PX, top, right - 2 * PX, bottom, on ? TIP_PICKED : TIP_HOVER);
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
            float room = bottom - top;
            float tall = Math.max(18, room * room / (room + most));
            float at = top + (room - tall) * scroll / most;
            this.paint.box(x, top, x + 6 * PX, bottom, BLACK);
            this.paint.box(x, at, x + 6 * PX, at + tall, 0xFF808080);
            this.paint.box(x, at, x + 5 * PX, at + tall - PX, 0xFFC0C0C0);
        }
    }

    /** A place to scroll to: always a whole pixel of the game. */
    static float held(float scroll, float most) {
        return Math.round(Math.max(0, Math.min(most, scroll)) / PX) * PX;
    }

    // fields

    void field(Field field, String label, float left, float top, float right, String hint) {
        if (!label.isEmpty()) {
            words(fit(label, right - left), left, top + 7, SOFT);
        }
        float box = label.isEmpty() ? top : top + 18;
        boolean on = this.focus == field;
        this.paint.edge(left, box + GAP, right, box + GAP + TALL, on || over(left, box, right, box + SLOT) ? WHITE : GREY, BLACK);
        line(field, label.isEmpty() ? hint : label, left + 5 * PX, box, right - 5 * PX, box + SLOT, hint);
    }

    /** The text of a field without a box around it. */
    void line(Field field, String name, float left, float top, float right, float bottom, String hint) {
        boolean on = this.focus == field;
        this.places.add(new Place(field, left, top, right, bottom));
        String shown = shown(field);
        float room = right - left;
        float middle = (top + bottom) / 2;
        float at = width(shown.substring(0, field.cursor));
        field.slide = Math.max(0, Math.min(field.slide, at - room / 4));
        if (at - field.slide > room - 2) {
            field.slide = at - room + 2;
        }
        float clipTop = this.clipTop;
        float clipBottom = this.clipBottom;
        this.paint.clip(left - 1, Math.max(clipTop, top), right + 1, Math.min(clipBottom, bottom));
        if (on && field.from() != field.to()) {
            float from = left - field.slide + width(shown.substring(0, field.from()));
            this.paint.box(from, middle - 5 * PX, from + width(shown.substring(field.from(), field.to())), middle + 5 * PX, MARKED);
        }
        if (shown.isEmpty()) {
            words(fit(hint, room), left, middle, FAINT);
        }
        words(shown, left - field.slide, middle, WHITE);
        if (on && blink()) {
            this.paint.post(left - field.slide + at, middle - 5 * PX, middle + 5 * PX, WHITE);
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
                float next = width(shown.substring(from, i + 1));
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
        words(label, left, top + 7, SOFT);
        float box = top + 18;
        boolean on = this.focus == field;
        this.paint.edge(left, box, right, bottom, on || over(left, box, right, bottom) ? WHITE : GREY, BLACK);
        float inX = left + 10;
        float inY = box + 7;
        float outX = right - 14;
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
        field.scroll = held(field.scroll, most);
        float x = width(field.text.substring(start, field.cursor));
        field.slide = on && x > outX - inX - 2 ? x - (outX - inX) + 2 : 0;
        float clipTop = this.clipTop;
        float clipBottom = this.clipBottom;
        this.paint.clip(left + 2, Math.max(clipTop, inY - 4), right - 2, Math.min(clipBottom, outY + 4));
        if (field.text.isEmpty()) {
            String[] hints = hint.split("\n");
            for (int i = 0; i < hints.length; i++) {
                words(hints[i], inX, inY + (i + 0.5f) * ROW, FAINT);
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
                    float begin = inX - field.slide + width(field.text.substring(first, from));
                    this.paint.box(begin, y, begin + width(field.text.substring(from, to)) + (field.to() > last ? 5 : 0), y + ROW, MARKED);
                }
                words(rows[i], inX - field.slide, y + ROW / 2, WHITE);
                if (on && i == row && blink()) {
                    this.paint.post(inX - field.slide + x, y + PX, y + ROW - PX, WHITE);
                }
            }
            first = last + 1;
        }
        if (clipTop > -1e5f) {
            this.paint.clip(-1e4f, clipTop, 1e4f, clipBottom);
        } else {
            this.paint.unclip();
        }
        bar(right - 7 * PX, box + PX, bottom - PX, field.scroll, most);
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
