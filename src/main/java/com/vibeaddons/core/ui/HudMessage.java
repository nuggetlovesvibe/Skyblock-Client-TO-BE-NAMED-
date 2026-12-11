package com.vibeaddons.core.ui;

import com.vibeaddons.VibeAddons;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

/**
 * Short on-screen message drawn just above the action bar, so Hypixel's health/defense/mana line
 * (which constantly overwrites the action bar) can't replace it. Use instead of sendOverlayMessage.
 */
public final class HudMessage {
   private static final long FADE_MS = 400L;
   private static volatile String text;
   private static volatile long shownAt;
   private static volatile long duration;

   private HudMessage() {
   }

   public static void show(String message) {
      show(message, 4000L);
   }

   public static void show(String message, long durationMs) {
      text = message;
      duration = durationMs;
      shownAt = System.currentTimeMillis();
   }

   public static void register() {
      HudElementRegistry.attachElementAfter(VanillaHudElements.OVERLAY_MESSAGE, VibeAddons.id("hud_message"), (g, delta) -> {
         String t = text;
         if (t == null) {
            return;
         }
         long age = System.currentTimeMillis() - shownAt;
         if (age > duration) {
            text = null;
            return;
         }
         float a = Math.min(1.0F, Math.min(age, duration - age) / (float)FADE_MS);
         int alpha = Math.max(8, Math.round(a * 255.0F));
         Minecraft mc = Minecraft.getInstance();
         Font font = mc.font;
         int w = mc.getWindow().getGuiScaledWidth();
         int h = mc.getWindow().getGuiScaledHeight();
         // Vanilla's action bar sits at h - 68; go one line above it, clear of Hypixel's stats line.
         int y = h - 68 - 14;
         int tw = font.width(t);
         int x = (w - tw) / 2;
         Draw.roundFill(g, x - 5, y - 3, tw + 10, 14, 3, (Math.round(a * 0x90) << 24));
         g.text(font, t, x, y, alpha << 24 | 0xFFFFFF, true);
      });
   }
}
