package tr.teslay.mod.mixin;

import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

@Mixin(InGameHud.class)
abstract class HudMixin {
    @Inject(method = {"setOverlayMessage(Ljava/lang/String;Z)V", "setOverlayMessage(Lnet/minecraft/text/Text;Z)V"}, at = @At("HEAD"), cancellable = true)
    private void teslay$hud(CallbackInfo info) {
        if (Parked.quiet()) {
            info.cancel();
        }
    }
}
