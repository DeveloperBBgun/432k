package dev.k432.mixin;

import dev.k432.Modules;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class OutlineMixin {
    @Inject(method = "hasOutline", at = @At("HEAD"), cancellable = true)
    private void k432$outline(Entity e, CallbackInfoReturnable<Boolean> cir) {
        var player = MinecraftClient.getInstance().player;
        if (Modules.ESP.enabled && player != null && e != player && e instanceof PlayerEntity
                && e.distanceTo(player) <= Modules.ESP.range.value) cir.setReturnValue(true);
    }
}
