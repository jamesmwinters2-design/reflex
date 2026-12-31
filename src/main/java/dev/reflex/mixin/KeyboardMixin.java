package dev.reflex.mixin;

import dev.reflex.*;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class KeyboardMixin {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void reflex$menuKey(long window, int action, KeyEvent event, CallbackInfo ci) {
        // action 1 = press; repeats (2) and releases (0) are ignored
        if (action != 1 || event.key() != Config.get().menuKey) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null && mc.player != null) {
            mc.setScreen(new ReflexScreen());
            ci.cancel();
        } else if (mc.screen instanceof ReflexScreen menu && !menu.isBinding()) {
            menu.onClose();
            ci.cancel();
        } else if (mc.screen instanceof HudEditScreen) {
            mc.setScreen(null);
            ci.cancel();
        }
    }
}
