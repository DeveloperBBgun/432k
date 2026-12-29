package dev.k432;

/** Starting settings for the menu-only modules. */
final class Settings {
    private static final String TABLE = """
Aim Assist=Speed:1:10:3;Range:3:8:4;FOV:10:180:60;Target:Closest|Lowest health|Crosshair;Require click!
Anchor Exploder=Delay ticks:0:10:2;Range:1:6:4;Self damage limit:0:20:6
Anchor Macro=Place delay:0:10:2;Charge delay:0:10:2;Explode delay:0:10:3;Swap back!
Anchor Placer=Delay ticks:0:10:2;Range:1:6:4;Require click!
Anti Action=Block containers!;Block eating?;Only with weapon!
Anti Bot=Min age ticks:0:100:40;Check tab list!;Ignore invisible?
Auto Cart=Delay ticks:0:10:2;Range:1:5:3;Swap back!
Auto Crystal=Place delay:0:20:2;Break delay:0:20:2;Range:1:6:4;Self damage limit:0:20:6;Swap back!
Auto Drain=Delay ticks:0:20:4;Fluid:Both|Water|Lava;Swap back!
Auto Elytra=Delay ticks:0:20:3;Use rockets!;Restore chestplate!
Auto Hit Crystal=Hit delay:0:10:1;Range:1:6:4;Sync damage!
Auto Shield=Range:1:8:4;Hold ticks:1:40:10;Face attacker only!
Auto Weapon=Weapon:Sword|Axe|Best damage;Delay ticks:0:10:1;Swap back?
Criticals=Mode:Jump timing|Fall only;Only with weapon!
Hitboxes=Expand %:0:100:10;Players only!
Kill Aura=Range:1:6:3;CPS:1:20:10;Rotation:Smooth|Instant;Target:Closest|Lowest health;Players only!
Knockback=Strength %:0:200:100;Sprint hits only!
Multi Task=While eating!;While blocking?
No Swing=Hand:Both|Main|Off
Reach=Attack range:3:6:3;Block range:4:6:4
Shield Breaker=Delay ticks:0:10:2;Swap back!
Smart Aim=Aim point:Body|Head|Nearest;Speed:1:10:4;FOV:10:180:60
Trigger Bot=Delay ticks:0:20:2;Random ticks:0:5:2;Wait for cooldown!
Velocity=Horizontal %:0:100:80;Vertical %:0:100:100;Chance %:0:100:100
Weapon Switch=Delay ticks:0:10:1;Order:Sword first|Axe first;Swap back!
Target HUD=Scale %:50:200:100;Show health!;Show armor!;Position:Center|Left|Right
Combat Info=Scale %:50:200:100;Show CPS!;Show reach!;Show combo!
Anti Knockback=Reduction %:0:100:50;Only in combat!
Auto Mace=Min fall height:2:30:6;Target range:1:6:3;Axe slot delay ms:0:500:100;Shield break wait ms:0:500:100;Mace swap delay ms:0:500:100;Attack delay ms:0:500:100;Stun Slam:Off|On;Require blocking target!;Swap back!
Mace Swap=Delay ticks:0:10:1;Swap back!;Min fall:2:20:3
Mace Assist=Aim speed:1:10:4;FOV:10:180:60
Mace Target=Priority:Closest|Lowest health|Crosshair;Range:3:32:16
Mace Cooldown=Style:Bar|Circle|Text;Scale %:50:200:100
Auto Smash=Min fall:2:30:5;Range:1:6:3;Require click!
Mace Tracker=Range:8:128:64;Show distance!
Fall Damage=Warn height:3:50:10;Show in blocks!
Smash Prediction=Show damage!;Count enchants!;Scale %:50:200:100
Mace Range=Opacity %:10:100:60;Show circle!
Mace Criticals=Min fall:2:10:2;Wait for cooldown!
Mace HUD=Scale %:50:200:100;Show fall height!;Show cooldown!
Anti Hunger=Stop sprint below:0:20:8;Only walking!
Anti AFK=Interval seconds:5:300:60;Action:Jump|Turn|Swing
Auto Eat=Hunger level:1:19:14;Health level:1:20:10;Skip rare food!;Swap back!
Auto Fish=Reel delay:0:40:5;Recast delay:5:60:20;Keep rod safe!
Auto Respawn=Delay ticks:0:100:10;Show death spot!
Auto Tool=Delay ticks:0:10:0;Swap back!;Protect low durability!
Auto Walk=Direction:Forward|Back|Left|Right;Auto jump!
Fast Place=Delay ticks:0:4:1;Blocks only!
Fast Break=Break delay:0:5:1;Speed %:100:200:120
Inventory Move=Allow jump!;Allow sneak?;Arrow key look!
Item Scroller=Delay ms:0:200:40;Shift scroll!
Middle Click=Action:Throw pearl|Use rocket|Mark player;Swap back!
No Delay=Jumping!;Using items?
No Rotate=Keep yaw!;Keep pitch!
No Pumpkin=Keep crosshair!
No Fire=Overlay opacity %:0:100:20
Packet Control=Log packets?;Show rate!
Ping Display=Scale %:50:200:100;Colour by ping!
FPS Display=Scale %:50:200:100;Show minimum?
CPS Display=Scale %:50:200:100;Buttons:Both|Left|Right
Server Info=Show address?;Show TPS!;Scale %:50:200:100
Timer=Speed %:50:200:100
Zoom=Zoom level:2:10:4;Smooth!;Scroll to adjust!
World Time=Time of day:0:24000:6000
Sprint=Mode:Forward|Any direction;Keep sprinting!
Step=Height half blocks:1:4:2;Only on ground!
Safe Walk=Edge margin %:0:50:20;Only with blocks?
Speed=Multiplier %:100:200:120;Only on ground!
High Jump=Height %:100:300:150;Only while sneaking?
Flight=Horizontal speed:1:10:3;Vertical speed:1:10:2;Mode:Creative|Glide
Jesus=Mode:Solid|Bob;Sneak to sink!
No Fall=Trigger height:2:20:3;Method:Water bucket|Sneak
Parkour=Edge distance %:1:30:10;Disable when sneaking!
Movement HUD=Unit:Blocks per second|Km per hour;Scale %:50:200:100
Auto Spear=Delay ticks:0:20:4;Range:2:8:4;Swap back!
Spear Assist=Aim speed:1:10:4;Range:2:8:5;FOV:10:180:60
Spear Tracker=Range:8:128:64;Show distance!
Spear HUD=Scale %:50:200:100;Show charge!
Fullbright=Brightness:1:10:10;Night vision?
ESP=Range:16:256:128;Line width:1:5:2;Style:Box|Outline|Fill
Entity ESP=Range:16:256:96;Hostile!;Passive?;Style:Outline|Box
Tracers=Range:16:256:128;Line width:1:5:1;Origin:Crosshair|Feet
Nametags=Scale %:50:200:100;Show health!;Show armor!;Show distance?
Item ESP=Range:8:128:48;Show names!;Rare only?
Chest ESP=Range:16:256:96;Double chests!;Shulkers!;Barrels!
Block ESP=Range:8:128:48;Block:Diamond|Debris|Spawner|Portal
X-Ray=Opacity %:0:100:20;Diamonds!;Debris!;Other ores?
Freecam=Speed:1:10:3;Stop on damage!
HUD Editor=Snap to grid!;Grid size:2:32:8
Armor HUD=Scale %:50:200:100;Durability:Percent|Number|Bar
Potion HUD=Scale %:50:200:100;Show timers!
Direction HUD=Scale %:50:200:100;Style:Compass|Letters
Keystrokes=Scale %:50:200:100;Opacity %:10:100:70;Show mouse!
Crosshair=Size:1:20:5;Gap:0:10:2;Thickness:1:5:1;Style:Cross|Dot|Circle
Hit Color=Red:0:255:255;Green:0:255:60;Blue:0:255:60;Opacity %:0:100:40
Damage Indicator=Duration seconds:1:5:2;Scale %:50:200:100
Target Indicator=Style:Ring|Box|Arrow;Spin speed:0:10:3
Notifications=Duration seconds:1:10:3;Position:Top right|Bottom right;Sound?
Custom Sky=Red:0:255:20;Green:0:255:24;Blue:0:255:48
""";

    static void apply(Module m) {
        for (String line : TABLE.split("\n")) {
            if (!line.startsWith(m.name + "=")) continue;
            for (String spec : line.substring(m.name.length() + 1).split(";")) {
                String[] p = spec.split(":");
                if (p.length == 4) m.slider(p[0], Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
                else if (p.length == 2) choice(m, p[0], p[1].split("\\|"));
                else choice(m, spec.substring(0, spec.length() - 1), new String[] {"Off", "On"}).value = spec.endsWith("!") ? 1 : 0;
            }
        }
    }
    private static Module.Slider choice(Module m, String name, String[] labels) {
        Module.Slider s = m.slider(name, 0, labels.length - 1, 0);
        s.labels = labels;
        return s;
    }
}
