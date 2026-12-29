package tr.teslay.mod.mixin;

import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

@Mixin(ChatHud.class)
abstract class ChatMixin {
    @Inject(method = "addMessage(Lnet/minecraft/text/Text;I)V", at = @At("HEAD"), cancellable = true)
    private void teslay$line(Text line, int id, CallbackInfo info) {
        if (Parked.quiet()) {
            Parked.said(line);
            info.cancel();
        }
    }
}
