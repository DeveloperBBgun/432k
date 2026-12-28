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
        Hud() { super("Coordinates", "Visual", "FPS, coordinates and active modules"); }
    }

    /** Menu only: saves its state and settings but does nothing in game yet. */
    static final class Soon extends Module {
        Soon(String c, String n, String d) {
            super(n, c, d); real = false;
            switch (n) {
                case "Aim Assist" -> { slider("Speed", 1, 10, 4); slider("Range", 1, 8, 4); slider("FOV", 10, 180, 90); slider("Target mode", 0, 1, 0); }
                case "Kill Aura" -> { slider("Range", 1, 6, 3); slider("CPS", 1, 20, 10); slider("Rotation", 0, 1, 0); slider("Target selection", 0, 1, 0); }
                case "Auto Crystal" -> { slider("Placement delay", 0, 20, 2); slider("Break delay", 0, 20, 2); slider("Range", 1, 6, 4); }
                case "Velocity" -> { slider("Horizontal", 0, 100, 80); slider("Vertical", 0, 100, 100); slider("Chance", 0, 100, 100); }
                case "Fullbright" -> slider("Brightness", 1, 10, 10);
                case "Sprint" -> { slider("Mode", 0, 1, 0); slider("Keep sprinting", 0, 1, 1); }
                default -> { slider("Delay", 0, 20, 2); slider("Range", 1, 16, 4); }
            }
        }
    }

    public static final PlayerEsp ESP = new PlayerEsp();
    public static final Hud HUD = new Hud();
    private static final String DATA = "Combat:Aim Assist:Aims at targets|Combat:Anchor Exploder:Explodes respawn anchors for you|Combat:Anchor Macro:Places and explodes anchors|Combat:Anchor Placer:Places respawn anchors for you|Combat:Anti Action:Prevents actions that interrupt PvP|Combat:Anti Bot:Filters out bots|Combat:Auto Cart:Places minecarts for cart combat|Combat:Auto Crystal:Places and explodes crystals|Combat:Auto Drain:Collects water or lava with a bucket|Combat:Auto Elytra:Equips an elytra and rockets|Combat:Auto Hit Crystal:Hits crystals in sync with damage|Combat:Auto Shield:Blocks with your shield in combat|Combat:Auto Totem:Keeps a totem in your offhand|Combat:Auto Weapon:Picks your best weapon|Combat:Criticals:Times hits for critical damage|Combat:Hitboxes:Changes target hitbox size|Combat:Kill Aura:Attacks nearby targets|Combat:Knockback:Tunes knockback you deal|Combat:Multi Task:Use items while attacking|Combat:No Swing:Hides the swing animation|Combat:Reach:Changes attack distance|Combat:Shield Breaker:Switches to an axe against shields|Combat:Smart Aim:Chooses the best aim point|Combat:Trigger Bot:Attacks what you look at|Combat:Velocity:Changes knockback you take|Combat:Weapon Switch:Swaps weapons on demand|Combat:Target HUD:Shows target details|Combat:Combat Info:Shows combat statistics|Combat:Anti Knockback:Reduces pushback|Mace:Auto Mace:Swings the mace for you|Mace:Mace Swap:Swaps to your mace|Mace:Mace Assist:Helps line up smashes|Mace:Mace Target:Selects a smash target|Mace:Mace Cooldown:Shows attack cooldown|Mace:Auto Smash:Times smash attacks|Mace:Mace Tracker:Tracks your target while falling|Mace:Fall Damage:Shows fall height|Mace:Smash Prediction:Predicts smash damage|Mace:Mace Range:Shows mace range|Mace:Mace Criticals:Times critical smashes|Mace:Mace HUD:Displays mace information|Misc:Anti Hunger:Slows hunger loss|Misc:Anti AFK:Keeps you active|Misc:Auto Eat:Eats when hungry|Misc:Auto Fish:Reels in and recasts|Misc:Auto Respawn:Respawns instantly|Misc:Auto Tool:Picks the right tool|Misc:Auto Walk:Walks forward|Misc:Fast Place:Places blocks faster|Misc:Fast Break:Breaks blocks faster|Misc:Inventory Move:Move with inventory open|Misc:Item Scroller:Moves items by scrolling|Misc:Middle Click:Adds middle click actions|Misc:No Delay:Removes use delay|Misc:No Rotate:Keeps your view direction|Misc:No Pumpkin:Hides the pumpkin overlay|Misc:No Fire:Hides the fire overlay|Misc:Packet Control:Controls packet options|Misc:Ping Display:Shows ping|Misc:FPS Display:Shows frame rate|Misc:CPS Display:Shows clicks per second|Misc:Server Info:Shows server details|Misc:Timer:Changes game timer|Misc:Zoom:Zooms your view|Misc:World Time:Sets visual time of day|Movement:Sprint:Sprint options|Movement:Auto Sprint:Sprints automatically|Movement:Step:Steps up blocks|Movement:Safe Walk:Stops you walking off edges|Movement:Speed:Changes movement speed|Movement:High Jump:Jumps higher|Movement:Flight:Lets you fly|Movement:Jesus:Walk on water|Movement:No Fall:Prevents fall damage|Movement:Parkour:Jumps at block edges|Movement:Movement HUD:Shows your speed|Spear:Auto Spear:Uses the spear for you|Spear:Spear Assist:Helps aim spear attacks|Spear:Spear Tracker:Tracks spear targets|Spear:Spear HUD:Displays spear information|Visual:Fullbright:Brightens dark areas|Visual:ESP:Highlights objects|Visual:Player ESP:Highlights players|Visual:Entity ESP:Highlights entities|Visual:Tracers:Draws lines to targets|Visual:Nametags:Improves name labels|Visual:Item ESP:Highlights dropped items|Visual:Chest ESP:Highlights chests|Visual:Block ESP:Highlights chosen blocks|Visual:X-Ray:Shows chosen ores|Visual:Freecam:Detaches the camera|Visual:HUD Editor:Arranges HUD elements|Visual:Armor HUD:Shows armor durability|Visual:Potion HUD:Shows effects|Visual:Coordinates:Shows your position|Visual:Direction HUD:Shows facing direction|Visual:Keystrokes:Shows pressed keys|Visual:Crosshair:Customizes crosshair|Visual:Hit Color:Colors damaged entities|Visual:Damage Indicator:Shows damage dealt|Visual:Target Indicator:Marks your target|Visual:Notifications:Shows module alerts|Visual:Custom Sky:Changes sky color";
    public static final List<Module> ALL = build();

    private static List<Module> build() {
        Module[] real = {new Totem(), ESP, new Sprint(), HUD};
        var list = new java.util.ArrayList<Module>();
        for (String entry : DATA.split("\\|")) {
            String[] p = entry.split(":");
            Module made = null;
            for (Module r : real) if (r.name.equals(p[1])) made = r;
            list.add(made != null ? made : new Soon(p[0], p[1], p[2]));
        }
        return List.copyOf(list);
    }
}
