package tr.teslay.mod.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.TeslayMod;

@Mixin(Minecraft.class)
abstract class GameMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void teslay$tick(CallbackInfo info) {
        TeslayMod.tick();
    }
}
