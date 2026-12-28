package dev.k432.mixin;

import dev.k432.Modules;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class ColorMixin {
    @Inject(method = "getTeamColorValue", at = @At("HEAD"), cancellable = true)
    private void k432$color(CallbackInfoReturnable<Integer> cir) {
        if (Modules.ESP.enabled && (Object) this instanceof PlayerEntity) cir.setReturnValue(Modules.ESP.color());
    }
}
