package tr.teslay.mod.mixin;

import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

@Mixin(ParticleEngine.class)
abstract class ParticleMixin {
    @Inject(method = {
        "add",
        "createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;)V",
        "createTrackingEmitter(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V"
    }, at = @At("HEAD"), cancellable = true)
    private void teslay$particle(CallbackInfo info) {
        if (Parked.quiet()) {
            info.cancel();
        }
    }
}
