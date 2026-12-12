package com.vibeaddons.core.hud;

import com.vibeaddons.core.ui.Draw;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shared look for overlay HUDs: dark translucent rounded box with a soft light outline. */
public final class HudStyle {
   public static final int PAD_X = 6;
   public static final int PAD_Y = 5;
   public static final int RADIUS = 4;

   private HudStyle() {
   }

   /** Draws the box. {@code opacity} is 0-100 for the fill; the outline fades with it. */
   public static void box(GuiGraphicsExtractor g, int w, int h, int opacity, boolean outline) {
      int a = Math.max(0, Math.min(100, opacity));
      Draw.roundFill(g, 0, 0, w, h, RADIUS, Math.round(a * 2.0F) << 24 | 0x101014);
      if (outline) {
         Draw.roundOutline(g, 0, 0, w, h, RADIUS, Math.round(40 + a * 0.6F) << 24 | 0xE6E6EE);
      }
   }
}
