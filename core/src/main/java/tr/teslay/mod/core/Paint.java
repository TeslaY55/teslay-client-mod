package tr.teslay.mod.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws a part of the window at the screen's own resolution. What is drawn is written down first: a frame that looks like the one before
 * it costs nothing. Everything outside of this class counts in units that are {@code scale} pixels big.
 */
final class Paint {
    private interface Step {
        void run(Raster on);
    }

    private List<Step> steps = new ArrayList<>();
    private Raster raster = new Raster(1, 1);
    private long hash;
    private long drawn;
    private float scale = 1;
    private float left;
    private float top;
    private int wide;
    private int tall;
    private int[] clip = new int[4];

    /** The part of the window (in pixels) the next frame covers. */
    void begin(float scale, int left, int top, int wide, int tall) {
        this.scale = scale;
        this.left = left;
        this.top = top;
        this.wide = Math.max(1, wide);
        this.tall = Math.max(1, tall);
        this.steps = new ArrayList<>();
        this.hash = 17;
        unclip();
        mix(Float.floatToIntBits(scale));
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

    void clip(float left, float top, float right, float bottom) {
        this.clip = new int[] {
            Math.max(0, Math.round(x(left))), Math.max(0, Math.round(y(top))),
            Math.min(this.wide, Math.round(x(right))), Math.min(this.tall, Math.round(y(bottom)))
        };
    }

    void unclip() {
        this.clip = new int[] {0, 0, this.wide, this.tall};
    }

    /** Edges are whole pixels; only round corners are smoothed. */
    void box(float left, float top, float right, float bottom, float round, int color) {
        note(1, color, left, top, right, bottom, round);
        int x0 = Math.round(x(left));
        int y0 = Math.round(y(top));
        int x1 = Math.round(x(right));
        int y1 = Math.round(y(bottom));
        float r = Math.min(round * this.scale, Math.min(x1 - x0, y1 - y0) / 2f);
        int[] in = this.clip;
        this.steps.add(on -> {
            for (int y = Math.max(y0, in[1]); y < Math.min(y1, in[3]); y++) {
                float dy = Math.max(0, Math.max(y0 + r - y - 0.5f, y + 0.5f - y1 + r));
                for (int x = Math.max(x0, in[0]); x < Math.min(x1, in[2]); x++) {
                    int cover = 255;
                    if (dy > 0) {
                        float dx = Math.max(0, Math.max(x0 + r - x - 0.5f, x + 0.5f - x1 + r));
                        if (dx > 0) {
                            cover = Math.round(255 * Math.max(0, Math.min(1, r + 0.5f - (float) Math.sqrt(dx * dx + dy * dy))));
                        }
                    }
                    if (cover == 255 && color >>> 24 == 255) {
                        on.pixels[y * on.wide + x] = color;
                    } else if (cover > 0) {
                        on.blend(y * on.wide + x, color, cover);
                    }
                }
            }
        });
    }

    /** A line one pixel (or a little more on big screens) thick. */
    void rule(float left, float top, float right, int color) {
        float thick = Math.max(1, Math.round(this.scale * 0.75f)) / this.scale;
        box(left, top, right, top + thick, 0, color);
    }

    void post(float left, float top, float bottom, int color) {
        float thick = Math.max(1, Math.round(this.scale * 0.75f)) / this.scale;
        box(left, top, left + thick, bottom, 0, color);
    }

    void frame(float left, float top, float right, float bottom, float round, int line, int inside) {
        float thick = Math.max(1, Math.round(this.scale * 0.75f)) / this.scale;
        box(left, top, right, bottom, round, line);
        box(left + thick, top + thick, right - thick, bottom - thick, Math.max(0, round - thick), inside);
    }

    /** Lines through the points (x, y, x, y, ...) with round ends. */
    void stroke(float thick, int color, float... points) {
        note(2, color, points);
        mix(Float.floatToIntBits(thick));
        float half = Math.max(0.5f, thick * this.scale / 2);
        float[] at = new float[points.length];
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (int i = 0; i < points.length; i += 2) {
            at[i] = x(points[i]);
            at[i + 1] = y(points[i + 1]);
            minX = Math.min(minX, at[i]);
            maxX = Math.max(maxX, at[i]);
            minY = Math.min(minY, at[i + 1]);
            maxY = Math.max(maxY, at[i + 1]);
        }
        int[] in = this.clip;
        int x0 = Math.max(in[0], (int) (minX - half - 1));
        int y0 = Math.max(in[1], (int) (minY - half - 1));
        int x1 = Math.min(in[2], (int) (maxX + half + 2));
        int y1 = Math.min(in[3], (int) (maxY + half + 2));
        this.steps.add(on -> {
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    float near = Float.MAX_VALUE;
                    for (int i = 0; i + 3 < at.length; i += 2) {
                        near = Math.min(near, distance(x + 0.5f, y + 0.5f, at[i], at[i + 1], at[i + 2], at[i + 3]));
                    }
                    float cover = half + 0.5f - near;
                    if (cover > 0) {
                        on.blend(y * on.wide + x, color, Math.min(255, Math.round(cover * 255)));
                    }
                }
            }
        });
    }

    private static float distance(float x, float y, float x0, float y0, float x1, float y1) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float whole = dx * dx + dy * dy;
        float t = whole == 0 ? 0 : Math.max(0, Math.min(1, ((x - x0) * dx + (y - y0) * dy) / whole));
        float ax = x - x0 - t * dx;
        float ay = y - y0 - t * dy;
        return (float) Math.sqrt(ax * ax + ay * ay);
    }

    void ring(float x, float y, float radius, float thick, int color) {
        float[] points = new float[34];
        for (int i = 0; i < 17; i++) {
            points[i * 2] = x + radius * (float) Math.cos(i * Math.PI / 8);
            points[i * 2 + 1] = y + radius * (float) Math.sin(i * Math.PI / 8);
        }
        stroke(thick, color, points);
    }

    /** A filled outline. */
    void fill(int color, float... points) {
        note(3, color, points);
        float minX = this.wide;
        float maxX = 0;
        float minY = this.tall;
        float maxY = 0;
        int count = points.length;
        for (int i = 0; i < count; i += 2) {
            float x = x(points[i]);
            float y = y(points[i + 1]);
            minX = Math.min(minX, x);
            maxX = Math.max(maxX, x);
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }
        int x0 = (int) minX - 1;
        int y0 = (int) minY - 1;
        Shape small = new Shape((int) maxX + 2 - x0, (int) maxY + 2 - y0);
        for (int i = 0; i < count; i += 2) {
            small.line(x(points[i]) - x0, y(points[i + 1]) - y0, x(points[(i + 2) % count]) - x0, y(points[(i + 3) % count]) - y0);
        }
        int[] in = this.clip;
        this.steps.add(on -> {
            byte[] cover = small.cover();
            for (int y = Math.max(y0, in[1]); y < Math.min(y0 + small.tall, in[3]); y++) {
                for (int x = Math.max(x0, in[0]); x < Math.min(x0 + small.wide, in[2]); x++) {
                    on.blend(y * on.wide + x, color, cover[(y - y0) * small.wide + x - x0] & 255);
                }
            }
        });
    }

    float width(String text, float size, boolean bold) {
        Type type = bold ? Type.BOLD : Type.PLAIN;
        return type.width(type.clean(text), size * this.scale) / this.scale;
    }

    /** {@code middle}: where the middle of the small letters is. */
    void text(String text, float x, float middle, float size, boolean bold, int color) {
        text(text, x, middle, size, bold, false, color);
    }

    void text(String text, float x, float middle, float size, boolean bold, boolean leans, int color) {
        Type type = bold ? Type.BOLD : Type.PLAIN;
        String clean = type.clean(text);
        note(4, color, x, middle, size);
        mix(clean.hashCode());
        mix((bold ? 1 : 0) + (leans ? 2 : 0));
        int[] in = this.clip;
        float atX = x(x);
        float base = y(middle) + size * this.scale * 0.36f;
        float pixels = size * this.scale;
        this.steps.add(on -> type.draw(on, clean, atX, base, pixels, leans, color, in));
    }

    /** A part of a picture; small pictures (skins) keep their hard pixels. */
    void image(Raster from, float left, float top, float right, float bottom, int sx, int sy, int sw, int sh, int tint) {
        note(5, tint, left, top, right, bottom, sx, sy, sw, sh);
        mix(System.identityHashCode(from));
        int x0 = Math.round(x(left));
        int y0 = Math.round(y(top));
        int x1 = Math.round(x(right));
        int y1 = Math.round(y(bottom));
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
