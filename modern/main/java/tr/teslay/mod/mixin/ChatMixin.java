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
    @Inject(method = "addMessage", at = @At("HEAD"), cancellable = true)
    private void teslay$line(Component line, net.minecraft.network.chat.MessageSignature signature, net.minecraft.client.multiplayer.chat.GuiMessageSource source, net.minecraft.client.multiplayer.chat.GuiMessageTag tag, CallbackInfo info) {
    //#elseif MC >= 11900
    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V", at = @At("HEAD"), cancellable = true)
    private void teslay$line(Component line, net.minecraft.network.chat.MessageSignature signature, net.minecraft.client.GuiMessageTag tag, CallbackInfo info) {
    //#else
    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;I)V", at = @At("HEAD"), cancellable = true)
    private void teslay$line(Component line, int id, CallbackInfo info) {
    //#endif
        if (Parked.quiet()) {
            Parked.said(line);
            info.cancel();
        }
    }
}
