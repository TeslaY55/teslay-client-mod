package tr.teslay.mod.mixin;

import java.util.Arrays;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tr.teslay.mod.TeslayMod;

@Mixin(GameOptions.class)
abstract class OptionsMixin {
    @Shadow public KeyBinding[] allKeys;

    /** Before the saved keys are read, so the player's own choice for this key is read too. */
    @Inject(method = "load", at = @At("HEAD"))
    private void teslay$key(CallbackInfo info) {
        if (!Arrays.asList(this.allKeys).contains(TeslayMod.OPEN)) {
            this.allKeys = Arrays.copyOf(this.allKeys, this.allKeys.length + 1);
            this.allKeys[this.allKeys.length - 1] = TeslayMod.OPEN;
        }
    }
}
