package tr.teslay.mod;

final class Translators {
    static final boolean PRESENT = there("com.viaversion.fabric.common.ViaFabric") || there("com.viaversion.viaforge.common.ViaForgeCommon");

    private Translators() {}

    private static boolean there(String name) {
        try {
            Class.forName(name, false, Translators.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError none) {
            return false;
        }
    }
}
