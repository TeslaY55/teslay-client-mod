package tr.teslay.mod.mixin;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.BotsScreen;
import tr.teslay.mod.Drawing;
import tr.teslay.mod.TeslayMod;
import tr.teslay.mod.core.Menu;

@Mixin(TitleScreen.class)
abstract class TitleMixin extends Screen {
    @Inject(method = "render", at = @At("TAIL"))
    private void teslay$button(int mouseX, int mouseY, float delta, CallbackInfo info) {
        Menu.drawTitleButton(new Drawing(), this.width, mouseX, mouseY);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void teslay$click(int x, int y, int button, CallbackInfo info) {
        if (button == 0 && Menu.onTitleButton(new Drawing(), this.width, x, y)) {
            TeslayMod.show(new BotsScreen(this));
            info.cancel();
        }
    }
}
