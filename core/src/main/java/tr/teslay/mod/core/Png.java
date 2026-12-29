package tr.teslay.mod.core;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/** Reads the PNG files the menu shows: the logo, skins and the game's hearts. */
final class Png {
    private static final int MOST_SIDE = 1024;

    private Png() {}

    static Raster read(byte[] file) throws IOException {
        try {
            return decode(file);
        } catch (RuntimeException | DataFormatException error) {
            throw new IOException("bad picture", error);
        }
    }

    private static Raster decode(byte[] file) throws IOException, DataFormatException {
        ByteBuffer in = ByteBuffer.wrap(file);
        if (in.getLong() != 0x89504E470D0A1A0AL) {
            throw new IOException("not a PNG");
        }
        ByteArrayOutputStream packed = new ByteArrayOutputStream();
        byte[] colors = {};
        byte[] clear = {};
        int wide = 0;
        int tall = 0;
        int bits = 0;
        int kind = 0;
        while (in.remaining() >= 12) {
            int size = in.getInt();
            int name = in.getInt();
            byte[] body = new byte[size < 0 || size > in.remaining() ? 0 : size];
            in.get(body);
            in.getInt();
            if (name == 0x49484452) {
                ByteBuffer head = ByteBuffer.wrap(body);
                wide = head.getInt();
                tall = head.getInt();
                bits = head.get();
                kind = head.get();
                if (wide < 1 || tall < 1 || wide > MOST_SIDE || tall > MOST_SIDE || bits > 8 || body[12] != 0) {
                    throw new IOException("unknown kind of PNG");
                }
            } else if (name == 0x504C5445) {
                colors = body;
            } else if (name == 0x74524E53) {
                clear = body;
            } else if (name == 0x49444154) {
                packed.write(body, 0, body.length);
            } else if (name == 0x49454E44) {
                break;
            }
        }
        int channels = kind == 2 ? 3 : kind == 4 ? 2 : kind == 6 ? 4 : 1;
        int row = (wide * channels * bits + 7) / 8;
        int step = Math.max(1, channels * bits / 8);
        byte[] raw = new byte[(row + 1) * tall];
        Inflater inflater = new Inflater();
        inflater.setInput(packed.toByteArray());
        int done = 0;
        while (done < raw.length && !inflater.finished()) {
            int more = inflater.inflate(raw, done, raw.length - done);
            if (more == 0) {
                break;
            }
            done += more;
        }
        inflater.end();
        byte[] line = new byte[row];
        byte[] above = new byte[row];
        Raster out = new Raster(wide, tall);
        for (int y = 0; y < tall; y++) {
            int start = y * (row + 1);
            for (int i = 0; i < row; i++) {
                int left = i >= step ? line[i - step] & 255 : 0;
                int up = above[i] & 255;
                int corner = i >= step ? above[i - step] & 255 : 0;
                int guess;
                switch (raw[start]) {
                    case 1: guess = left; break;
                    case 2: guess = up; break;
                    case 3: guess = (left + up) / 2; break;
                    case 4: guess = paeth(left, up, corner); break;
                    default: guess = 0;
                }
                line[i] = (byte) (raw[start + 1 + i] + guess);
            }
            for (int x = 0; x < wide; x++) {
                out.pixels[y * wide + x] = pixel(line, x, kind, bits, colors, clear);
            }
            byte[] swap = above;
            above = line;
            line = swap;
        }
        return out;
    }

    private static int paeth(int left, int up, int corner) {
        int guess = left + up - corner;
        int a = Math.abs(guess - left);
        int b = Math.abs(guess - up);
        int c = Math.abs(guess - corner);
        return a <= b && a <= c ? left : b <= c ? up : corner;
    }

    private static int pixel(byte[] line, int x, int kind, int bits, byte[] colors, byte[] clear) {
        if (kind == 6) {
            return (line[x * 4 + 3] & 255) << 24 | (line[x * 4] & 255) << 16 | (line[x * 4 + 1] & 255) << 8 | line[x * 4 + 2] & 255;
        }
        if (kind == 2) {
            return 0xFF000000 | (line[x * 3] & 255) << 16 | (line[x * 3 + 1] & 255) << 8 | line[x * 3 + 2] & 255;
        }
        if (kind == 4) {
            return (line[x * 2 + 1] & 255) << 24 | (line[x * 2] & 255) * 0x10101;
        }
        int value = (line[x * bits / 8] & 255) >> 8 - bits - x * bits % 8 & (1 << bits) - 1;
        if (kind == 0) {
            return 0xFF000000 | value * 255 / ((1 << bits) - 1) * 0x10101;
        }
        int alpha = value < clear.length ? clear[value] & 255 : 255;
        return alpha << 24 | (colors[value * 3] & 255) << 16 | (colors[value * 3 + 1] & 255) << 8 | colors[value * 3 + 2] & 255;
    }
}
