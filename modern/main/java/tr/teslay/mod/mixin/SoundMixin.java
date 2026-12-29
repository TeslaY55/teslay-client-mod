package tr.teslay.mod.mixin;

import net.minecraft.client.sounds.SoundManager;
//#if MC >= 12106
import net.minecraft.client.sounds.SoundEngine;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tr.teslay.mod.Parked;

@Mixin(SoundManager.class)
abstract class SoundMixin {
    //#if MC >= 12106
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void teslay$play(CallbackInfoReturnable<SoundEngine.PlayResult> info) {
        if (Parked.quiet()) {
            info.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
        }
    }

    @Inject(method = {"playDelayed", "queueTickingSound"}, at = @At("HEAD"), cancellable = true)
    //#elseif MC >= 11500
    @Inject(method = {"play", "playDelayed", "queueTickingSound"}, at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = {"play", "playDelayed"}, at = @At("HEAD"), cancellable = true)
    //#endif
    private void teslay$later(CallbackInfo info) {
        if (Parked.quiet()) {
            info.cancel();
        }
    }
}
