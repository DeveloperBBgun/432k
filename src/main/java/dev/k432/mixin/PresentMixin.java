package dev.k432.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.k432.ClickGui;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the menu on the finished frame, just before it is shown. */
@Mixin(RenderSystem.class)
public class PresentMixin {
    @Inject(method = "flipFrame", at = @At("HEAD"))
    private static void k432$draw(CallbackInfo ci) {
        if (MinecraftClient.getInstance().currentScreen instanceof ClickGui gui) gui.draw();
    }
}
