package tr.teslay.mod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class FabricEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TeslayMod.launch(FabricLoader.getInstance().getModContainer("minecraft").get().getMetadata().getVersion().getFriendlyString());
    }
}
