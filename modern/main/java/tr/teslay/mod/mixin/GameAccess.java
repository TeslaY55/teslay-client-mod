package tr.teslay.mod.mixin;

import net.minecraft.client.Minecraft;
//#if MC >= 11500
import net.minecraft.client.multiplayer.ClientLevel;
//#else
import net.minecraft.client.multiplayer.MultiPlayerLevel;
//#endif
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface GameAccess {
    //#if MC < 260100
    @Accessor("cameraEntity")
    void teslay$camera(Entity entity);
    //#endif

    @Invoker("updateLevelInEngines")
    //#if MC >= 11500
    void teslay$show(ClientLevel level);
    //#else
    void teslay$show(MultiPlayerLevel level);
    //#endif
}
