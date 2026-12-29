package tr.teslay.mod.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tr.teslay.mod.BotsScreen;
import tr.teslay.mod.Drawing;
import tr.teslay.mod.TeslayMod;
import tr.teslay.mod.core.Menu;
//#if MC >= 260100
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#elseif MC >= 12000
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC >= 11600
import com.mojang.blaze3d.vertex.PoseStack;
//#endif
//#if MC >= 12109
import net.minecraft.client.input.MouseButtonEvent;
//#endif

@Mixin(TitleScreen.class)
abstract class TitleMixin extends Screen {
    private TitleMixin(Component title) {
        super(title);
    }

    //#if MC >= 260400
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void teslay$button(GuiGraphicsExtractor graphics, CallbackInfo info) {
        Menu.drawTitleButton(new Drawing(graphics), this.width, graphics.mouseX(), graphics.mouseY());
    }
    //#elseif MC >= 260100
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void teslay$button(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo info) {
        Menu.drawTitleButton(new Drawing(graphics), this.width, mouseX, mouseY);
    }
    //#elseif MC >= 12000
    @Inject(method = "render", at = @At("TAIL"))
    private void teslay$button(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo info) {
        Menu.drawTitleButton(new Drawing(graphics), this.width, mouseX, mouseY);
    }
    //#elseif MC >= 11600
    @Inject(method = "render", at = @At("TAIL"))
    private void teslay$button(PoseStack graphics, int mouseX, int mouseY, float delta, CallbackInfo info) {
        Menu.drawTitleButton(new Drawing(graphics), this.width, mouseX, mouseY);
    }
    //#else
    @Inject(method = "render", at = @At("TAIL"))
    private void teslay$button(int mouseX, int mouseY, float delta, CallbackInfo info) {
        Menu.drawTitleButton(new Drawing(), this.width, mouseX, mouseY);
    }
    //#endif

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    //#if MC >= 12109
    private void teslay$click(MouseButtonEvent event, boolean twice, CallbackInfoReturnable<Boolean> info) {
        teslay$open(event.x(), event.y(), event.button(), info);
    }
    //#else
    private void teslay$click(double x, double y, int button, CallbackInfoReturnable<Boolean> info) {
        teslay$open(x, y, button, info);
    }
    //#endif

    private void teslay$open(double x, double y, int button, CallbackInfoReturnable<Boolean> info) {
        //#if MC >= 11600
        Drawing drawing = new Drawing(null);
        //#else
        Drawing drawing = new Drawing();
        //#endif
        if (button == 0 && Menu.onTitleButton(drawing, this.width, x, y)) {
            TeslayMod.show(new BotsScreen(this));
            info.setReturnValue(true);
        }
    }
}
