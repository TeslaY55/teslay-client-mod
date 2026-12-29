package tr.teslay.mod;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ConnectScreen;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.Sys;
import org.lwjgl.input.Keyboard;
import tr.teslay.mod.core.Bot;
import tr.teslay.mod.core.Platform;
import tr.teslay.mod.core.Teslay;
import tr.teslay.mod.core.Texts;

public final class TeslayMod implements ClientModInitializer, Platform {
    public static final KeyBinding OPEN = new KeyBinding("TeslaY Client", Keyboard.KEY_Z, "key.categories.misc");

    static final Logger LOG = LogManager.getLogger("TeslaY");
    /** The address the game knows the bot by that it joined last. */
    private static String door = "";

    @Override
    public void onInitializeClient() {
        Teslay.start(this);
    }

    public static Screen shown() {
        return MinecraftClient.getInstance().currentScreen;
    }

    public static void show(Screen screen) {
        MinecraftClient.getInstance().setScreen(screen);
    }

    public static void tick() {
        Parked.tick();
        home();
        while (OPEN.wasPressed()) {
            show(new BotsScreen(null));
        }
        if (!(shown() instanceof BotsScreen)) {
            Teslay.hub().tick(false, null);
        }
    }

    @Override
    public Path folder() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public String language() {
        return MinecraftClient.getInstance().options.language;
    }

    @Override
    public int protocol() {
        switch (FabricLoader.getInstance().getModContainer("minecraft").get().getMetadata().getVersion().getFriendlyString()) {
            case "1.12.2": return 340;
            case "1.12.1": return 338;
            case "1.12": return 335;
            case "1.11.2": case "1.11.1": return 316;
            case "1.11": return 315;
            case "1.10.2": case "1.10.1": case "1.10": return 210;
            case "1.9.4": case "1.9.3": return 110;
            case "1.9.2": return 109;
            case "1.9.1": return 108;
            case "1.9": return 107;
            default: return 47;
        }
    }

    @Override
    public boolean translates() {
        return FabricLoader.getInstance().isModLoaded("viafabric");
    }

    @Override
    public String clipboard() {
        return Screen.getClipboard();
    }

    @Override
    public void copy(String text) {
        Screen.setClipboard(text);
    }

    @Override
    public void browse(String address) {
        try {
            Desktop.getDesktop().browse(URI.create(address));
        } catch (IOException | RuntimeException none) {
            Sys.openURL(address);
        }
    }

    @Override
    public String player() {
        return MinecraftClient.getInstance().getSession().getUsername();
    }

    @Override
    public String waits() {
        return Parked.server();
    }

    static void chat(Text line) {
        MinecraftClient.getInstance().inGameHud.getChatHud().addMessage(line);
    }

    static void tell(String key) {
        chat(new LiteralText(Texts.of(key)));
    }

    /** Out of the world of a bot, or of the player's own one when it cannot wait. */
    private static void quit(MinecraftClient game) {
        if (game.world != null) {
            game.world.disconnect();
            game.connect((ClientWorld) null);
        }
    }

    @Override
    public void join(String host, int port, Bot bot) {
        MinecraftClient game = MinecraftClient.getInstance();
        ServerInfo server = new ServerInfo(bot.name, "127.0.0.1:" + port, false);
        Runnable enter = () -> {
            door = server.address;
            connect(game, new BotsScreen(new TitleScreen()), server, host, port);
        };
        ServerInfo now = game.getCurrentServerEntry();
        if (now != null && now.address.equals(door) || !Parked.park(enter)) {
            quit(game);
            enter.run();
        }
    }

    public static void connect(MinecraftClient game, Screen back, ServerInfo server, String host, int port) {
        game.setCurrentServerEntry(server);
        show(new ConnectScreen(back, game, host, port));
    }

    @Override
    public void leave() {
        MinecraftClient game = MinecraftClient.getInstance();
        quit(game);
        if (Parked.waits()) {
            if (!Parked.back()) {
                show(new BotsScreen(new TitleScreen()));
            }
            return;
        }
        ServerInfo lost = Parked.lost();
        if (lost == null) {
            show(new BotsScreen(new TitleScreen()));
        } else {
            show(new ConnectScreen(new TitleScreen(), game, lost));
        }
    }

    /** The bot is over (left, kicked, not reached) and its last screen was closed. */
    private static void home() {
        Screen shown = shown();
        if (Parked.waits() && MinecraftClient.getInstance().world == null && Teslay.hub().played() == null
            && !(shown instanceof ConnectScreen) && !(shown instanceof DisconnectedScreen)) {
            Parked.back();
        }
    }
}
