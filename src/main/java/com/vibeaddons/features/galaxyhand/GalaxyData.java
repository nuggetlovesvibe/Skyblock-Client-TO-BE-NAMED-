package com.vibeaddons.features.galaxyhand;

import com.vibeaddons.mixin.galaxyhand.OverlayTextureAccessor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;

public final class GalaxyData {
   private static long lastNanos = -1L;
   private static double vaporPhase = 0.0;
   private static final int MARKER = 43981;
   private static final long START = System.nanoTime();
   private static boolean openMenu;

   private GalaxyData() {
   }

   public static double vaporPhase() {
      return vaporPhase;
   }

   public static double vaporAngle01(GalaxySettings s) {
      return s.vaporDirection >= 8 ? 1.0 : s.vaporDirection / 8.0;
   }

   public static void requestOpenMenu() {
      openMenu = true;
   }

   public static void update() {
      Minecraft mc = Minecraft.getInstance();
      GalaxySettings s = GalaxySettings.get();
      if (openMenu && mc.gui.screen() == null) {
         openMenu = false;
         mc.gui.setScreen(new GalaxyScreen(null));
      }

      if (!GalaxyHandFeature.INSTANCE.isEnabled() && !GalaxySync.anyOthers()) {
         return;
      }

      long now = System.nanoTime();
      double dt = lastNanos < 0L ? 0.0 : Math.min(0.25, (now - lastNanos) / 1.0E9);
      lastNanos = now;
      vaporPhase = (vaporPhase + dt * s.vaporSpeed) % 600.0;
      float yaw = 0.0F;
      float pitch = 0.0F;
      if (mc.player != null) {
         yaw = mc.player.getYRot();
         pitch = mc.player.getXRot();
      }

      double yaw01 = (yaw / 360.0 % 1.0 + 1.0) % 1.0;
      double pitch01 = (pitch + 90.0) / 180.0;

      try {
         DynamicTexture tex = ((OverlayTextureAccessor)mc.gameRenderer.overlayTexture()).galaxyhand$getTexture();
         NativeImage img = tex.getPixels();
         if (img == null) {
            return;
         }

         write(img, 0, s.style / 31.0, s.brightness / 3.0);
         write(img, 1, vaporPhase / 600.0, s.vaporOpacity);
         write(img, 2, s.galaxyOpacity, yaw01);
         writeRaw(img, 3, u16(pitch01), 43981);
         write(img, 4, s.starDensity / 0.5, vaporAngle01(s));
         write(img, 5, s.outline ? 1.0 : 0.0, s.backgroundMode == 0 ? 1.0 : 0.0);
         write(img, 6, s.twinkleBrightness, s.twinkle ? 1.0 : 0.0);
         write(img, 7, s.starDrift / 15.0, s.bodyOutline ? 1.0 : 0.0);
         tex.upload();
      } catch (Throwable var14) {
      }
   }

   private static int u16(double v) {
      return (int)Math.round(Math.max(0.0, Math.min(1.0, v)) * 65535.0);
   }

   private static void write(NativeImage img, int x, double a, double b) {
      writeRaw(img, x, u16(a), u16(b));
   }

   private static void writeRaw(NativeImage img, int x, int a, int b) {
      int r = a >> 8 & 0xFF;
      int g = a & 0xFF;
      int bl = b >> 8 & 0xFF;
      int al = b & 0xFF;
      img.setPixel(x, 0, al << 24 | r << 16 | g << 8 | bl);
   }
}
