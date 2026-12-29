package tr.teslay.mod.core;

/** The keys the menu knows; every Minecraft version maps its own codes to them. */
public enum Key {
    ESCAPE, ENTER, TAB, BACKSPACE, DELETE, LEFT, RIGHT, UP, DOWN, HOME, END, COPY, CUT, PASTE, SELECT_ALL;

    private static final int[] SDL = {41, 40, 43, 42, 76, 80, 79, 82, 81, 74, 77, 6, 27, 25, 4};
    private static final int[] GLFW = {256, 257, 258, 259, 261, 263, 262, 265, 264, 268, 269, 67, 88, 86, 65};
    private static final int[] LWJGL2 = {1, 28, 15, 14, 211, 203, 205, 200, 208, 199, 207, 46, 45, 47, 30};

    /** For Minecraft 26.3 and newer. */
    public static Key sdl(int code, boolean control) {
        return of(SDL, code == 88 ? 40 : code, control);
    }

    /** For Minecraft 1.13 - 26.2. */
    public static Key glfw(int code, boolean control) {
        return of(GLFW, code == 335 ? 257 : code, control);
    }

    /** For Minecraft 1.12 and older. */
    public static Key lwjgl2(int code, boolean control) {
        return of(LWJGL2, code == 156 ? 28 : code, control);
    }

    private static Key of(int[] codes, int code, boolean control) {
        for (int i = 0; i < codes.length; i++) {
            if (codes[i] == code) {
                Key key = values()[i];
                return key.ordinal() < COPY.ordinal() || control ? key : null;
            }
        }
        return null;
    }
}
