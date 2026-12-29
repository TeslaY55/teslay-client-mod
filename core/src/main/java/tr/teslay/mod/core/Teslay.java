package tr.teslay.mod.core;

/** The one instance the parts of a Minecraft version share. */
public final class Teslay {
    private static Hub hub;

    private Teslay() {}

    public static void start(Platform platform) {
        hub = new Hub(platform);
    }

    public static Hub hub() {
        return hub;
    }
}
