package dev.k432;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;

/** Everything here runs only in worlds you host. */
abstract class Basics extends Module {
    Basics(String name, String category, String description) { super(name, category, description + " (own world only)"); }
    abstract void run();
    @Override void tick() { if (mc.isIntegratedServerRunning() && mc.world != null) run(); }

    static final class Fullbright extends Basics {
        Fullbright() { super("Fullbright", "Visual", "Night vision"); }
        @Override void run() {
            mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
        }
        @Override void onDisable() { if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION); }
    }
    static final class Sprint extends Basics {
        Sprint() { super("Sprint", "Movement", "Sprints whenever you move forward"); }
        @Override void run() {
            if (mc.options.forwardKey.isPressed() && !mc.player.isSneaking() && mc.player.getHungerManager().getFoodLevel() > 6)
                mc.player.setSprinting(true);
        }
    }
    static final class AutoWalk extends Basics {
        private boolean holding;
        AutoWalk() { super("Auto Walk", "Misc", "Walks forward"); }
        @Override void run() {
            if (mc.currentScreen != null) return;
            mc.options.forwardKey.setPressed(true);
            holding = true;
        }
        @Override void onDisable() { if (holding) mc.options.forwardKey.setPressed(false); holding = false; }
    }
    static final class Respawn extends Basics {
        private final Slider delay = slider("Delay ticks", 0, 100, 10);
        private int wait;
        Respawn() { super("Auto Respawn", "Misc", "Respawns for you"); }
        @Override void run() {
            if (!mc.player.isDead()) { wait = delay.value; return; }
            if (wait-- > 0) return;
            mc.player.requestRespawn();
            mc.setScreen(null);
            wait = delay.value;
        }
    }
    static final class Parkour extends Basics {
        private final Slider edge = slider("Edge distance %", 1, 30, 10);
        Parkour() { super("Parkour", "Movement", "Jumps at block edges"); }
        @Override void run() {
            if (!mc.player.isOnGround() || mc.player.isSneaking() || mc.currentScreen != null) return;
            double in = edge.value / 100.0;
            if (mc.world.isSpaceEmpty(mc.player, mc.player.getBoundingBox().offset(0, -0.5, 0).expand(-in, 0, -in))) mc.player.jump();
        }
    }
}
