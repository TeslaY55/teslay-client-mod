package tr.teslay.mod.mixin;

//#if MC >= 260200
import net.minecraft.client.gui.Hud;
//#else
import net.minecraft.client.gui.Gui;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

//#if MC >= 260200
@Mixin(Hud.class)
//#else
@Mixin(Gui.class)
//#endif
abstract class HudMixin {
    @Inject(method = {"setOverlayMessage(Lnet/minecraft/network/chat/Component;Z)V", "onDisconnected"}, at = @At("HEAD"), cancellable = true)
    private void teslay$hud(CallbackInfo info) {
        if (Parked.quiet()) {
            info.cancel();
        }
    }
}
