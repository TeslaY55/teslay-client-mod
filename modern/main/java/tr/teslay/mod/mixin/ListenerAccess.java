package tr.teslay.mod.mixin;

//#if MC < 12002
//#if MC >= 11500
import net.minecraft.client.multiplayer.ClientLevel;
//#else
import net.minecraft.client.multiplayer.MultiPlayerLevel;
//#endif
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientPacketListener.class)
public interface ListenerAccess {
    @Accessor("level")
    //#if MC >= 11500
    void teslay$level(ClientLevel level);
    //#else
    void teslay$level(MultiPlayerLevel level);
    //#endif
}
//#endif
