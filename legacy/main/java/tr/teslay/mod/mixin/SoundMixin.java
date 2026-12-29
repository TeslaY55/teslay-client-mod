package tr.teslay.mod.mixin;

import net.minecraft.client.sound.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

@Mixin(SoundManager.class)
abstract class SoundMixin {
    @Inject(method = {"play(Lnet/minecraft/client/sound/SoundInstance;)V", "play(Lnet/minecraft/client/sound/SoundInstance;I)V"}, at = @At("HEAD"), cancellable = true)
    private void teslay$play(CallbackInfo info) {
        if (Parked.quiet()) {
            info.cancel();
        }
    }
}
