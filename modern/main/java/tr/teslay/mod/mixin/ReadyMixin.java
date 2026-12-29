package tr.teslay.mod.mixin;

//#if MC >= 12003
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tr.teslay.mod.Parked;

/** The waiting game asks this after a change of world, and nothing of it is drawn. */
@Mixin(LevelRenderer.class)
abstract class ReadyMixin {
    //#if MC >= 12111
    @Inject(method = "isSectionCompiledAndVisible", at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = "isSectionCompiled", at = @At("HEAD"), cancellable = true)
    //#endif
    private void teslay$ready(CallbackInfoReturnable<Boolean> info) {
        if (Parked.quiet()) {
            info.setReturnValue(true);
        }
    }
}
//#endif
