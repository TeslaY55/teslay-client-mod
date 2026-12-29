package tr.teslay.mod.mixin;

//#if MC >= 10900
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.hud.BossBarHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BossBarHud.class)
public interface BossAccess {
    @Accessor("field_13306")
    Map<UUID, Object> teslay$events();
}
//#endif
