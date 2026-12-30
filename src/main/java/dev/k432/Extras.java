package dev.k432;

import java.util.function.Supplier;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

final class Extras {
    /** A one-line readout in the top right corner. */
    static final class Info extends Module {
        final Supplier<String> line;
        Info(String name, String category, String description, Supplier<String> line) {
            super(name, category, description);
            this.line = line;
        }
    }

    private static LivingEntity looking() {
        return Module.mc.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity e && e.isAlive() ? e : null;
    }
    private static String left(EquipmentSlot slot) {
        var stack = Module.mc.player.getEquippedStack(slot);
        return stack.isDamageable() ? "" + (stack.getMaxDamage() - stack.getDamage()) : "-";
    }
    private static String recharge() { return (int) (Module.mc.player.getAttackCooldownProgress(0f) * 100) + "%"; }

    static Module[] info() {
        var mc = Module.mc;
        return new Module[] {
            new Info("FPS Display", "Misc", "Shows frame rate", () -> "FPS " + mc.getCurrentFps()),
            new Info("Ping Display", "Misc", "Shows your ping", () -> {
                var entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
                return "Ping " + (entry == null ? "-" : entry.getLatency() + " ms");
            }),
            new Info("Server Info", "Misc", "Shows where you are playing", () ->
                    mc.getCurrentServerEntry() == null ? "Your own world" : mc.getCurrentServerEntry().address),
            new Info("Direction HUD", "Visual", "Shows facing direction", () -> "Facing " + mc.player.getHorizontalFacing().asString()),
            new Info("Armor HUD", "Visual", "Shows armor durability", () -> "Armor " + left(EquipmentSlot.HEAD) + " / "
                    + left(EquipmentSlot.CHEST) + " / " + left(EquipmentSlot.LEGS) + " / " + left(EquipmentSlot.FEET)),
            new Info("Potion HUD", "Visual", "Shows effects and seconds left", () -> String.join(", ", mc.player.getStatusEffects().stream()
                    .map(e -> e.getEffectType().value().getName().getString() + " " + e.getDuration() / 20 + "s").toList())),
            new Info("Keystrokes", "Visual", "Shows pressed keys", () -> "Keys "
                    + (mc.options.forwardKey.isPressed() ? "W " : "") + (mc.options.leftKey.isPressed() ? "A " : "")
                    + (mc.options.backKey.isPressed() ? "S " : "") + (mc.options.rightKey.isPressed() ? "D " : "")
                    + (mc.options.jumpKey.isPressed() ? "Space" : "")),
            new Info("Movement HUD", "Movement", "Shows your speed", () -> String.format("Speed %.1f blocks/s",
                    Math.hypot(mc.player.getX() - mc.player.lastX, mc.player.getZ() - mc.player.lastZ) * 20)),
            new Info("Fall Damage", "Mace", "Shows fall height", () -> String.format("Falling %.1f blocks", (double) mc.player.fallDistance)),
            new Info("Mace Cooldown", "Mace", "Shows attack recharge", () -> "Recharge " + recharge()),
            new Info("Spear HUD", "Spear", "Shows attack recharge for spears", () -> "Spear " + recharge()),
            new Info("Target HUD", "Combat", "Target health (own world only)", () -> {
                var t = mc.isIntegratedServerRunning() ? looking() : null;
                return t == null ? "" : t.getName().getString() + " " + Math.round(t.getHealth()) + " HP, armor " + t.getArmor();
            }),
        };
    }

    static final class TriggerBot extends Basics {
        private final Slider delay = slider("Delay ticks", 0, 20, 2), players = slider("Players too", 0, 1, 0);
        private int wait;
        TriggerBot() { super("Trigger Bot", "Combat", "Attacks what you look at"); players.labels = new String[] {"Off", "On"}; }
        @Override void run() {
            var t = looking();
            if (t == null || mc.currentScreen != null || (t instanceof PlayerEntity && players.value == 0)
                    || mc.player.isUsingItem() || mc.player.getAttackCooldownProgress(0f) < 1f) { wait = delay.value; return; }
            if (wait-- > 0) return;
            mc.interactionManager.attackEntity(mc.player, t);
            mc.player.swingHand(Hand.MAIN_HAND);
        }
    }
    static final class AutoTool extends Basics {
        AutoTool() { super("Auto Tool", "Misc", "Picks your fastest tool"); }
        @Override void run() {
            if (!mc.options.attackKey.isPressed() || !(mc.crosshairTarget instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
            var state = mc.world.getBlockState(hit.getBlockPos());
            var inventory = mc.player.getInventory();
            int best = inventory.getSelectedSlot();
            for (int i = 0; i < 9; i++)
                if (inventory.getStack(i).getMiningSpeedMultiplier(state) > inventory.getStack(best).getMiningSpeedMultiplier(state)) best = i;
            inventory.setSelectedSlot(best);
        }
    }
    static final class AutoEat extends Basics {
        private final Slider hunger = slider("Eat at hunger", 1, 19, 14);
        private boolean eating;
        AutoEat() { super("Auto Eat", "Misc", "Eats food from your hotbar"); }
        @Override void run() {
            if (mc.currentScreen != null || mc.player.getHungerManager().getFoodLevel() > hunger.value) { onDisable(); return; }
            var inventory = mc.player.getInventory();
            if (!mc.player.getMainHandStack().contains(DataComponentTypes.FOOD)) {
                onDisable();
                for (int i = 0; i < 9; i++)
                    if (inventory.getStack(i).contains(DataComponentTypes.FOOD)) { inventory.setSelectedSlot(i); return; }
                return;
            }
            mc.options.useKey.setPressed(true);
            eating = true;
        }
        @Override void onDisable() { if (eating) mc.options.useKey.setPressed(false); eating = false; }
    }
    static final class AutoFish extends Basics {
        private int recast = -1, wait;
        AutoFish() { super("Auto Fish", "Misc", "Reels in and casts again"); }
        @Override void run() {
            if (mc.currentScreen != null || !mc.player.getMainHandStack().isOf(net.minecraft.item.Items.FISHING_ROD)) return;
            if (wait > 0) { wait--; return; }
            var hook = mc.player.fishHook;
            boolean bite = hook != null && hook.isTouchingWater() && hook.getVelocity().y < -0.2;
            if (bite || (recast == 0 && hook == null)) {
                mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                recast = bite ? 20 : -1;
                wait = bite ? 0 : 40;
            }
            if (recast > 0) recast--;
        }
    }
    static final class AntiAfk extends Basics {
        private final Slider seconds = slider("Interval seconds", 5, 300, 60);
        private int ticks;
        AntiAfk() { super("Anti AFK", "Misc", "Jumps now and then"); }
        @Override void run() {
            if (++ticks < seconds.value * 20 || !mc.player.isOnGround()) return;
            mc.player.jump();
            ticks = 0;
        }
    }
}
