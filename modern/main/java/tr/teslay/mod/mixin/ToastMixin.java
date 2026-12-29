package tr.teslay.mod.mixin;

//#if MC >= 12103
import net.minecraft.client.gui.components.toasts.ToastManager;
//#else
import net.minecraft.client.gui.components.toasts.ToastComponent;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

//#if MC >= 12103
@Mixin(ToastManager.class)
//#else
@Mixin(ToastComponent.class)
//#endif
abstract class ToastMixin {
    @Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
    private void teslay$toast(CallbackInfo info) {
        if (Parked.quiet()) {
            info.cancel();
        }
    }
}
