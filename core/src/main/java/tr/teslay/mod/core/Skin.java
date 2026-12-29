package tr.teslay.mod.core;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** The game's own buttons, read from its files. */
final class Skin {
    static final int PLAIN = 0;
    static final int LIT = 1;
    static final int OFF = 2;
    private static final String[] NOW = {"button", "button_highlighted", "button_disabled"};
    private static final int[] OLD = {66, 86, 46};
    private static final int WIDE = 200;
    private static final int TALL = 20;
    private static final int EDGE = 3;
    private static final Raster[] SHEETS = new Raster[3];
    private static final Map<Integer, Raster> BUTTONS = new HashMap<>();

    private Skin() {}

    /** As wide and tall as wanted, in the game's pixels. */
    static Raster button(int wide, int tall, int state) {
        if (BUTTONS.size() > 400) {
            BUTTONS.clear();
        }
        return BUTTONS.computeIfAbsent((wide << 12 | tall) << 2 | state, key -> {
            Raster sheet = sheet(state);
            Raster made = new Raster(wide, tall);
            for (int y = 0; y < tall; y++) {
                for (int x = 0; x < wide; x++) {
                    made.pixels[y * wide + x] = sheet.pixels[from(y, tall, TALL) * WIDE + from(x, wide, WIDE)];
                }
            }
            return made;
        });
    }

    /** The edges stay as they are, what lies between is repeated. */
    private static int from(int at, int size, int have) {
        if (at < EDGE) {
            return at;
        }
        return size - at <= EDGE ? have - (size - at) : EDGE + (at - EDGE) % (have - 2 * EDGE);
    }

    private static Raster sheet(int state) {
        if (SHEETS[state] == null) {
            SHEETS[state] = read(state);
        }
        return SHEETS[state];
    }

    private static Raster read(int state) {
        try {
            Raster now = Png.read(Type.read("assets/minecraft/textures/gui/sprites/widget/" + NOW[state] + ".png"));
            if (now.wide == WIDE && now.tall == TALL) {
                return now;
            }
        } catch (IOException | RuntimeException older) {
            // up to 1.20.1 all of them are on one picture
        }
        Raster made = new Raster(WIDE, TALL);
        try {
            Raster all = Png.read(Type.read("assets/minecraft/textures/gui/widgets.png"));
            for (int y = 0; y < TALL; y++) {
                System.arraycopy(all.pixels, (OLD[state] + y) * all.wide, made.pixels, y * WIDE, WIDE);
            }
        } catch (IOException | RuntimeException none) {
            int[] fill = {0xFF6F6F6F, 0xFF7E88BF, 0xFF2B2B2B};
            for (int i = 0; i < made.pixels.length; i++) {
                int x = i % WIDE;
                int y = i / WIDE;
                made.pixels[i] = x == 0 || y == 0 || x == WIDE - 1 || y == TALL - 1 ? 0xFF000000 : fill[state];
            }
        }
        return made;
    }
}
