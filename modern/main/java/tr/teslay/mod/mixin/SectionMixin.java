package tr.teslay.mod.mixin;

//#if MC >= 260200
import net.minecraft.client.renderer.extract.LevelExtractor;
//#else
import net.minecraft.client.renderer.LevelRenderer;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.Parked;

//#if MC >= 260200
@Mixin(LevelExtractor.class)
//#else
@Mixin(LevelRenderer.class)
//#endif
abstract class SectionMixin {
    //#if MC >= 260300
    @Inject(method = {"setSectionDirty(IIIZ)V", "queueTransientBlock"}, at = @At("HEAD"), cancellable = true)
    //#elseif MC >= 260200
    @Inject(method = "setSectionDirty(IIIZ)V", at = @At("HEAD"), cancellable = true)
    //#elseif MC >= 12103
    @Inject(method = {"setSectionDirty(IIIZ)V", "destroyBlockProgress", "onChunkReadyToRender", "onSectionBecomingNonEmpty"}, at = @At("HEAD"), cancellable = true)
    //#elseif MC >= 12004
    @Inject(method = {"setSectionDirty(IIIZ)V", "destroyBlockProgress", "onChunkLoaded"}, at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = {"setSectionDirty(IIIZ)V", "destroyBlockProgress"}, at = @At("HEAD"), cancellable = true)
    //#endif
    private void teslay$section(CallbackInfo info) {
        if (Parked.quiet()) {
            info.cancel();
        }
    }
}
