package tr.teslay.mod.core;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/** ViaFabric, the free mod that lets a game join servers of other versions, comes with this one: told which version a bot speaks, for that one join. */
final class Via {
    private static final String[] BUILDS = {"", "mc12111.", "mc1206.", "mc1194.", "mc1182.", "mc1171.", "mc1165.", "mc1152.", "mc1144.", "mc1122.", "mc189."};
    private static final Map<Integer, Boolean> WAYS = new HashMap<>();
    private static boolean switched;

    private Via() {}

    /** The translators are in the jar, but Fabric left them out because this Java is too old for them. */
    static boolean needsJava() {
        String java = System.getProperty("java.specification.version", "");
        return Via.class.getResource("/META-INF/jars/teslay-translators.jar") != null
            && (java.startsWith("1.") || java.length() < 2 || java.compareTo("17") < 0);
    }

    static String host(int protocol) {
        return "127.0.0.1._v" + protocol + ".viafabric";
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
    static boolean allow() {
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
