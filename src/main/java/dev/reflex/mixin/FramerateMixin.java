package dev.reflex.mixin;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import dev.reflex.Config;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FramerateLimitTracker.class)
public class FramerateMixin {
    @Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
    private void reflex$background(CallbackInfoReturnable<Integer> cir) {
        Config c = Config.get();
        if (c.limitBackground && !Minecraft.getInstance().isWindowActive()) {
            cir.setReturnValue(Math.min(cir.getReturnValueI(), c.backgroundFps));
        }
    }
}
