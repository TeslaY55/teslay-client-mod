package tr.teslay.mod;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;

@Mod(modid = "teslay", name = "TeslaY", useMetadata = true, clientSideOnly = true, acceptedMinecraftVersions = "*")
public final class ForgeEntry {
    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        TeslayMod.launch(Loader.MC_VERSION);
    }
}
