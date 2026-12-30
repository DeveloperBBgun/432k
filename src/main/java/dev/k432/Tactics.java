package dev.k432;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;

final class Tactics {
    /** Sprint reset after your own hits: W Tap lets go of forward, S Tap also presses back. */
    static final class Tap extends Basics {
        private final boolean back;
        private final Slider delay = slider("Delay ticks", 0, 5, 0), hold = slider("Hold ticks", 1, 6, 2);
        private int wait = -1, holding;

        Tap(String name, boolean back) {
            super(name, "Combat", back ? "Taps back after a sprint hit" : "Releases forward after a sprint hit");
            this.back = back;
            AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
                if (enabled && player == mc.player && mc.isIntegratedServerRunning() && entity instanceof LivingEntity
                        && player.isSprinting() && holding == 0 && wait < 0) wait = delay.value;
                return ActionResult.PASS;
            });
        }
        @Override void run() {
            if (mc.currentScreen != null) { onDisable(); return; }
            if (holding > 0) {
                if (--holding == 0) restore();
                else press();
            } else if (wait >= 0 && wait-- == 0) {
                holding = hold.value + 1;
                press();
            }
        }
        private void press() {
            mc.options.forwardKey.setPressed(false);
            mc.player.setSprinting(false);
            if (back) mc.options.backKey.setPressed(true);
        }
        /** Puts both keys back to what your fingers are doing. */
        private void restore() {
            sync(mc.options.forwardKey);
            sync(mc.options.backKey);
        }
        private void sync(KeyBinding key) {
            var bound = InputUtil.fromTranslationKey(key.getBoundKeyTranslationKey());
            key.setPressed(bound.getCategory() == InputUtil.Type.KEYSYM && InputUtil.isKeyPressed(mc.getWindow(), bound.getCode()));
        }
        @Override void onDisable() {
            if (holding > 0 && mc.player != null) restore();
            holding = 0;
            wait = -1;
        }
    }

    /** One key press: swap to a Lunge spear, jab straight away, swap back. */
    static final class InstaLunge extends Basics {
        private int previous = -1, ticks;
        InstaLunge() { super("Insta Lunge", "Combat", "Bind a key: swaps, lunges, swaps back"); }
        @Override void run() {
            if (mc.currentScreen != null) return;
            var inventory = mc.player.getInventory();
            if (ticks == 0) {
                for (int i = 0; i < 9; i++) {
                    var stack = inventory.getStack(i);
                    if (stack.getEnchantments().getEnchantments().stream().noneMatch(e -> e.getIdAsString().endsWith(":lunge"))) continue;
                    previous = inventory.getSelectedSlot();
                    inventory.setSelectedSlot(i);
                    ((dev.k432.mixin.AttackAccessor) mc).k432$attack();
                    ticks = 1;
                    return;
                }
                toggle(); // no Lunge spear in the hotbar
            } else if (++ticks > 3) toggle();
        }
        @Override void onDisable() {
            if (previous >= 0 && mc.player != null) mc.player.getInventory().setSelectedSlot(previous);
            previous = -1;
            ticks = 0;
        }
    }
}
