package com.vibeaddons.core.ui;

import com.vibeaddons.core.JsonConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Menu look, set in the menu's Settings tab. Saved as config/vibeaddons/menu.json. */
public final class Theme {
   public static final String[] BACKGROUNDS = {"Glass", "Gradient", "Galaxy"};
   public static final int GLASS = 0;
   public static final int GRADIENT = 1;
   public static final int GALAXY = 2;
   public static final String[] STYLES = {"Modern", "Bubble", "Pixel"};
   public static final int MODERN = 0;
   public static final int BUBBLE = 1;
   public static final int PIXEL = 2;

   /** Saved fields. */
   public static final class Config {
      public int accent = 17;
      public int style = MODERN;
      public int background = GLASS;
      public int opacity = 92;
      public int radius = 6;
      public int dim = 35;
      public boolean animations = true;
      public boolean smooth = true;
      public boolean descriptions = true;
      public boolean categoryCounts = true;
   }

   private static Config config;

   private Theme() {
   }

   public static Config get() {
      if (config == null) {
         config = JsonConfig.load("menu", Config.class, Config::new);
      }
      return config;
   }

   public static void save() {
      JsonConfig.save("menu", get());
   }

   public static void reset() {
      JsonConfig.assign(get(), new Config());
   }

   public static int accent() {
      return Palette.argb(get().accent);
   }

   public static int accent(float alpha) {
      return Palette.argb(get().accent, 0.0F, alpha);
   }

   /** Accent mixed toward white, for highlighted text. */
   public static int accentLight() {
      return mix(accent(), 0xFFFFFFFF, 0.55F);
   }

   public static int style() {
      return get().style;
   }

   public static int radius() {
      if (get().style == PIXEL) {
         return Math.min(2, get().radius);
      }
      return Math.max(0, Math.min(12, get().radius));
   }

   /** Smoothing factor for hover/fade animations this frame (instant when animations are off). */
   public static float lerp(float dt, float speed) {
      return get().animations ? Math.min(1.0F, dt * speed) : 1.0F;
   }

   public static int mix(int a, int b, float t) {
      int r = 0;
      for (int s = 0; s <= 24; s += 8) {
         int ca = a >>> s & 0xFF;
         int cb = b >>> s & 0xFF;
         r |= Math.round(ca + (cb - ca) * t) << s;
      }
      return r;
   }

   private static int withAlpha(int rgb, float a) {
      return Math.round(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | rgb & 0xFFFFFF;
   }

   /** Fills a window/panel with the chosen background, rounded. */
   public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      Config c = get();
      int r = radius() + 2;
      float a = c.opacity / 100.0F;
      int base = mix(0xFF0E0E13, accent() | 0xFF000000, 0.05F);
      switch (c.background) {
         case GALAXY -> AnimatedBackground.drawIn(g, x, y, w, h, withAlpha(0x000000, Math.min(0.92F, a * 0.85F)));
         case GRADIENT -> Draw.roundGradient(g, x, y, w, h, r, withAlpha(mix(base, accent(), 0.22F), a), withAlpha(base, a));
         default -> Draw.roundFill(g, x, y, w, h, r, withAlpha(base, a));
      }
      Draw.roundOutline(g, x, y, w, h, r, 0x24FFFFFF);
   }

   /** Dims the game behind a menu. */
   public static void dim(GuiGraphicsExtractor g, int w, int h) {
      g.fill(0, 0, w, h, withAlpha(0, get().dim / 100.0F));
   }

   /** Pushes the theme into the shared VibeScreen colours. Call once per frame. */
   public static void refresh() {
      VibeScreen.ACCENT = accentLight();
      VibeScreen.HOVER = accent(0.30F);
      VibeScreen.ENABLED = accent(0.16F);
   }
}
