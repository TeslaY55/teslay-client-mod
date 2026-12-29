package tr.teslay.mod;

import java.nio.file.Path;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
//#if MC >= 11700
import net.minecraft.client.multiplayer.resolver.ServerAddress;
//#else
import net.minecraft.client.multiplayer.ServerAddress;
//#endif
//#if MC >= 260200
import net.minecraft.client.gui.Hud;
//#else
import net.minecraft.client.gui.Gui;
//#endif
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.network.chat.Component;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
//#if MC >= 260300
import com.mojang.blaze3d.platform.InputConstants;
//#else
import org.lwjgl.glfw.GLFW;
//#endif
//#if MC >= 260300
import com.mojang.blaze3d.Blaze3D;
//#elseif MC >= 12111
import net.minecraft.util.Util;
//#else
import net.minecraft.Util;
//#endif
import tr.teslay.mod.core.Bot;
import tr.teslay.mod.core.Platform;
import tr.teslay.mod.core.Teslay;
import tr.teslay.mod.core.Texts;

public final class TeslayMod implements Platform {
    static final Logger LOG = LogManager.getLogger("TeslaY");
    /** The address the game knows the bot by that it joined last. */
    private static String door = "";

    //#if MC >= 260300
    public static final KeyMapping OPEN = new KeyMapping("TeslaY Client", InputConstants.KEY_Z, KeyMapping.Category.MISC);
    //#elseif MC >= 12109
    public static final KeyMapping OPEN = new KeyMapping("TeslaY Client", GLFW.GLFW_KEY_Z, KeyMapping.Category.MISC);
    //#else
    public static final KeyMapping OPEN = new KeyMapping("TeslaY Client", GLFW.GLFW_KEY_Z, "key.categories.misc");
    //#endif

    /** Called by the entry of the mod loader. NeoForge makes its mods before the game is there: then the first tick does it. */
    static void launch() {
        Teslay.start(new TeslayMod());
    }

    public static Screen shown() {
        //#if MC >= 260200
        return Minecraft.getInstance().gui.screen();
        //#else
        return Minecraft.getInstance().screen;
        //#endif
    }

    public static void show(Screen screen) {
        //#if MC >= 260200
        Minecraft.getInstance().gui.setScreen(screen);
        //#else
        Minecraft.getInstance().setScreen(screen);
        //#endif
    }

    public static void tick() {
        if (Teslay.hub() == null) {
            launch();
        }
        Parked.tick();
        home();
        while (OPEN.consumeClick()) {
            show(new BotsScreen(null));
        }
        if (!(shown() instanceof BotsScreen)) {
            Teslay.hub().tick(false, null);
        }
    }

    @Override
    public Path folder() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config");
    }

    @Override
    public String language() {
        return Minecraft.getInstance().options.languageCode;
    }

    @Override
    public int protocol() {
        //#if MC >= 12106
        return SharedConstants.getCurrentVersion().protocolVersion();
        //#else
        return SharedConstants.getCurrentVersion().getProtocolVersion();
        //#endif
    }

    @Override
    public boolean translates() {
        return Translators.PRESENT;
    }

    @Override
    public String clipboard() {
        return Minecraft.getInstance().keyboardHandler.getClipboard();
    }

    @Override
    public void copy(String text) {
        Minecraft.getInstance().keyboardHandler.setClipboard(text);
    }

    @Override
    public void browse(String address) {
        //#if MC >= 260300
        Blaze3D.openUri(java.net.URI.create(address));
        //#else
        Util.getPlatform().openUri(address);
        //#endif
    }

    @Override
    public String player() {
        return Minecraft.getInstance().getUser().getName();
    }

    @Override
    public String waits() {
        return Parked.server();
    }

    static ServerData server(Minecraft game) {
        //#if MC >= 11904
        return game.player == null ? null : game.player.connection.getServerData();
        //#else
        return game.getCurrentServer();
        //#endif
    }

    //#if MC >= 260200
    static Hud hud(Minecraft game) {
        return game.gui.hud;
    }
    //#else
    static Gui hud(Minecraft game) {
        return game.gui;
    }
    //#endif

    /** What is seen while a world goes away. */
    static Screen blank() {
        return new BotsScreen.Blank();
    }

    static void chat(Component line) {
        //#if MC >= 260100
        hud(Minecraft.getInstance()).getChat().addClientSystemMessage(line);
        //#else
        hud(Minecraft.getInstance()).getChat().addMessage(line);
        //#endif
    }

    static void tell(String key) {
        chat(BotsScreen.words(Texts.of(key)));
    }

    /** Out of the world of a bot, or of the player's own one when it cannot wait. */
    private static void quit(Minecraft game) {
        if (game.level == null) {
            return;
        }
        //#if MC >= 12106
        game.level.disconnect(BotsScreen.words(""));
        game.disconnectWithProgressScreen();
        //#elseif MC >= 12002
        game.level.disconnect();
        game.disconnect();
        //#else
        game.level.disconnect();
        game.clearLevel();
        //#endif
    }

    private static boolean plays(Minecraft game) {
        ServerData server = server(game);
        return server != null && server.ip.equals(door);
    }

    @Override
    public void join(String host, int port, Bot bot) {
        Minecraft game = Minecraft.getInstance();
        //#if MC >= 12002
        ServerData server = new ServerData(bot.name, "127.0.0.1:" + port, ServerData.Type.OTHER);
        //#else
        ServerData server = new ServerData(bot.name, "127.0.0.1:" + port, false);
        //#endif
        Runnable enter = () -> {
            door = server.ip;
            connect(game, new BotsScreen(new TitleScreen()), server, host + ":" + port);
        };
        if (plays(game) || !Parked.park(enter)) {
            quit(game);
            enter.run();
        }
    }

    public static void connect(Minecraft game, Screen back, ServerData server, String address) {
        ServerAddress at = ServerAddress.parseString(address);
        //#if MC >= 12005
        ConnectScreen.startConnecting(back, game, at, server, false, null);
        //#elseif MC >= 12000
        ConnectScreen.startConnecting(back, game, at, server, false);
        //#elseif MC >= 11700
        ConnectScreen.startConnecting(back, game, at, server);
        //#else
        game.setCurrentServer(server);
        show(new ConnectScreen(back, game, at.getHost(), at.getPort()));
        //#endif
    }

    @Override
    public void leave() {
        Minecraft game = Minecraft.getInstance();
        quit(game);
        if (Parked.waits()) {
            if (!Parked.back()) {
                show(blank());
            }
            return;
        }
        ServerData lost = Parked.lost();
        if (lost == null) {
            show(new BotsScreen(new TitleScreen()));
        } else {
            connect(game, new TitleScreen(), lost, lost.ip);
        }
    }

    /** The bot is over (left, kicked, not reached) and its last screen was closed. */
    private static void home() {
        Screen shown = shown();
        if (Parked.waits() && Minecraft.getInstance().level == null && Teslay.hub().played() == null
            && !(shown instanceof ConnectScreen) && !(shown instanceof DisconnectedScreen)) {
            Parked.back();
        }
    }
}
