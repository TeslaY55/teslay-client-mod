package tr.teslay.mod.mixin;

import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerTabOverlay.class)
public interface TabAccess {
    @Accessor("header")
    Component teslay$header();

    @Accessor("header")
    void teslay$header(Component text);

    @Accessor("footer")
    Component teslay$footer();

    @Accessor("footer")
    void teslay$footer(Component text);
}
