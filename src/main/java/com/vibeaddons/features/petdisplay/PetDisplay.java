package com.vibeaddons.features.petdisplay;

import com.vibeaddons.VibeAddons;
import com.vibeaddons.core.Category;
import com.vibeaddons.core.Feature;
import com.vibeaddons.core.hud.HudEditorScreen;
import com.vibeaddons.core.hud.HudLayout;
import com.vibeaddons.core.hud.HudPos;
import com.vibeaddons.core.hud.HudStyle;
import com.vibeaddons.core.hud.PosElement;
import com.vibeaddons.core.ui.Fonts;
import com.vibeaddons.core.util.ItemData;
import com.vibeaddons.core.util.Skyblock;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Pet Display: your active SkyBlock pet ("[Lvl 200] Golden Dragon" in its rarity colour) as a movable HUD.
 * Reads the tab list Pet widget, pet chat messages (summon, despawn, Autopet, level up) and the Pets menu.
 */
public final class PetDisplay extends Feature {
   public static final PetDisplay INSTANCE = new PetDisplay();

   private static final Pattern LVL = Pattern.compile("^\\s*\\[Lvl (\\d+)]\\s+(?:\\[[^]]*]\\s+)?(.+?)\\s*$");
   private static final Pattern SUMMON = Pattern.compile("^You summoned your (.+?)!$");
   private static final Pattern DESPAWN = Pattern.compile("^You despawned your (.+?)!$");
   private static final Pattern AUTOPET = Pattern.compile("^Autopet equipped your \\[Lvl (\\d+)] (.+?)! VIEW RULE");
   private static final Pattern LEVEL_UP = Pattern.compile("^Your (.+?) leveled up to level (\\d+)!$");
   private static final String SAMPLE = "§6Golden Dragon";

   private int tick;

   private PetDisplay() {
      super("petdisplay", "Pet Display", "Shows your active pet and its level in a HUD", Category.MISC, false);
   }

   @Override
   public String icon() {
      return "❖";
   }

   @Override
   public int iconColor() {
      return 0xFFFFAA00;
   }

   @Override
   public Screen createSettingsScreen(Screen parent) {
      return new PetDisplayScreen(parent);
   }

   static PetDisplayConfig c() {
      return PetDisplayConfig.get();
   }

   @Override
   public void init() {
      PetDisplayConfig.get();
      HudPos def = new HudPos();
      def.copy(new PetDisplayConfig().pos);
      HudLayout.register(new PosElement(
         "Pet Display", () -> c().pos, def,
         () -> width(label(true)), () -> HudStyle.lineBoxH(),
         g -> draw(g, label(true)),
         () -> c().save(),
         this::isEnabled
      ));
      HudElementRegistry.attachElementAfter(VanillaHudElements.OVERLAY_MESSAGE, VibeAddons.id("pet_display"), (g, delta) -> {
         if (!this.isEnabled()) {
            return;
         }
         Minecraft mc = Minecraft.getInstance();
         PetDisplayConfig c = c();
         if (mc.gui.screen() instanceof HudEditorScreen || c.onlyInSkyblock && !Skyblock.inSkyblock()) {
            return;
         }
         String text = label(false);
         if (text == null) {
            return;
         }
         int w = mc.getWindow().getGuiScaledWidth();
         int h = mc.getWindow().getGuiScaledHeight();
         g.pose().pushMatrix();
         g.pose().translate(c.pos.x(w), c.pos.y(h));
         g.pose().scale(c.pos.scale, c.pos.scale);
         draw(g, text);
         g.pose().popMatrix();
      });
      ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
         if (!overlay && this.isEnabled()) {
            onChat(message);
         }
      });
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         if (!this.isEnabled() || mc.player == null || ++this.tick % 20 != 0) {
            return;
         }
         if (mc.gui.screen() instanceof AbstractContainerScreen<?> s && s.getTitle().getString().startsWith("Pets")) {
            scanMenu(s);
         } else if (Skyblock.inSkyblock()) {
            scanTab(mc);
         }
      });
   }

   /** Text shown, or null when there is nothing to show. */
   private static String label(boolean preview) {
      PetDisplayConfig c = c();
      if (c.petName.isEmpty()) {
         if (preview) {
            return (c.showLevel ? "§7[Lvl 200] " : "") + SAMPLE;
         }
         return c.hideWhenNone ? null : "§7No pet";
      }
      return (c.showLevel && c.petLevel > 0 ? "§7[Lvl " + c.petLevel + "] " : "") + c.petName;
   }

   private static int width(String text) {
      return Fonts.width(Minecraft.getInstance().font, text) + HudStyle.padX() * 2;
   }

   private static void draw(GuiGraphicsExtractor g, String text) {
      PetDisplayConfig c = c();
      int w = width(text);
      int h = HudStyle.lineBoxH();
      HudStyle.box(g, w, h, c.background, c.outline);
      HudStyle.centered(g, Minecraft.getInstance().font, text, w, h, 0xFFFFFFFF);
   }

   private static void set(String name, int level) {
      PetDisplayConfig c = c();
      if (!name.equals(c.petName) || level != c.petLevel) {
         c.petName = name;
         c.petLevel = level;
         c.save();
      }
   }

   /** "§6Golden Dragon" from a formatted line: the last colour code before the name, then the name. */
   private static String colored(String formatted, String name) {
      int at = formatted.indexOf(name.isEmpty() ? " " : name.substring(0, Math.min(3, name.length())));
      String color = "§f";
      for (int i = (at < 0 ? formatted.length() : at) - 2; i >= 0; i--) {
         if (formatted.charAt(i) == '§' && "0123456789abcdef".indexOf(Character.toLowerCase(formatted.charAt(i + 1))) >= 0) {
            color = formatted.substring(i, i + 2);
            break;
         }
      }
      return color + name;
   }

   private static void onChat(Component message) {
      String plain = Skyblock.strip(message.getString()).trim();
      Matcher m;
      if ((m = AUTOPET.matcher(plain)).find()) {
         set(colored(ItemData.formatted(message), m.group(2)), Integer.parseInt(m.group(1)));
      } else if ((m = SUMMON.matcher(plain)).matches()) {
         String name = m.group(1);
         PetDisplayConfig c = c();
         // Keep the known level if it's the same pet.
         set(colored(ItemData.formatted(message), name), Skyblock.strip(c.petName).equals(name) ? c.petLevel : -1);
      } else if ((m = DESPAWN.matcher(plain)).matches()) {
         set("", -1);
      } else if ((m = LEVEL_UP.matcher(plain)).matches()) {
         PetDisplayConfig c = c();
         if (Skyblock.strip(c.petName).equals(m.group(1))) {
            set(c.petName, Integer.parseInt(m.group(2)));
         }
      }
   }

   /** Tab list Pet widget line: " [Lvl 200] Golden Dragon". */
   private static void scanTab(Minecraft mc) {
      if (mc.getConnection() == null) {
         return;
      }
      for (PlayerInfo p : mc.getConnection().getOnlinePlayers()) {
         Component name = p.getTabListDisplayName();
         if (name == null) {
            continue;
         }
         String plain = Skyblock.strip(name.getString());
         if (!plain.contains("[Lvl ")) {
            continue;
         }
         Matcher m = LVL.matcher(plain);
         if (m.matches()) {
            set(colored(ItemData.formatted(name), m.group(2)), Integer.parseInt(m.group(1)));
            return;
         }
      }
   }

   /** Pets menu: the active pet is the one whose lore says "Click to despawn!". */
   private static void scanMenu(AbstractContainerScreen<?> s) {
      for (Slot slot : s.getMenu().slots) {
         ItemStack stack = slot.getItem();
         if (stack.isEmpty()) {
            continue;
         }
         boolean active = false;
         for (String line : ItemData.lore(stack)) {
            if (Skyblock.strip(line).contains("Click to despawn")) {
               active = true;
               break;
            }
         }
         if (active) {
            Component hover = stack.getHoverName();
            Matcher m = LVL.matcher(Skyblock.strip(hover.getString()));
            if (m.matches()) {
               set(colored(ItemData.formatted(hover), m.group(2)), Integer.parseInt(m.group(1)));
            }
            return;
         }
      }
   }
}
