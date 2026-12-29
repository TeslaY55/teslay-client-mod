package tr.teslay.mod.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

/** A new world of the waiting game is not drawn. */
@Mixin(Minecraft.class)
abstract class EnginesMixin {
    //#if MC >= 12111
    @Inject(method = {"updateLevelInEngines(Lnet/minecraft/client/multiplayer/ClientLevel;Z)V", "setScreenAndShow"}, at = @At("HEAD"), cancellable = true)
    //#elseif MC >= 12109
    @Inject(method = {"updateLevelInEngines", "setScreenAndShow"}, at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = {"updateLevelInEngines", "updateScreenAndTick"}, at = @At("HEAD"), cancellable = true)
    //#endif
    private void teslay$world(CallbackInfo info) {
        if (Parked.quiet()) {
            info.cancel();
        }
    }
}
