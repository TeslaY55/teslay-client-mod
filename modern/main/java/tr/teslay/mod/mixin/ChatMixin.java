package tr.teslay.mod.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

@Mixin(ChatComponent.class)
abstract class ChatMixin {
    //#if MC >= 260100
    @Inject(method = {"addClientSystemMessage", "addServerSystemMessage", "addPlayerMessage"}, at = @At("HEAD"), cancellable = true)
    //#elseif MC >= 11900
    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;I)V", at = @At("HEAD"), cancellable = true)
    //#endif
    private void teslay$line(CallbackInfo info, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) Component line) {
        if (Parked.quiet()) {
            Parked.said(line);
            info.cancel();
        }
    }
}
