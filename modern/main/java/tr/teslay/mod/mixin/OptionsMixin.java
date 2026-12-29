package tr.teslay.mod.mixin;

import java.util.Arrays;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.TeslayMod;

@Mixin(Options.class)
abstract class OptionsMixin {
    @Shadow @Final @Mutable public KeyMapping[] keyMappings;

    /** Before the saved keys are read, so the player's own choice for this key is read too. */
    @Inject(method = "load", at = @At("HEAD"))
    private void teslay$key(CallbackInfo info) {
        if (!Arrays.asList(this.keyMappings).contains(TeslayMod.OPEN)) {
            this.keyMappings = Arrays.copyOf(this.keyMappings, this.keyMappings.length + 1);
            this.keyMappings[this.keyMappings.length - 1] = TeslayMod.OPEN;
        }
    }
}
