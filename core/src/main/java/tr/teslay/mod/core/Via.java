package tr.teslay.mod.core;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/** ViaFabric (part of this mod's Fabric files) or ViaForge, the free mods that let a game join servers of other versions: told which version a bot speaks, for that one join. */
final class Via {
    private static final String[] BUILDS = {"", "mc12111.", "mc1206.", "mc1194.", "mc1182.", "mc1171.", "mc1165.", "mc1152.", "mc1144.", "mc1122.", "mc189."};
    private static final Map<Integer, Boolean> WAYS = new HashMap<>();
    /** The files for Forge come without a translator. */
    static final boolean FORGE = Via.class.getResource("/tr/teslay/mod/FabricEntry.class") == null;
    private static boolean switched;
    /** What the player had chosen in ViaForge. */
    private static Object chosen;

    private Via() {}

    /** The translators are in the jar, but Fabric left them out because this Java is too old for them. */
    static boolean needsJava() {
        String java = System.getProperty("java.specification.version", "");
        return Via.class.getResource("/META-INF/jars/teslay-translators.jar") != null
            && (java.startsWith("1.") || java.length() < 2 || java.compareTo("17") < 0);
    }

    /** The address of a bot on this computer, with its version ready in the translator. */
    static String host(int game, int bot) {
        if (forge(bot)) {
            return "127.0.0.1";
        }
        return bot != game && allow() ? "127.0.0.1._v" + bot + ".viafabric" : "127.0.0.1";
    }

    private static boolean forge(int bot) {
        try {
            Object manager = manager();
            if (manager == null) {
                return false;
            }
            if (chosen == null) {
                chosen = manager.getClass().getMethod("getTargetVersion").invoke(manager);
            }
            Class<?> type = Class.forName("com.viaversion.viaversion.api.protocol.version.ProtocolVersion");
            target(manager, type, type.getMethod("getProtocol", int.class).invoke(null, bot));
            return true;
        } catch (ReflectiveOperationException | LinkageError other) {
            return false;
        }
    }

    private static Object manager() throws ReflectiveOperationException {
        try {
            return Class.forName("com.viaversion.viaforge.common.ViaForgeCommon").getMethod("getManager").invoke(null);
        } catch (ClassNotFoundException none) {
            return null;
        }
    }

    private static void target(Object manager, Class<?> type, Object version) throws ReflectiveOperationException {
        manager.getClass().getMethod("setTargetVersionSilent", type).invoke(manager, version);
    }

    /** Whether the installed Via mods can turn this game's version into the bot's: an older ViaFabric does not know a newer bot, and ViaBackwards may be missing. */
    static boolean knows(int game, int bot) {
        return WAYS.computeIfAbsent(bot, version -> {
            try {
                Class<?> type = Class.forName("com.viaversion.viaversion.api.protocol.version.ProtocolVersion");
                Method named = type.getMethod("getProtocol", int.class);
                Object manager = Class.forName("com.viaversion.viaversion.api.Via").getMethod("getManager").invoke(null);
                Object protocols = Class.forName("com.viaversion.viaversion.api.ViaManager").getMethod("getProtocolManager").invoke(manager);
                return Class.forName("com.viaversion.viaversion.api.protocol.ProtocolManager").getMethod("getProtocolPath", type, type)
                    .invoke(protocols, named.invoke(null, game), named.invoke(null, version)) != null;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException other) {
                return true;
            }
        });
    }

    /** ViaFabric does nothing on this side until it is switched on; the player's own choice comes back with {@link #restore()}. */
    private static boolean allow() {
        Object config = config();
        if (config == null) {
            return false;
        }
        try {
            if (!Boolean.TRUE.equals(config.getClass().getMethod("isClientSideEnabled").invoke(config))) {
                turn(config, true);
                switched = true;
            }
            return true;
        } catch (ReflectiveOperationException other) {
            return false;
        }
    }

    static void restore() {
        if (chosen != null) {
            try {
                target(manager(), Class.forName("com.viaversion.viaversion.api.protocol.version.ProtocolVersion"), chosen);
            } catch (ReflectiveOperationException other) {
                // it stays at the bot's
            }
            chosen = null;
        }
        if (switched) {
            switched = false;
            try {
                turn(config(), false);
            } catch (ReflectiveOperationException other) {
                // it stays on
            }
        }
    }

    private static void turn(Object config, boolean on) throws ReflectiveOperationException {
        Method method = config.getClass().getMethod("setClientSideEnabled", boolean.class);
        method.invoke(config, on);
    }

    private static Object config() {
        for (String build : BUILDS) {
            try {
                Object config = Class.forName("com.viaversion.fabric." + build + "ViaFabric").getField("config").get(null);
                if (config != null) {
                    return config;
                }
            } catch (ReflectiveOperationException | LinkageError none) {
                // another build of it
            }
        }
        return null;
    }
}
