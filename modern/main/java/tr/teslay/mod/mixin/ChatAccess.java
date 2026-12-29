package tr.teslay.mod.mixin;

import java.util.List;
//#if MC >= 260100
import net.minecraft.client.multiplayer.chat.GuiMessage;
//#else
import net.minecraft.client.GuiMessage;
//#endif
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChatComponent.class)
public interface ChatAccess {
    @Accessor("allMessages")
    //#if MC >= 11600 && MC < 11900
    List<GuiMessage<net.minecraft.network.chat.Component>> teslay$messages();
    //#else
    List<GuiMessage> teslay$messages();
    //#endif
}
