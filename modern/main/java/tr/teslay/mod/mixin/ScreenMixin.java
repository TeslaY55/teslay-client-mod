package tr.teslay.mod.mixin;

//#if MC >= 260200
import net.minecraft.client.gui.Gui;
//#else
import net.minecraft.client.Minecraft;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

/** The waiting game opens nothing on the screen of the bot. */
//#if MC >= 260200
@Mixin(Gui.class)
//#else
@Mixin(Minecraft.class)
//#endif
abstract class ScreenMixin {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void teslay$screen(CallbackInfo info) {
        if (Parked.quiet()) {
            info.cancel();
        }
    }
}
