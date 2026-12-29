package tr.teslay.mod.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws a part of the window in the big square pixels of the game's menus. What is drawn is written down first: a frame that looks like the
 * one before it costs nothing. Everything outside of this class counts in units; one of the game's pixels is {@link #PX} of them.
 */
final class Paint {
    static final float PX = 1.25f;
    private static final int INK = 0xFF000000;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int BRIGHT = 0xFFFFFFFF;
    private static final int SHADE = 0xFF555555;
    private static final int HOLE = 0xFF373737;

    private interface Step {
        void run(Raster on);
    }

    private List<Step> steps = new ArrayList<>();
    private Raster raster = new Raster(1, 1);
    private long hash;
    private long drawn;
    /** How many pixels of the screen one of the game's is. */
    private int pixel = 1;
    private float scale = 1;
    private float left;
    private float top;
    private int wide;
    private int tall;
    private int[] clip = new int[4];

    /** The part of the window (in pixels) the next frame covers. */
    void begin(int pixel, int left, int top, int wide, int tall) {
        this.pixel = pixel;
        this.scale = pixel / PX;
        this.left = left;
        this.top = top;
        this.wide = Math.max(1, wide);
        this.tall = Math.max(1, tall);
        this.steps = new ArrayList<>();
        this.hash = 17;
        unclip();
        mix(pixel);
        mix(wide);
        mix(tall);
    }

    Raster end() {
        if (this.raster.wide != this.wide || this.raster.tall != this.tall) {
            this.raster = new Raster(this.wide, this.tall);
            this.drawn = 0;
        }
        if (this.hash != this.drawn) {
            java.util.Arrays.fill(this.raster.pixels, 0);
            for (Step step : this.steps) {
                step.run(this.raster);
            }
            this.raster.version++;
            this.drawn = this.hash;
        }
        this.steps = new ArrayList<>();
        return this.raster;
    }

    private void mix(int value) {
        this.hash = (this.hash ^ value) * 0x100000001B3L;
        this.hash ^= this.hash >>> 29;
    }

    private void note(int kind, int color, float... values) {
        mix(kind);
        mix(color);
        for (float value : values) {
            mix(Float.floatToIntBits(value));
        }
        for (int edge : this.clip) {
            mix(edge);
        }
    }

    private float x(float x) {
        return x * this.scale - this.left;
    }

    private float y(float y) {
        return y * this.scale - this.top;
    }

    private int snap(float at) {
        return Math.round(at / this.pixel) * this.pixel;
    }

    void clip(float left, float top, float right, float bottom) {
        this.clip = new int[] {
            Math.max(0, snap(x(left))), Math.max(0, snap(y(top))),
            Math.min(this.wide, snap(x(right))), Math.min(this.tall, snap(y(bottom)))
        };
    }

    void unclip() {
        this.clip = new int[] {0, 0, this.wide, this.tall};
    }

    void box(float left, float top, float right, float bottom, int color) {
        note(1, color, left, top, right, bottom);
        int x0 = Math.max(snap(x(left)), this.clip[0]);
        int y0 = Math.max(snap(y(top)), this.clip[1]);
        int x1 = Math.min(snap(x(right)), this.clip[2]);
        int y1 = Math.min(snap(y(bottom)), this.clip[3]);
        this.steps.add(on -> {
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    on.blend(y * on.wide + x, color, 255);
                }
            }
        });
    }

    void rule(float left, float top, float right, int color) {
        box(left, top, right, top + PX, color);
    }

    void post(float left, float top, float bottom, int color) {
        box(left, top, left + PX, bottom, color);
    }

    /** A groove in the panel. */
    void groove(float left, float top, float right) {
        rule(left, top, right, 0xFF8B8B8B);
        rule(left, top + PX, right, BRIGHT);
    }

    /** The light panel of the game's chests and crafting tables. */
    void panel(float left, float top, float right, float bottom) {
        float two = 2 * PX;
        float three = 3 * PX;
        box(left + two, top, right - two, bottom, INK);
        box(left, top + two, right, bottom - two, INK);
        box(left + PX, top + PX, right - PX, bottom - PX, INK);
        box(left + two, top + PX, right - two, bottom - PX, PANEL);
        box(left + PX, top + two, right - PX, bottom - two, PANEL);
        box(left + two, top + PX, right - three, top + three, BRIGHT);
        box(left + PX, top + two, left + three, bottom - three, BRIGHT);
        box(left + three, top + three, left + three + PX, top + three + PX, BRIGHT);
        box(left + three, bottom - three, right - two, bottom - PX, SHADE);
        box(right - three, top + three, right - PX, bottom - two, SHADE);
        box(right - three - PX, bottom - three - PX, right - three, bottom - three, SHADE);
    }

    /** Pressed into the panel as the places for items are. */
    void hole(float left, float top, float right, float bottom, int inside) {
        box(left, top, right - PX, bottom - PX, HOLE);
        box(left + PX, top + PX, right, bottom, BRIGHT);
        box(left + PX, top + PX, right - PX, bottom - PX, inside);
    }

    void edge(float left, float top, float right, float bottom, int line, int inside) {
        box(left, top, right, bottom, line);
        box(left + PX, top + PX, right - PX, bottom - PX, inside);
    }

    /** What the game shows beside the mouse over an item. */
    void tip(float left, float top, float right, float bottom) {
        int back = 0xFF160A1C;
        box(left + PX, top, right - PX, bottom, back);
        box(left, top + PX, right, bottom - PX, back);
        float two = 2 * PX;
        edge(left + PX, top + PX, right - PX, bottom - PX, 0xFF3B1470, back);
        box(left + PX, top + PX, right - PX, top + two, 0xFF4B12A8);
    }

    void button(float left, float top, float right, float bottom, int state) {
        int x0 = snap(x(left));
        int y0 = snap(y(top));
        int wide = Math.max(8, (snap(x(right)) - x0) / this.pixel);
        int tall = Math.max(8, (snap(y(bottom)) - y0) / this.pixel);
        Raster button = Skin.button(wide, tall, state);
        note(6, state, left, top, right, bottom);
        put(button, x0, y0, x0 + wide * this.pixel, y0 + tall * this.pixel, 0, 0, wide, tall, -1);
    }

    /** A small picture out of "#", its middle at x, y. */
    void icon(String[] rows, float x, float y, int color) {
        note(3, color, x, y);
        mix(java.util.Arrays.hashCode(rows));
        int side = this.pixel;
        int left = snap(x(x) - rows[0].length() * side / 2f);
        int top = snap(y(y) - rows.length * side / 2f);
        int[] in = this.clip;
        this.steps.add(on -> {
            for (int py = Math.max(top, in[1]); py < Math.min(top + rows.length * side, in[3]); py++) {
                String row = rows[(py - top) / side];
                for (int px = Math.max(left, in[0]); px < Math.min(left + row.length() * side, in[2]); px++) {
                    if (row.charAt((px - left) / side) == '#') {
                        on.blend(py * on.wide + px, color, 255);
                    }
                }
            }
        });
    }

    float width(String text, boolean bold) {
        Letters letters = Letters.game();
        return letters.width(letters.clean(text), bold) * PX;
    }

    /** {@code middle}: where the middle of the capital letters is; {@code times}: how big. */
    void text(String text, float x, float middle, int times, boolean bold, boolean leans, int color) {
        Letters letters = Letters.game();
        String clean = letters.clean(text);
        note(4, color, x, middle, times);
        mix(clean.hashCode());
        mix((bold ? 1 : 0) + (leans ? 2 : 0));
        int[] in = this.clip;
        int side = this.pixel * times;
        int left = snap(x(x));
        int base = snap(y(middle) + 3.5f * side);
        this.steps.add(on -> letters.draw(on, clean, left, base, side, bold, leans, color, in));
    }

    /** A part of a picture; small pictures (skins) keep their hard pixels. */
    void image(Raster from, float left, float top, float right, float bottom, int sx, int sy, int sw, int sh, int tint) {
        note(5, tint, left, top, right, bottom, sx, sy, sw, sh);
        mix(System.identityHashCode(from));
        put(from, snap(x(left)), snap(y(top)), snap(x(right)), snap(y(bottom)), sx, sy, sw, sh, tint);
    }

    private void put(Raster from, int x0, int y0, int x1, int y1, int sx, int sy, int sw, int sh, int tint) {
        int[] in = this.clip;
        this.steps.add(on -> {
            float stepX = (float) sw / Math.max(1, x1 - x0);
            float stepY = (float) sh / Math.max(1, y1 - y0);
            for (int y = Math.max(y0, in[1]); y < Math.min(y1, in[3]); y++) {
                for (int x = Math.max(x0, in[0]); x < Math.min(x1, in[2]); x++) {
                    int color = average(from, sx + (x - x0) * stepX, sy + (y - y0) * stepY, stepX, stepY);
                    if (tint != -1) {
                        color = color & 0xFF000000 | ((color >> 16 & 255) * (tint >> 16 & 255) / 255) << 16 | ((color >> 8 & 255) * (tint >> 8 & 255) / 255) << 8 | (color & 255) * (tint & 255) / 255;
                    }
                    on.blend(y * on.wide + x, color, tint >>> 24);
                }
            }
        });
    }

    private static int average(Raster from, float x, float y, float wide, float tall) {
        int x0 = Math.min(from.wide - 1, (int) (wide <= 1 ? x + wide / 2 : x));
        int y0 = Math.min(from.tall - 1, (int) (tall <= 1 ? y + tall / 2 : y));
        if (wide <= 1 && tall <= 1) {
            return from.pixels[y0 * from.wide + x0];
        }
        int x1 = Math.max(x0 + 1, Math.min(from.wide, Math.round(x + wide)));
        int y1 = Math.max(y0 + 1, Math.min(from.tall, Math.round(y + tall)));
        int alpha = 0;
        int red = 0;
        int green = 0;
        int blue = 0;
        for (int row = y0; row < y1; row++) {
            for (int at = x0; at < x1; at++) {
                int color = from.pixels[row * from.wide + at];
                int a = color >>> 24;
                alpha += a;
                red += (color >> 16 & 255) * a;
                green += (color >> 8 & 255) * a;
                blue += (color & 255) * a;
            }
        }
        int count = (x1 - x0) * (y1 - y0);
        return alpha == 0 ? 0 : (alpha / count) << 24 | (red / alpha) << 16 | (green / alpha) << 8 | blue / alpha;
    }
}
