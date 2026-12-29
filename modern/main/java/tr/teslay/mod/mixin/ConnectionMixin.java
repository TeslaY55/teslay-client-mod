package tr.teslay.mod.mixin;

//#if MC < 12002
import io.netty.channel.Channel;
//#endif
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
//#if MC < 12002
import org.spongepowered.asm.mixin.Shadow;
//#endif
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

@Mixin(Connection.class)
abstract class ConnectionMixin {
    //#if MC < 12002
    @Shadow
    private Channel channel;

    /** Minecraft may switch reading back on before it was switched off: such a connection never reads and stays at "Logging in". */
    @Inject(method = "setProtocol", at = @At("TAIL"))
    private void teslay$read(CallbackInfo info) {
        this.channel.read();
    }
    //#endif

    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
    private void teslay$packet(ChannelHandlerContext context, Packet<?> packet, CallbackInfo info) {
        if (Parked.takes((Connection) (Object) this, packet)) {
            info.cancel();
        }
    }
}
