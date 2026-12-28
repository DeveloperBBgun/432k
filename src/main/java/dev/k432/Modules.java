package dev.k432;

import java.util.List;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public final class Modules {
    public static final class Sprint extends Module {
        Sprint() { super("Auto Sprint", "Movement", "Sprints while you walk forward"); }
        @Override void tick() {
            if (mc.options.forwardKey.isPressed() && !mc.player.isSneaking() && !mc.player.horizontalCollision
                    && mc.player.getHungerManager().getFoodLevel() > 6) mc.player.setSprinting(true);
        }
    }
    public static final class Totem extends Module {
        final Slider health = slider("Swap at health", 1, 20, 20), delay = slider("Delay (ticks)", 0, 20, 2);
        private int wait;
        Totem() { super("Auto Totem", "Combat", "Moves a totem to your offhand (own world only)"); }
        @Override void tick() {
            // Combat automation runs only when you host the world.
            if (!mc.isIntegratedServerRunning() || mc.player.currentScreenHandler != mc.player.playerScreenHandler) return;
            if (mc.player.getHealth() > health.value || mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) { wait = delay.value; return; }
            if (wait-- > 0) return;
            for (int i = 0; i < 36; i++) {
                if (!mc.player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) continue;
                int slot = i < 9 ? i + 36 : i;
                mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, mc.player);
                wait = delay.value;
                return;
            }
        }
    }
    public static final class PlayerEsp extends Module {
        public final Slider range = slider("Range", 8, 256, 128), red = slider("Red", 0, 255, 168),
                green = slider("Green", 0, 255, 140), blue = slider("Blue", 0, 255, 255);
        PlayerEsp() { super("Player ESP", "Visual", "Outlines other players through walls"); }
        public int color() { return red.value << 16 | green.value << 8 | blue.value; }
    }
    public static final class Hud extends Module {
        final Slider x = slider("X", 0, 1000, 4), y = slider("Y", 0, 600, 4);
        Hud() { super("HUD", "Visual", "FPS, coordinates and active modules"); }
    }

    public static final PlayerEsp ESP = new PlayerEsp();
    public static final Hud HUD = new Hud();
    public static final List<Module> ALL = List.of(new Totem(), ESP, new Sprint(), HUD);
}
