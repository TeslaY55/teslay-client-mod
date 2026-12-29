package tr.teslay.mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.Entity;
import tr.teslay.mod.mixin.BossAccess;
import tr.teslay.mod.mixin.ChatAccess;
import tr.teslay.mod.mixin.ConnectionAccess;
import tr.teslay.mod.mixin.GameAccess;
import tr.teslay.mod.mixin.TabAccess;
//#if MC >= 11500
import net.minecraft.client.multiplayer.ClientLevel;
//#else
import net.minecraft.client.multiplayer.MultiPlayerLevel;
//#endif
//#if MC >= 11700
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
//#else
import net.minecraft.network.protocol.game.ClientboundSetTitlesPacket;
//#endif
//#if MC >= 11800
import tr.teslay.mod.mixin.OptionsAccess;
//#endif
//#if MC < 12002
import tr.teslay.mod.mixin.ListenerAccess;
//#endif
//#if MC >= 11904
import net.minecraft.network.protocol.BundlePacket;
//#else
import net.minecraft.network.protocol.game.ClientboundCustomSoundPacket;
//#endif
//#if MC >= 12002
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
//#else
import net.minecraft.network.protocol.game.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ClientboundResourcePackPacket;
import net.minecraft.network.protocol.game.ServerboundResourcePackPacket;
//#endif
//#if MC >= 12003
import net.minecraft.network.protocol.common.ClientboundResourcePackPopPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
//#endif
//#if MC >= 12005
import net.minecraft.network.protocol.common.ClientboundTransferPacket;
//#endif
//#if MC >= 12103
import net.minecraft.client.player.ClientInput;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
//#else
import net.minecraft.client.player.Input;
//#endif

/**
 * The player's own game while they play a bot: it stays connected and the player stands where they were.
 * Minecraft knows one world at a time, so once per tick its fields point at this one while its packets are handled.
 */
public final class Parked {
    private static final int LINES = 200;
    /** The server packs a connection asked for: they are loaded again when its game comes back. */
    private static final Map<Connection, Map<Object, Packet<?>>> PACKS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Parked parked;
    private static boolean busy;
    private static ServerData lost;

    private final Connection connection;
    private final Queue<Packet<?>> packets = new ConcurrentLinkedQueue<>();
    private final List<Component> said = new ArrayList<>();
    private ServerData server;
    //#if MC >= 11500
    private ClientLevel level;
    //#else
    private MultiPlayerLevel level;
    //#endif
    private LocalPlayer player;
    private MultiPlayerGameMode mode;
    private Entity camera;
    private int distance;
    private BossHealthOverlay bosses;
    private Component header;
    private Component footer;
    private Packet<?> tab;
    private List<Object> chat;
    private boolean ready;
    private boolean failed;

    private Parked(Connection connection) {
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
        return self == null || self.server == null ? "" : self.server.ip;
    }

    /** The server the own game was on when its connection ended meanwhile; asked once. */
    static ServerData lost() {
        ServerData server = lost;
        lost = null;
        return server;
    }

    /** On the network thread, for every packet: true when it waits for the parked game. */
    public static boolean takes(Connection connection, Packet<?> packet) {
        //#if MC >= 12003
        if (packet instanceof ClientboundResourcePackPushPacket) {
            packs(connection).put(((ClientboundResourcePackPushPacket) packet).id(), packet);
        } else if (packet instanceof ClientboundResourcePackPopPacket) {
            ClientboundResourcePackPopPacket pop = (ClientboundResourcePackPopPacket) packet;
            if (pop.id().isPresent()) {
                packs(connection).remove(pop.id().get());
            } else {
                packs(connection).clear();
            }
        }
        //#else
        if (packet instanceof ClientboundResourcePackPacket) {
            packs(connection).put("", packet);
        }
        //#endif
        Parked self = parked;
        // an answer that waits could overtake a later one, and Paper kicks for that
        if (self == null || self.connection != connection || packet instanceof ClientboundKeepAlivePacket) {
            return false;
        }
        self.packets.add(packet);
        return true;
    }

    private static Map<Object, Packet<?>> packs(Connection connection) {
        return PACKS.computeIfAbsent(connection, none -> Collections.synchronizedMap(new LinkedHashMap<>()));
    }

    /** Sets the world of this moment aside and then runs {@code then} without a world; false when there is nothing to keep. */
    static boolean park(Runnable then) {
        Minecraft game = Minecraft.getInstance();
        if (parked != null || game.level == null || game.player == null || game.hasSingleplayerServer()) {
            return false;
        }
        Connection connection = game.player.connection.getConnection();
        ((ConnectionAccess) connection).teslay$channel().eventLoop().execute(() -> {
            Parked self = new Parked(connection);
            parked = self;
            //#if MC >= 12103
            game.schedule(() -> self.aside(game, then));
            //#else
            game.tell(() -> self.aside(game, then));
            //#endif
        });
        return true;
    }

    private void aside(Minecraft game, Runnable then) {
        //#if MC >= 12109
        game.packetProcessor().processQueuedPackets();
        //#endif
        if (game.player == null || game.level == null || game.player.connection.getConnection() != this.connection) {
            parked = null;
            then.run();
            return;
        }
        if (game.player.containerMenu != game.player.inventoryMenu) {
            game.player.closeContainer();
        }
        lost = null;
        this.server = TeslayMod.server(game);
        this.bosses = new BossHealthOverlay(game);
        ((BossAccess) this.bosses).teslay$events().putAll(((BossAccess) TeslayMod.hud(game).getBossOverlay()).teslay$events());
        TabAccess tab = (TabAccess) TeslayMod.hud(game).getTabList();
        this.header = tab.teslay$header();
        this.footer = tab.teslay$footer();
        this.chat = new ArrayList<>(((ChatAccess) TeslayMod.hud(game).getChat()).teslay$messages());
        //#if MC >= 12003
        boolean packs = !packs(this.connection).isEmpty();
        //#endif
        this.level = game.level;
        this.player = game.player;
        this.mode = game.gameMode;
        this.camera = game.getCameraEntity();
        //#if MC >= 11800
        this.distance = ((OptionsAccess) game.options).teslay$distance();
        //#endif
        Screen blank = TeslayMod.blank();
        //#if MC >= 12002
        game.player = null;
        game.clearClientLevel(blank);
        //#else
        // these versions still ask the player while they leave, and take the level from its connection
        game.clearLevel(blank);
        ((ListenerAccess) this.player.connection).teslay$level(this.level);
        //#endif
        //#if MC >= 12003
        if (packs) {
            game.clearDownloadedResourcePacks();
        }
        //#endif
        this.ready = true;
        then.run();
    }

    static void tick() {
        Parked self = parked;
        if (self == null || !self.ready) {
            return;
        }
        Minecraft game = Minecraft.getInstance();
        if (!self.connection.isConnected()) {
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

    private void swap(Minecraft game) {
        //#if MC >= 11500
        ClientLevel level = game.level;
        //#else
        MultiPlayerLevel level = game.level;
        //#endif
        LocalPlayer player = game.player;
        MultiPlayerGameMode mode = game.gameMode;
        Entity camera = game.getCameraEntity();
        game.level = this.level;
        game.player = this.player;
        game.gameMode = this.mode;
        //#if MC >= 260200
        game.gameRenderer.mainCamera().setEntity(this.camera);
        //#elseif MC >= 260100
        game.gameRenderer.getMainCamera().setEntity(this.camera);
        //#else
        ((GameAccess) game).teslay$camera(this.camera);
        //#endif
        this.level = level;
        this.player = player;
        this.mode = mode;
        this.camera = camera;
        //#if MC >= 11800
        int distance = ((OptionsAccess) game.options).teslay$distance();
        ((OptionsAccess) game.options).teslay$distance(this.distance);
        this.distance = distance;
        //#endif
    }

    private void live(Minecraft game) {
        for (Packet<?> packet = this.packets.poll(); packet != null && this.connection.isConnected(); packet = this.packets.poll()) {
            handle(packet);
        }
        if (!this.connection.isConnected()) {
            return;
        }
        this.connection.tick();
        LocalPlayer player = game.player;
        if (player == null || game.level == null) {
            return;
        }
        //#if MC >= 12103
        player.input = new ClientInput();
        //#else
        player.input = new Input();
        //#endif
        if (!player.isPassenger()) {
            game.level.tickNonPassenger(player);
        }
        //#if MC >= 260300
        player.sendChanges();
        //#endif
        //#if MC >= 11800
        game.level.pollLightUpdates();
        //#endif
        //#if MC >= 12103
        player.connection.send(ServerboundClientTickEndPacket.INSTANCE);
        //#endif
    }

    @SuppressWarnings("unchecked")
    private void handle(Packet<?> packet) {
        //#if MC >= 11904
        if (packet instanceof BundlePacket<?>) {
            for (Object part : ((BundlePacket<?>) packet).subPackets()) {
                handle((Packet<?>) part);
            }
            return;
        }
        //#endif
        if (packet instanceof ClientboundTabListPacket) {
            this.tab = packet;
            return;
        }
        if (packet instanceof ClientboundBossEventPacket) {
            this.bosses.update((ClientboundBossEventPacket) packet);
            return;
        }
        if (packet instanceof ClientboundOpenScreenPacket) {
            this.connection.send(new ServerboundContainerClosePacket(((ClientboundOpenScreenPacket) packet).getContainerId()));
            return;
        }
        if (pack(packet) || silent(packet)) {
            return;
        }
        PacketListener listener = this.connection.getPacketListener();
        try {
            ((Packet<PacketListener>) packet).handle(listener);
        } catch (RuntimeException error) {
            // Minecraft leaves the server here in some versions; one broken packet does not end the waiting game
            TeslayMod.LOG.warn("A packet of the waiting game failed", error);
        }
    }

    /** A server pack is only loaded when its game comes back, but the server wants its answer now. */
    private boolean pack(Packet<?> packet) {
        //#if MC >= 12003
        if (packet instanceof ClientboundResourcePackPushPacket) {
            java.util.UUID id = ((ClientboundResourcePackPushPacket) packet).id();
            this.connection.send(new ServerboundResourcePackPacket(id, ServerboundResourcePackPacket.Action.ACCEPTED));
            this.connection.send(new ServerboundResourcePackPacket(id, ServerboundResourcePackPacket.Action.DOWNLOADED));
            this.connection.send(new ServerboundResourcePackPacket(id, ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED));
            return true;
        }
        return packet instanceof ClientboundResourcePackPopPacket;
        //#else
        if (packet instanceof ClientboundResourcePackPacket) {
            this.connection.send(new ServerboundResourcePackPacket(ServerboundResourcePackPacket.Action.ACCEPTED));
            this.connection.send(new ServerboundResourcePackPacket(ServerboundResourcePackPacket.Action.SUCCESSFULLY_LOADED));
            return true;
        }
        return false;
        //#endif
    }

    /** What is over before the player is back. */
    private boolean silent(Packet<?> packet) {
        //#if MC >= 12005
        if (packet instanceof ClientboundTransferPacket) {
            this.connection.disconnect(BotsScreen.words(""));
            return true;
        }
        //#endif
        //#if MC >= 11700
        if (packet instanceof ClientboundClearTitlesPacket || packet instanceof ClientboundSetActionBarTextPacket || packet instanceof ClientboundSetSubtitleTextPacket
            || packet instanceof ClientboundSetTitleTextPacket || packet instanceof ClientboundSetTitlesAnimationPacket) {
            return true;
        }
        //#else
        if (packet instanceof ClientboundSetTitlesPacket) {
            return true;
        }
        //#endif
        //#if MC < 11904
        if (packet instanceof ClientboundCustomSoundPacket) {
            return true;
        }
        //#endif
        return packet instanceof ClientboundSoundPacket || packet instanceof ClientboundSoundEntityPacket || packet instanceof ClientboundStopSoundPacket
            || packet instanceof ClientboundLevelEventPacket || packet instanceof ClientboundLevelParticlesPacket
            || packet instanceof ClientboundOpenBookPacket || packet instanceof ClientboundOpenSignEditorPacket;
    }

    /** A line for the chat while the game waits. */
    public static void said(Component line) {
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
        if (self == null || !self.ready || !self.connection.isConnected() || self.player == null || self.level == null) {
            return false;
        }
        Minecraft game = Minecraft.getInstance();
        // on the network thread, so no packet is on its way into the queue afterwards
        ((ConnectionAccess) self.connection).teslay$channel().eventLoop().submit(() -> {
            parked = null;
        }).syncUninterruptibly();
        game.level = self.level;
        game.gameMode = self.mode;
        ((GameAccess) game).teslay$show(self.level);
        game.player = self.player;
        game.setCameraEntity(self.camera == null ? self.player : self.camera);
        game.player.input = new KeyboardInput(game.options);
        //#if MC >= 11800
        ((OptionsAccess) game.options).teslay$distance(self.distance);
        game.prepareForMultiplayer();
        //#endif
        //#if MC < 11904
        game.setCurrentServer(self.server);
        //#endif
        ((BossAccess) TeslayMod.hud(game).getBossOverlay()).teslay$events().putAll(((BossAccess) self.bosses).teslay$events());
        ((TabAccess) TeslayMod.hud(game).getTabList()).teslay$header(self.header);
        ((TabAccess) TeslayMod.hud(game).getTabList()).teslay$footer(self.footer);
        List<Object> lines = (List<Object>) (List<?>) ((ChatAccess) TeslayMod.hud(game).getChat()).teslay$messages();
        lines.clear();
        lines.addAll(self.chat);
        TeslayMod.hud(game).getChat().rescaleChat();
        self.said.forEach(TeslayMod::chat);
        TeslayMod.show(null);
        List<Packet<?>> late = new ArrayList<>(packs(self.connection).values());
        if (self.tab != null) {
            late.add(self.tab);
        }
        late.addAll(self.packets);
        for (Packet<?> packet : late) {
            ((Packet<PacketListener>) packet).handle(self.connection.getPacketListener());
        }
        return true;
    }
}
