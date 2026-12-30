package tr.teslay.mod.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;

/** A TrueType font of the jar, drawn at any size without the game or the system. */
final class Type {
    /** Small capitals and symbols servers use, which the others do not have. */
    private static final Type SYMBOLS = new Type("symbols.ttf", null);
    static final Type PLAIN = new Type("inter-400.ttf", SYMBOLS);
    static final Type BOLD = new Type("inter-600.ttf", SYMBOLS);
    /** To {@code part} of a glyph: it leans. */
    private static final int LEANS = 4;
    private static final int MOST_GLYPHS = 6000;

    static final class Glyph {
        int left;
        int top;
        int wide;
        int tall;
        byte[] cover;
    }

    private final ByteBuffer data;
    private final Map<String, Integer> tables = new HashMap<>();
    private final Map<Integer, Integer> ids = new HashMap<>();
    private final Map<Long, Glyph> glyphs = new HashMap<>();
    private final Map<String, String> cleaned = new HashMap<>();
    private final float unit;
    private final boolean longPlaces;
    private final int metrics;
    private final Type other;

    private Type(String file, Type other) {
        this.other = other;
        this.data = ByteBuffer.wrap(read("assets/teslay/" + file));
        int count = this.data.getShort(4);
        for (int i = 0; i < count; i++) {
            int at = 12 + i * 16;
            byte[] tag = {this.data.get(at), this.data.get(at + 1), this.data.get(at + 2), this.data.get(at + 3)};
            this.tables.put(new String(tag, java.nio.charset.StandardCharsets.ISO_8859_1), this.data.getInt(at + 8));
        }
        int head = this.tables.get("head");
        this.unit = this.data.getShort(head + 18) & 0xFFFF;
        this.longPlaces = this.data.getShort(head + 50) == 1;
        this.metrics = this.data.getShort(this.tables.get("hhea") + 34) & 0xFFFF;
        letters();
    }

    static byte[] read(String path) {
        try (InputStream in = Type.class.getClassLoader().getResourceAsStream(path)) {
            return in == null ? new byte[0] : bytes(in, 1 << 22);
        } catch (IOException error) {
            return new byte[0];
        }
    }

    static byte[] bytes(InputStream in, int most) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] piece = new byte[8192];
        for (int size = in.read(piece); size >= 0; size = in.read(piece)) {
            out.write(piece, 0, size);
            if (out.size() > most) {
                throw new IOException("too big");
            }
        }
        return out.toByteArray();
    }

    private void letters() {
        int cmap = this.tables.get("cmap");
        int count = this.data.getShort(cmap + 2);
        for (int i = 0; i < count; i++) {
            int at = cmap + this.data.getInt(cmap + 4 + i * 8 + 4);
            if (this.data.getShort(at) == 12) {
                int groups = this.data.getInt(at + 12);
                for (int g = 0; g < groups; g++) {
                    int from = this.data.getInt(at + 16 + g * 12);
                    int to = this.data.getInt(at + 20 + g * 12);
                    int id = this.data.getInt(at + 24 + g * 12);
                    for (int letter = from; letter <= to; letter++) {
                        this.ids.put(letter, id + letter - from);
                    }
                }
                return;
            }
        }
    }

    private Type of(int letter) {
        return this.ids.containsKey(letter) ? this : this.other != null && this.other.ids.containsKey(letter) ? this.other : null;
    }

    /** What can be written of a text; fancy letters (𝐀, Ａ) become plain ones. */
    String clean(String text) {
        String known = this.cleaned.get(text);
        if (known != null) {
            return known;
        }
        StringBuilder out = new StringBuilder();
        String whole = Normalizer.normalize(text, Normalizer.Form.NFC);
        for (int i = 0; i < whole.length(); ) {
            int letter = whole.codePointAt(i);
            i += Character.charCount(letter);
            if (letter == '§') {
                i++;
                continue;
            }
            if (of(letter) != null) {
                out.appendCodePoint(letter);
                continue;
            }
            String plain = Normalizer.normalize(new String(Character.toChars(letter)), Normalizer.Form.NFKC);
            if (plain.codePoints().allMatch(part -> of(part) != null)) {
                out.append(plain);
            } else if (out.length() > 0 && out.charAt(out.length() - 1) != ' ') {
                out.append(' ');
            }
        }
        if (this.cleaned.size() > 2000) {
            this.cleaned.clear();
        }
        this.cleaned.put(text, out.toString());
        return out.toString();
    }

    private float advance(int id, float size) {
        int at = this.tables.get("hmtx") + Math.min(id, this.metrics - 1) * 4;
        return (this.data.getShort(at) & 0xFFFF) * size / this.unit;
    }

    float width(String text, float size) {
        float wide = 0;
        for (int i = 0; i < text.length(); ) {
            int letter = text.codePointAt(i);
            i += Character.charCount(letter);
            Type type = of(letter);
            wide += type == null ? 0 : type.advance(type.ids.get(letter), size);
        }
        return wide;
    }

    void draw(Raster on, String text, float x, float base, float size, boolean leans, int color, int[] clip) {
        int row = Math.round(base);
        for (int i = 0; i < text.length(); ) {
            int letter = text.codePointAt(i);
            i += Character.charCount(letter);
            Type type = of(letter);
            if (type == null) {
                continue;
            }
            int id = type.ids.get(letter);
            int whole = (int) Math.floor(x);
            int part = (int) ((x - whole) * 4);
            stamp(on, type.glyph(id, size, leans ? part | LEANS : part), whole, row, color, clip);
            x += type.advance(id, size);
        }
    }

    private static void stamp(Raster on, Glyph glyph, int x, int row, int color, int[] clip) {
        int left = x + glyph.left;
        int top = row + glyph.top;
        for (int y = Math.max(0, clip[1] - top); y < glyph.tall && top + y < clip[3]; y++) {
            for (int at = Math.max(0, clip[0] - left); at < glyph.wide && left + at < clip[2]; at++) {
                int cover = glyph.cover[y * glyph.wide + at] & 255;
                if (cover > 0) {
                    on.blend((top + y) * on.wide + left + at, color, cover);
                }
            }
        }
    }

    private Glyph glyph(int id, float size, int part) {
        long key = (long) id << 32 | (long) Math.round(size * 16) << 4 | part;
        Glyph known = this.glyphs.get(key);
        if (known != null) {
            return known;
        }
        if (this.glyphs.size() > MOST_GLYPHS) {
            this.glyphs.clear();
        }
        Glyph made = new Glyph();
        int place = place(id);
        if (place(id + 1) > place) {
            float scale = size / this.unit;
            int at = this.tables.get("glyf") + place;
            float shift = (part & 3) / 4f;
            float lean = (part & LEANS) == 0 ? 0 : 0.2f * scale;
            made.left = (int) Math.floor(this.data.getShort(at + 2) * scale + Math.min(0, this.data.getShort(at + 4) * lean) + shift) - 1;
            made.top = (int) Math.floor(-this.data.getShort(at + 8) * scale) - 1;
            made.wide = (int) Math.ceil(this.data.getShort(at + 6) * scale + Math.max(0, this.data.getShort(at + 8) * lean) + shift) + 2 - made.left;
            made.tall = (int) Math.ceil(-this.data.getShort(at + 4) * scale) + 2 - made.top;
            Shape shape = new Shape(made.wide, made.tall);
            outline(shape, id, new float[] {scale, 0, lean, scale, shift - made.left, -made.top}, 0);
            made.cover = shape.cover();
        }
        this.glyphs.put(key, made);
        return made;
    }

    private int place(int id) {
        int loca = this.tables.get("loca");
        return this.longPlaces ? this.data.getInt(loca + id * 4) : (this.data.getShort(loca + id * 2) & 0xFFFF) * 2;
    }

    /** {@code m}: font units to pixels, y down. */
    private void outline(Shape shape, int id, float[] m, int depth) {
        int place = place(id);
        if (place(id + 1) == place || depth > 5) {
            return;
        }
        int at = this.tables.get("glyf") + place;
        int contours = this.data.getShort(at);
        at += 10;
        if (contours < 0) {
            parts(shape, at, m, depth);
            return;
        }
        int[] ends = new int[contours];
        for (int i = 0; i < contours; i++, at += 2) {
            ends[i] = this.data.getShort(at) & 0xFFFF;
        }
        at += 2 + (this.data.getShort(at) & 0xFFFF);
        int count = contours == 0 ? 0 : ends[contours - 1] + 1;
        int[] flags = new int[count];
        for (int i = 0; i < count; ) {
            int flag = this.data.get(at++) & 255;
            int again = (flag & 8) != 0 ? this.data.get(at++) & 255 : 0;
            for (int n = 0; n <= again && i < count; n++) {
                flags[i++] = flag;
            }
        }
        int[][] points = new int[2][count];
        for (int axis = 0; axis < 2; axis++) {
            int small = axis == 0 ? 2 : 4;
            int same = axis == 0 ? 16 : 32;
            int value = 0;
            for (int i = 0; i < count; i++) {
                if ((flags[i] & small) != 0) {
                    int by = this.data.get(at++) & 255;
                    value += (flags[i] & same) != 0 ? by : -by;
                } else if ((flags[i] & same) == 0) {
                    value += this.data.getShort(at);
                    at += 2;
                }
                points[axis][i] = value;
            }
        }
        int first = 0;
        for (int end : ends) {
            contour(shape, flags, points, first, end, m);
            first = end + 1;
        }
    }

    private static void contour(Shape shape, int[] flags, int[][] points, int first, int last, float[] m) {
        int count = last - first + 1;
        if (count < 2) {
            return;
        }
        float[] xs = new float[count];
        float[] ys = new float[count];
        boolean[] on = new boolean[count];
        for (int i = 0; i < count; i++) {
            float x = points[0][first + i];
            float y = points[1][first + i];
            xs[i] = x * m[0] + y * m[2] + m[4];
            ys[i] = m[5] - (x * m[1] + y * m[3]);
            on[i] = (flags[first + i] & 1) != 0;
        }
        float startX = on[0] ? xs[0] : on[count - 1] ? xs[count - 1] : (xs[0] + xs[count - 1]) / 2;
        float startY = on[0] ? ys[0] : on[count - 1] ? ys[count - 1] : (ys[0] + ys[count - 1]) / 2;
        float x = startX;
        float y = startY;
        for (int i = on[0] ? 1 : 0; i < count; i++) {
            if (on[i]) {
                shape.line(x, y, xs[i], ys[i]);
                x = xs[i];
                y = ys[i];
                continue;
            }
            int next = (i + 1) % count;
            boolean end = i + 1 == count;
            float toX = end ? startX : on[next] ? xs[next] : (xs[i] + xs[next]) / 2;
            float toY = end ? startY : on[next] ? ys[next] : (ys[i] + ys[next]) / 2;
            shape.curve(x, y, xs[i], ys[i], toX, toY);
            x = toX;
            y = toY;
            if (!end && on[next]) {
                i++;
            }
        }
        shape.line(x, y, startX, startY);
    }

    private void parts(Shape shape, int from, float[] m, int depth) {
        int at = from;
        int flags;
        do {
            flags = this.data.getShort(at) & 0xFFFF;
            int id = this.data.getShort(at + 2) & 0xFFFF;
            at += 4;
            boolean words = (flags & 1) != 0;
            float dx = words ? this.data.getShort(at) : this.data.get(at);
            float dy = words ? this.data.getShort(at + 2) : this.data.get(at + 1);
            at += words ? 4 : 2;
            float a = 1;
            float b = 0;
            float c = 0;
            float d = 1;
            if ((flags & 8) != 0) {
                a = d = this.data.getShort(at) / 16384f;
                at += 2;
            } else if ((flags & 64) != 0) {
                a = this.data.getShort(at) / 16384f;
                d = this.data.getShort(at + 2) / 16384f;
                at += 4;
            } else if ((flags & 128) != 0) {
                a = this.data.getShort(at) / 16384f;
                b = this.data.getShort(at + 2) / 16384f;
                c = this.data.getShort(at + 4) / 16384f;
                d = this.data.getShort(at + 6) / 16384f;
                at += 8;
            }
            outline(shape, id, new float[] {
                a * m[0] + b * m[2], a * m[1] + b * m[3], c * m[0] + d * m[2], c * m[1] + d * m[3],
                dx * m[0] + dy * m[2] + m[4], m[5] - (dx * m[1] + dy * m[3])
            }, depth + 1);
        } while ((flags & 32) != 0);
    }
}
