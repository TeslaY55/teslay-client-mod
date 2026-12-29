package tr.teslay.mod.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;

/** The letters of the game itself, read from its own files; what it does not have comes from the fonts of the jar. Counts in the game's pixels. */
final class Letters {
    private static final String OLD = "ÀÁÂÈÊËÍÓÔÕÚßãõğİıŒœŞşŴŵžȇ\0\0\0\0\0\0\0 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\0"
        + "ÇüéâäàåçêëèïîìÄÅÉæÆôöòûùÿÖÜø£Ø×ƒáíóúñÑªº¿®¬½¼¡«»░▒▓│┤╡╢╖╕╣║╗╝╜╛┐└┴┬├─┼╞╟╚╔╩╦╠═╬╧╨╤╥╙╘╒╓╫╪┘┌█▄▌▐▀αβΓπΣσμτΦΘΩδ∞∅∈∩≡±≥≤⌠⌡÷≈°∙·√ⁿ²■\0";
    private static final float OTHER_SIZE = 9.5f;
    private static Letters game;

    private static final class Glyph {
        Raster from;
        int x;
        int y;
        int wide;
        int tall;
        /** How big a pixel of the picture is. */
        float unit;
        float ascent;
        float advance;
    }

    private final Map<Integer, Glyph> glyphs = new HashMap<>();
    private final Map<Integer, Raster> pages = new HashMap<>();
    private final Map<String, String> cleaned = new HashMap<>();

    static Letters game() {
        if (game == null) {
            game = new Letters();
            game.load();
        }
        return game;
    }

    private void load() {
        for (String file : new String[] {"include/default", "default"}) {
            byte[] bytes = Type.read("assets/minecraft/font/" + file + ".json");
            if (bytes.length == 0) {
                continue;
            }
            try {
                @SuppressWarnings("deprecation")
                JsonObject font = new JsonParser().parse(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
                for (JsonElement one : font.getAsJsonArray("providers")) {
                    JsonObject part = one.getAsJsonObject();
                    if ("bitmap".equals(Bot.text(part, "type"))) {
                        JsonArray rows = part.getAsJsonArray("chars");
                        String[] chars = new String[rows.size()];
                        for (int i = 0; i < chars.length; i++) {
                            chars[i] = rows.get(i).getAsString();
                        }
                        String name = Bot.text(part, "file");
                        sheet(name.substring(name.indexOf(':') + 1), chars, part.has("height") ? part.get("height").getAsInt() : 8, part.get("ascent").getAsInt());
                    }
                }
            } catch (IOException | RuntimeException strange) {
                continue;
            }
            if (!this.glyphs.isEmpty()) {
                return;
            }
        }
        String[] rows = new String[16];
        for (int i = 0; i < 16; i++) {
            rows[i] = OLD.substring(i * 16, i * 16 + 16);
        }
        try {
            sheet("font/ascii.png", rows, 8, 7);
        } catch (IOException | RuntimeException none) {
            this.glyphs.clear();
        }
    }

    private void sheet(String file, String[] rows, int height, int ascent) throws IOException {
        Raster image = Png.read(Type.read("assets/minecraft/textures/" + file));
        int tall = image.tall / rows.length;
        for (int row = 0; row < rows.length; row++) {
            int count = rows[row].codePointCount(0, rows[row].length());
            int wide = image.wide / count;
            int at = 0;
            for (int column = 0; column < count; column++) {
                int letter = rows[row].codePointAt(at);
                at += Character.charCount(letter);
                if (letter != 0 && letter != ' ' && !this.glyphs.containsKey(letter)) {
                    Glyph made = cut(image, column * wide, row * tall, wide, tall, (float) height / tall, ascent, false);
                    if (made != null) {
                        this.glyphs.put(letter, made);
                    }
                }
            }
        }
    }

    private static Glyph cut(Raster image, int x, int y, int wide, int tall, float unit, int ascent, boolean tight) {
        int first = wide;
        int last = -1;
        for (int row = 0; row < tall; row++) {
            for (int column = 0; column < wide; column++) {
                if (image.pixels[(y + row) * image.wide + x + column] >>> 24 != 0) {
                    first = Math.min(first, column);
                    last = Math.max(last, column);
                }
            }
        }
        if (last < 0) {
            return null;
        }
        Glyph made = new Glyph();
        made.from = image;
        made.x = tight ? x + first : x;
        made.y = y;
        made.wide = tight ? last + 1 - first : last + 1;
        made.tall = tall;
        made.unit = unit;
        made.ascent = ascent;
        made.advance = (int) (0.5f + made.wide * unit) + 1;
        return made;
    }

    /** Up to 1.19 the game has thinner letters for everything else. */
    private Glyph glyph(int letter) {
        if (this.glyphs.containsKey(letter)) {
            return this.glyphs.get(letter);
        }
        Glyph made = null;
        if (letter > 32 && letter < 0x10000 && !this.glyphs.isEmpty()) {
            Raster page = this.pages.computeIfAbsent(letter >> 8, number -> {
                try {
                    return Png.read(Type.read(String.format("assets/minecraft/textures/font/unicode_page_%02x.png", number)));
                } catch (IOException | RuntimeException none) {
                    return new Raster(1, 1);
                }
            });
            if (page.wide == 256 && page.tall == 256) {
                made = cut(page, (letter & 15) * 16, (letter >> 4 & 15) * 16, 16, 16, 0.5f, 7, true);
            }
        }
        this.glyphs.put(letter, made);
        return made;
    }

    private boolean writes(int letter) {
        return letter == ' ' || glyph(letter) != null || Type.PLAIN.has(letter);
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
            if (writes(letter)) {
                out.appendCodePoint(letter);
                continue;
            }
            String plain = Normalizer.normalize(new String(Character.toChars(letter)), Normalizer.Form.NFKC);
            if (plain.codePoints().allMatch(this::writes)) {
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

    private float advance(int letter, boolean bold) {
        if (letter == ' ') {
            return bold ? 5 : 4;
        }
        Glyph glyph = glyph(letter);
        if (glyph == null) {
            return (float) Math.ceil(Type.PLAIN.width(new String(Character.toChars(letter)), OTHER_SIZE));
        }
        return glyph.advance + (bold ? glyph.unit < 1 ? 0.5f : 1 : 0);
    }

    float width(String clean, boolean bold) {
        float wide = 0;
        for (int i = 0; i < clean.length(); ) {
            int letter = clean.codePointAt(i);
            i += Character.charCount(letter);
            wide += advance(letter, bold);
        }
        return wide;
    }

    /** {@code pixel}: how many pixels of the screen one of the game is; {@code base}: the row under the letters. */
    void draw(Raster on, String clean, int x, int base, int pixel, boolean bold, boolean leans, int color, int[] clip) {
        if (light(color)) {
            row(on, clean, x + pixel, base + pixel, pixel, bold, leans, color & 0xFF000000 | (color & 0xFCFCFC) >> 2, clip);
        }
        row(on, clean, x, base, pixel, bold, leans, color, clip);
    }

    /** Light words have a shadow as in the game's menus, dark ones stand on a light panel and have none. */
    private static boolean light(int color) {
        return Math.max(color >> 16 & 255, Math.max(color >> 8 & 255, color & 255)) > 0x9F;
    }

    private void row(Raster on, String clean, int from, int base, int pixel, boolean bold, boolean leans, int color, int[] clip) {
        float x = from;
        for (int i = 0; i < clean.length(); ) {
            int letter = clean.codePointAt(i);
            i += Character.charCount(letter);
            Glyph glyph = letter == ' ' ? null : glyph(letter);
            if (glyph != null) {
                stamp(on, glyph, Math.round(x), base, pixel, leans, color, clip);
                if (bold) {
                    stamp(on, glyph, Math.round(x + (glyph.unit < 1 ? 0.5f : 1) * pixel), base, pixel, leans, color, clip);
                }
            } else if (letter != ' ') {
                Type.PLAIN.draw(on, new String(Character.toChars(letter)), x, base, OTHER_SIZE * pixel, leans, color, clip);
            }
            x += advance(letter, bold) * pixel;
        }
    }

    private static void stamp(Raster on, Glyph glyph, int x, int base, int pixel, boolean leans, int color, int[] clip) {
        float side = glyph.unit * pixel;
        int top = Math.round(base - glyph.ascent * pixel);
        int wide = Math.max(1, Math.round(glyph.wide * side));
        int tall = Math.max(1, Math.round(glyph.tall * side));
        for (int y = Math.max(0, clip[1] - top); y < tall && top + y < clip[3]; y++) {
            int row = Math.min(glyph.tall - 1, (int) ((y + 0.5f) / side));
            int left = x + (leans ? Math.round((base - top - y) / 4f / pixel) * pixel : 0);
            for (int at = Math.max(0, clip[0] - left); at < wide && left + at < clip[2]; at++) {
                int column = Math.min(glyph.wide - 1, (int) ((at + 0.5f) / side));
                int cover = glyph.from.pixels[(glyph.y + row) * glyph.from.wide + glyph.x + column] >>> 24;
                if (cover > 0) {
                    on.blend((top + y) * on.wide + left + at, color, cover);
                }
            }
        }
    }
}
