package tr.teslay.mod.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

/** The waiting game opens nothing on the screen of the bot and a new world of it is not drawn. */
@Mixin(MinecraftClient.class)
abstract class ScreenMixin {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void teslay$screen(CallbackInfo info) {
        if (Parked.quiet()) {
            info.cancel();
        }
    }

    @Inject(method = "connect(Lnet/minecraft/client/world/ClientWorld;Ljava/lang/String;)V", at = @At("HEAD"), cancellable = true)
    private void teslay$world(ClientWorld world, String text, CallbackInfo info) {
        if (Parked.quiet()) {
            Parked.enter(world);
            info.cancel();
        }
    }
}
