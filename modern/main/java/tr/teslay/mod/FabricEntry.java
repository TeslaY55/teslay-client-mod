package tr.teslay.mod;

import net.fabricmc.api.ClientModInitializer;

public final class FabricEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TeslayMod.launch();
    }
}
