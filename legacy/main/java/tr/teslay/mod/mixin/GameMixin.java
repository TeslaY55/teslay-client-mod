package tr.teslay.mod.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.TeslayMod;

@Mixin(MinecraftClient.class)
abstract class GameMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void teslay$tick(CallbackInfo info) {
        TeslayMod.tick();
    }
}
