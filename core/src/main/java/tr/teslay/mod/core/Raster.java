package tr.teslay.mod.core;

/** A picture in memory, straight ARGB. {@code version} tells the game when it has to be uploaded again. */
public final class Raster {
    public final int wide;
    public final int tall;
    public final int[] pixels;
    public int version;

    public Raster(int wide, int tall) {
        this.wide = wide;
        this.tall = tall;
        this.pixels = new int[wide * tall];
    }

    /** {@code color} over the pixel, {@code cover} (0 - 255) of it. */
    void blend(int at, int color, int cover) {
        int alpha = ((color >>> 24) * cover + 127) / 255;
        if (alpha == 0) {
            return;
        }
        int under = this.pixels[at];
        int underAlpha = under >>> 24;
        if (alpha == 255 || underAlpha == 0) {
            this.pixels[at] = alpha << 24 | color & 0xFFFFFF;
            return;
        }
        int rest = underAlpha * (255 - alpha) / 255;
        int whole = alpha + rest;
        int red = ((color >> 16 & 255) * alpha + (under >> 16 & 255) * rest + whole / 2) / whole;
        int green = ((color >> 8 & 255) * alpha + (under >> 8 & 255) * rest + whole / 2) / whole;
        int blue = ((color & 255) * alpha + (under & 255) * rest + whole / 2) / whole;
        this.pixels[at] = whole << 24 | red << 16 | green << 8 | blue;
    }
}
