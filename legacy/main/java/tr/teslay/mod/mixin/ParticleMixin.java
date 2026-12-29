package tr.teslay.mod.mixin;

import net.minecraft.client.particle.ParticleManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

@Mixin(ParticleManager.class)
abstract class ParticleMixin {
    //#if MC >= 11100
    @Inject(method = {"method_12256", "addEmitter", "method_13843"}, at = @At("HEAD"), cancellable = true)
    //#elseif MC >= 10900
    @Inject(method = {"method_12256", "addEmitter"}, at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = {"addParticle(Lnet/minecraft/client/particle/Particle;)V", "addEmitter"}, at = @At("HEAD"), cancellable = true)
    //#endif
    private void teslay$particle(CallbackInfo info) {
        if (Parked.quiet()) {
            info.cancel();
        }
    }
}
