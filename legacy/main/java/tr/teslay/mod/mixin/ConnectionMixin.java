package tr.teslay.mod.mixin;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

@Mixin(ClientConnection.class)
abstract class ConnectionMixin {
    @Shadow
    private Channel channel;

    /** Minecraft may switch reading back on before it was switched off: such a connection never reads and stays at "Logging in". */
    @Inject(method = "setState", at = @At("TAIL"))
    private void teslay$read(CallbackInfo info) {
        this.channel.read();
    }

    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void teslay$packet(ChannelHandlerContext context, Packet<?> packet, CallbackInfo info) {
        if (Parked.takes((ClientConnection) (Object) this, packet)) {
            info.cancel();
        }
    }
}
