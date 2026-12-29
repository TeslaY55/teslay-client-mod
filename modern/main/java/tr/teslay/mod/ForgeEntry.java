package tr.teslay.mod;

/**
 * Forge and NeoForge each look for their own annotation; the other one is not there and is skipped. The mod starts with the first tick of
 * the game, which a server does not have.
 */
@net.minecraftforge.fml.common.Mod("teslay")
@net.neoforged.fml.common.Mod("teslay")
public final class ForgeEntry {}
