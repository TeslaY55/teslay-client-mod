package tr.teslay.mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.ClientPlayerEntity;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.Packet;
import net.minecraft.network.listener.PacketListener;
import net.minecraft.network.packet.c2s.play.GuiCloseC2SPacket;
import net.minecraft.network.packet.c2s.play.ResourcePackStatusC2SPacket;
import net.minecraft.network.packet.s2c.play.KeepAliveS2CPacket;
import net.minecraft.network.packet.s2c.play.OpenScreenS2CPacket;
import net.minecraft.network.packet.s2c.play.ParticleS2CPacket;
import net.minecraft.network.packet.s2c.play.PlaySoundIdS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerListHeaderS2CPacket;
import net.minecraft.network.packet.s2c.play.ResourcePackSendS2CPacket;
import net.minecraft.network.packet.s2c.play.SignEditorOpenS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldEventS2CPacket;
//#if MC >= 10900
import net.minecraft.client.gui.hud.BossBarHud;
import net.minecraft.network.packet.s2c.play.BossBarS2CPacket;
import net.minecraft.network.packet.s2c.play.PlaySoundNameS2CPacket;
import tr.teslay.mod.mixin.BossAccess;
//#endif
import net.minecraft.text.Text;
import tr.teslay.mod.mixin.ConnectionAccess;
import tr.teslay.mod.mixin.GameAccess;
import tr.teslay.mod.mixin.TabAccess;

/**
 * The player's own game while they play a bot: it stays connected and the player stands where they were.
 * Minecraft knows one world at a time, so once per tick its fields point at this one while its packets are handled.
 */
public final class Parked {
    private static final int LINES = 200;
    private static volatile Parked parked;
    private static boolean busy;
    private static ServerInfo lost;

    private final ClientConnection connection;
    private final Queue<Packet<?>> packets = new ConcurrentLinkedQueue<Packet<?>>();
    private final List<Text> said = new ArrayList<Text>();
    private ServerInfo server;
    private ClientWorld world;
    private ClientPlayerEntity player;
    private ClientPlayerInteractionManager mode;
    private Entity camera;
    //#if MC >= 10900
    private BossBarHud bosses;
    //#endif
    private Text header;
    private Text footer;
    private Packet<?> tab;
    private Packet<?> pack;
    private boolean ready;
    private boolean failed;

    private Parked(ClientConnection connection) {
        this.connection = connection;
    }

    /** Minecraft's fields point at the waiting game now: it must not reach the screen, the speakers or the picture. */
    public static boolean quiet() {
        return busy;
    }

    public static boolean waits() {
        return parked != null;
    }

    public static String server() {
        Parked self = parked;
        return self == null || self.server == null ? "" : self.server.address;
    }

    /** The server the own game was on when its connection ended meanwhile; asked once. */
    static ServerInfo lost() {
        ServerInfo server = lost;
        lost = null;
        return server;
    }

    /** On the network thread, for every packet: true when it waits for the parked game. */
    public static boolean takes(ClientConnection connection, Packet<?> packet) {
        Parked self = parked;
        // an answer that waits could overtake a later one, and Paper kicks for that
        if (self == null || self.connection != connection || packet instanceof KeepAliveS2CPacket) {
            return false;
        }
        self.packets.add(packet);
        return true;
    }

    /** Sets the world of this moment aside and then runs {@code then} without a world; false when there is nothing to keep. */
    static boolean park(final Runnable then) {
        final MinecraftClient game = MinecraftClient.getInstance();
        if (parked != null || game.world == null || game.player == null || game.isInSingleplayer()) {
            return false;
        }
        final ClientConnection connection = game.player.networkHandler.getClientConnection();
        ((ConnectionAccess) connection).teslay$channel().eventLoop().execute(() -> {
            Parked self = new Parked(connection);
            parked = self;
            // a task of its own: Minecraft holds its task list while it runs one, and packets of before are in front of it
            game.submit(() -> self.aside(game, then));
        });
        return true;
    }

    private void aside(MinecraftClient game, Runnable then) {
        if (game.player == null || game.world == null || game.player.networkHandler.getClientConnection() != this.connection) {
            parked = null;
            then.run();
            return;
        }
        if (game.player.openScreenHandler != game.player.playerScreenHandler) {
            game.player.closeHandledScreen();
        }
        lost = null;
        this.server = game.getCurrentServerEntry();
        //#if MC >= 10900
        this.bosses = new BossBarHud(game);
        ((BossAccess) this.bosses).teslay$events().putAll(((BossAccess) game.inGameHud.method_12167()).teslay$events());
        //#endif
        TabAccess tab = (TabAccess) game.inGameHud.getPlayerListWidget();
        this.header = tab.teslay$header();
        this.footer = tab.teslay$footer();
        this.world = game.world;
        this.player = game.player;
        this.mode = game.interactionManager;
        this.camera = game.getCameraEntity();
        game.player = null;
        game.connect((ClientWorld) null);
        game.worldRenderer.setWorld(null);
        this.ready = true;
        then.run();
    }

    static void tick() {
        Parked self = parked;
        if (self == null || !self.ready) {
            return;
        }
        MinecraftClient game = MinecraftClient.getInstance();
        if (!self.connection.isOpen()) {
            parked = null;
            lost = self.server;
            TeslayMod.tell("main.lost");
            return;
        }
        self.swap(game);
        busy = true;
        try {
            self.live(game);
        } catch (RuntimeException error) {
            if (!self.failed) {
                TeslayMod.LOG.warn("A tick of the waiting game failed", error);
            }
            self.failed = true;
        } finally {
            busy = false;
            self.swap(game);
        }
    }

    private void swap(MinecraftClient game) {
        ClientWorld world = game.world;
        ClientPlayerEntity player = game.player;
        ClientPlayerInteractionManager mode = game.interactionManager;
        Entity camera = game.getCameraEntity();
        game.world = this.world;
        game.player = this.player;
        game.interactionManager = this.mode;
        ((GameAccess) game).teslay$camera(this.camera);
        this.world = world;
        this.player = player;
        this.mode = mode;
        this.camera = camera;
    }

    private void live(MinecraftClient game) {
        for (Packet<?> packet = this.packets.poll(); packet != null && this.connection.isOpen(); packet = this.packets.poll()) {
            handle(game, packet);
        }
        if (!this.connection.isOpen()) {
            return;
        }
        this.connection.tick();
        ClientPlayerEntity player = game.player;
        if (player == null || game.world == null) {
            return;
        }
        player.input = new Input();
        //#if MC >= 10900
        boolean rides = player.hasMount();
        //#else
        boolean rides = player.hasVehicle();
        //#endif
        if (!rides) {
            game.world.checkChunk(player);
        }
    }

    @SuppressWarnings("unchecked")
    private void handle(MinecraftClient game, Packet<?> packet) {
        if (packet instanceof PlayerListHeaderS2CPacket) {
            this.tab = packet;
            return;
        }
        //#if MC >= 10900
        if (packet instanceof BossBarS2CPacket) {
            this.bosses.method_12170((BossBarS2CPacket) packet);
            return;
        }
        if (packet instanceof PlaySoundNameS2CPacket) {
            return;
        }
        //#endif
        if (packet instanceof OpenScreenS2CPacket) {
            this.connection.send(new GuiCloseC2SPacket(((OpenScreenS2CPacket) packet).getId()));
            return;
        }
        // loaded when the game comes back, but the server wants its answer now
        if (packet instanceof ResourcePackSendS2CPacket) {
            this.pack = packet;
            answer(ResourcePackStatusC2SPacket.Status.ACCEPTED);
            answer(ResourcePackStatusC2SPacket.Status.SUCCESSFULLY_LOADED);
            return;
        }
        if (packet instanceof TitleS2CPacket || packet instanceof PlaySoundIdS2CPacket || packet instanceof WorldEventS2CPacket
            || packet instanceof ParticleS2CPacket || packet instanceof SignEditorOpenS2CPacket) {
            return;
        }
        try {
            ((Packet<PacketListener>) packet).apply(this.connection.getPacketListener());
        } catch (RuntimeException error) {
            TeslayMod.LOG.warn("A packet of the waiting game failed", error);
        }
    }

    private void answer(ResourcePackStatusC2SPacket.Status status) {
        //#if MC >= 11000
        this.connection.send(new ResourcePackStatusC2SPacket(status));
        //#else
        this.connection.send(new ResourcePackStatusC2SPacket(((ResourcePackSendS2CPacket) this.pack).getHash(), status));
        //#endif
    }

    /** The waiting player comes to another world: what Minecraft does then, without the screen and the picture. */
    public static void enter(ClientWorld world) {
        MinecraftClient game = MinecraftClient.getInstance();
        game.world = world;
        if (world == null || game.player == null) {
            return;
        }
        game.player.afterSpawn();
        world.spawnEntity(game.player);
        game.player.input = new Input();
        game.interactionManager.copyAbilities(game.player);
        ((GameAccess) game).teslay$camera(game.player);
    }

    /** A line for the chat while the game waits. */
    public static void said(Text line) {
        Parked self = parked;
        if (self != null) {
            self.said.add(line);
            if (self.said.size() > LINES) {
                self.said.remove(0);
            }
        }
    }

    /** Back to the own game. The world of the bot has to be gone. */
    @SuppressWarnings("unchecked")
    static boolean back() {
        Parked self = parked;
        if (self == null || !self.ready || !self.connection.isOpen() || self.player == null || self.world == null) {
            return false;
        }
        MinecraftClient game = MinecraftClient.getInstance();
        // on the network thread, so no packet is on its way into the queue afterwards
        ((ConnectionAccess) self.connection).teslay$channel().eventLoop().submit(() -> {
            parked = null;
        }).syncUninterruptibly();
        game.world = self.world;
        game.interactionManager = self.mode;
        game.worldRenderer.setWorld(self.world);
        game.particleManager.setWorld(self.world);
        game.player = self.player;
        game.setCameraEntity(self.camera == null ? self.player : self.camera);
        game.player.input = new KeyboardInput(game.options);
        game.setCurrentServerEntry(self.server);
        //#if MC >= 10900
        ((BossAccess) game.inGameHud.method_12167()).teslay$events().clear();
        ((BossAccess) game.inGameHud.method_12167()).teslay$events().putAll(((BossAccess) self.bosses).teslay$events());
        //#endif
        game.inGameHud.getPlayerListWidget().setHeader(self.header);
        game.inGameHud.getPlayerListWidget().setFooter(self.footer);
        for (Text line : self.said) {
            TeslayMod.chat(line);
        }
        TeslayMod.show(null);
        List<Packet<?>> late = new ArrayList<Packet<?>>();
        if (self.pack != null) {
            late.add(self.pack);
        }
        if (self.tab != null) {
            late.add(self.tab);
        }
        late.addAll(self.packets);
        for (Packet<?> packet : late) {
            ((Packet<PacketListener>) packet).apply(self.connection.getPacketListener());
        }
        return true;
    }
}
