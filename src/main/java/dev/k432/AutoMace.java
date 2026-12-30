package dev.k432;

import net.minecraft.entity.LivingEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

/** While you fall onto something in your crosshair: swap to the mace, smash, swap back. */
final class AutoMace extends Basics {
    private final Slider fall = slider("Min fall blocks", 2, 20, 3), swapBack = slider("Swap back", 0, 1, 1),
            stunSlam = slider("Stun slam", 0, 1, 1);
    private boolean stunned;
    private int previous = -1, restoreIn;

    AutoMace() { super("Auto Mace", "Mace", "Smashes what you fall onto"); swapBack.labels = stunSlam.labels = new String[] {"Off", "On"}; }

    @Override void run() {
        var inventory = mc.player.getInventory();
        // landed after the axe hit without a smash: put the old item back
        if (restoreIn == 0 && previous >= 0 && mc.player.isOnGround()) onDisable();
        if (restoreIn > 0 && --restoreIn == 0) onDisable();
        if (restoreIn > 0 || mc.currentScreen != null || mc.player.isUsingItem() || mc.player.fallDistance < fall.value) return;
        // crosshairTarget only holds an entity that is within your normal reach
        if (!(mc.crosshairTarget instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target) || !target.isAlive()) return;
        if (stunSlam.value == 1 && !stunned && target.isBlocking()) {
            for (int i = 0; i < 9; i++) {
                if (!(inventory.getStack(i).getItem() instanceof AxeItem)) continue;
                if (previous < 0) previous = inventory.getSelectedSlot();
                inventory.setSelectedSlot(i);
                mc.interactionManager.attackEntity(mc.player, target); // disables the shield
                mc.player.swingHand(Hand.MAIN_HAND);
                stunned = true;
                return; // the mace follows on the next tick
            }
        }
        if (!mc.player.getMainHandStack().isOf(Items.MACE)) {
            int slot = -1;
            for (int i = 0; i < 9 && slot < 0; i++) if (inventory.getStack(i).isOf(Items.MACE)) slot = i;
            if (slot < 0) return;
            if (previous < 0) previous = inventory.getSelectedSlot();
            inventory.setSelectedSlot(slot);
        }
        mc.interactionManager.attackEntity(mc.player, target); // also sends the slot change
        mc.player.swingHand(Hand.MAIN_HAND);
        restoreIn = 4;
    }
    @Override void onDisable() {
        if (previous >= 0 && swapBack.value == 1 && mc.player != null) mc.player.getInventory().setSelectedSlot(previous);
        previous = -1;
        restoreIn = 0;
        stunned = false;
    }
}
