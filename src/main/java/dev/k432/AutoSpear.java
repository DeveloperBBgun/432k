package dev.k432;

import dev.k432.mixin.AttackAccessor;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

final class AutoSpear extends Module {
    private final Slider delay = slider("Delay ticks", 0, 20, 4), range = slider("Range", 2, 4, 4),
            swapTo = toggleSetting("Swap to spear"), swapBack = toggleSetting("Swap back"), mode = modeSetting();
    private boolean lunged;
    private int wait, previous = -1;

    AutoSpear() { super("Auto Spear", "Spear", "Jabs what you look at (own world only)"); }

    private Slider toggleSetting(String label) {
        Slider s = slider(label, 0, 1, 1);
        s.labels = new String[] {"Off", "On"};
        return s;
    }
    private Slider modeSetting() {
        Slider s = slider("Mode", 0, 1, 0);
        s.labels = new String[] {"Attack", "Lunge"};
        return s;
    }
    private static boolean hasLunge(ItemStack stack) {
        return spear(stack) && stack.getEnchantments().getEnchantments().stream().anyMatch(e -> e.getIdAsString().endsWith(":lunge"));
    }
    /** One press: swap to the Lunge spear, jab, swap back, switch off. */
    private void lunge() {
        var inventory = mc.player.getInventory();
        if (lunged) { toggle(); return; }
        if (!hasLunge(mc.player.getMainHandStack())) {
            for (int i = 0; i < 9; i++) {
                if (!hasLunge(inventory.getStack(i))) continue;
                previous = inventory.getSelectedSlot();
                inventory.setSelectedSlot(i);
                return;
            }
            toggle(); // no Lunge spear in the hotbar
        } else if (mc.player.getAttackCooldownProgress(0f) >= 1f) {
            ((AttackAccessor) mc).k432$attack();
            lunged = true;
            wait = 3;
        }
    }
    private static boolean spear(ItemStack stack) {
        return Registries.ITEM.getId(stack.getItem()).getPath().endsWith("_spear");
    }
    private boolean target() {
        var eye = mc.player.getEyePos();
        var end = eye.add(mc.player.getRotationVec(1f).multiply(range.value));
        for (var e : mc.world.getOtherEntities(mc.player, mc.player.getBoundingBox().expand(range.value + 1))) {
            if (e instanceof LivingEntity living && living.isAlive() && e.getBoundingBox().raycast(eye, end).isPresent()
                    && mc.player.canSee(e)) return true;
        }
        return false;
    }

    @Override void tick() {
        // Combat automation runs only when you host the world.
        if (!mc.isIntegratedServerRunning() || mc.currentScreen != null || mc.world == null) return;
        if (wait > 0) { wait--; return; }
        var inventory = mc.player.getInventory();
        if (mode.value == 1) { lunge(); return; }
        if (!target()) { restore(); return; }
        if (!spear(mc.player.getMainHandStack())) {
            if (swapTo.value == 0 || mc.player.isUsingItem()) return;
            for (int i = 0; i < 9; i++) {
                if (!spear(inventory.getStack(i))) continue;
                previous = inventory.getSelectedSlot();
                inventory.setSelectedSlot(i);
                return;
            }
        } else if (!mc.player.isUsingItem() && mc.player.getAttackCooldownProgress(0f) >= 1f) {
            ((AttackAccessor) mc).k432$attack(); // the same code as pressing attack
            wait = delay.value;
        }
    }
    private void restore() {
        if (previous >= 0 && swapBack.value == 1 && mc.player != null) mc.player.getInventory().setSelectedSlot(previous);
        previous = -1;
    }
    @Override void onDisable() { restore(); lunged = false; wait = 0; }
}
