package dev.k432.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MinecraftClient.class)
public interface AttackAccessor {
    @Invoker("doAttack")
    boolean k432$attack();
}
