package tr.teslay.mod.core;

/** The window of the game as the menu needs it: everything is drawn into pictures here, so all versions look the same. */
public interface Canvas {
    /** The window in pixels of the screen. */
    int wide();

    int tall();

    void shade(int color);

    /** Shows the picture pixel by pixel at x, y (in pixels of the screen). {@code name} is the slot it is kept in. */
    void show(String name, Raster picture, int x, int y);
}
