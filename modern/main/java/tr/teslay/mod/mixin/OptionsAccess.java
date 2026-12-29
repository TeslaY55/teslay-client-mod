package tr.teslay.mod.mixin;

//#if MC >= 11800
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Options.class)
public interface OptionsAccess {
    @Accessor("serverRenderDistance")
    int teslay$distance();

    @Accessor("serverRenderDistance")
    void teslay$distance(int distance);
}
//#endif
