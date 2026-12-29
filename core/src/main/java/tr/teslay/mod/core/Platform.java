package tr.teslay.mod.core;

import java.nio.file.Path;

/** What the shared part needs from the Minecraft version it runs in. */
public interface Platform {
    /** Where the account of the mod is kept. */
    Path folder();

    /** Minecraft's language code, such as "tr_tr". */
    String language();

    /** The name of the player of this game. */
    String player();

    /** The protocol number this game speaks. */
    int protocol();

    /** A mod that lets this game join servers of other versions is there. */
    boolean translates();

    String clipboard();

    void copy(String text);

    /** Opens the player's browser. */
    void browse(String address);

    /** The server the player's own account waits on while a bot is played, or "". */
    String waits();

    /** Joins the server at host:port, which is a bot. */
    void join(String host, int port, Bot bot);

    /** Leaves the world of the bot: back to the player's own server, or to the menu. */
    void leave();
}
