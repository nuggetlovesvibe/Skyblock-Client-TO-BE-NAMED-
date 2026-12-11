package com.vibeaddons.features.playeresp;

import com.vibeaddons.core.Category;
import com.vibeaddons.core.Feature;
import com.vibeaddons.core.render.WorldBoxes;
import com.vibeaddons.core.ui.Colors;
import com.vibeaddons.features.galaxyhand.GalaxySettings;
import com.vibeaddons.core.util.PartyTracker;
import java.awt.Color;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class PlayerEspFeature extends Feature {
   public static final PlayerEspFeature INSTANCE = new PlayerEspFeature();
   private static final int[][] PALETTE = new int[][]{
      {11682513, 16090613, 15887334, 16767487},
      {1248051, 4006277, 5013759, 9217791},
      {874841, 5046169, 5046194, 11730905},
      {13385741, 16757299, 16741146, 16764044},
      {36031, 6746879, 3398143, 12579583},
      {16777215, 13421782, 5855590, 11711165},
      {16760793, 16773882, 16747711, 16777215},
      {11682513, 16090613, 16777215, 16777215},
      {328968, 855311, 15132415, 10066342},
      {16747571, 16734579, 16744524, 16764082},
      {1743180, 10092416, 5046144, 12582860},
      {9197837, 16767321, 16763980, 16770713},
      {7536653, 15079974, 16721459, 15099494},
      {16751065, 16773887, 10082815, 16777215},
      {5875200, 13434650, 10092288, 13434752},
      {14283519, 16777215, 11724543, 16777215},
      {9204697, 14270463, 12556799, 15129087}
   };

   private PlayerEspFeature() {
      super("player_esp", "Player ESP", "Highlights other players through walls with a glow, model fill and/or box.", Category.VISUAL, true);
   }

   public String icon() {
      return "☺";
   }

   public int iconColor() {
      return 0xFFFF77FF;
   }

   @Override
   public Screen createSettingsScreen(Screen parent) {
      return new PlayerEspScreen(parent);
   }

   public void init() {
      PlayerEspConfig.get();
      LivingEntityRenderLayerRegistrationCallback.EVENT.register((LivingEntityRenderLayerRegistrationCallback)(var0, var1, var2, var3) -> {
         if (var1 instanceof AvatarRenderer var4) {
            var2.register(new PlayerEspLayer(var4));
         }
      });
      LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> {
         try {
            renderBoxes(ctx);
         } catch (Throwable ignored) {
         }
      });
   }

   private static void renderBoxes(LevelRenderContext ctx) {
      PlayerEspConfig c = PlayerEspConfig.get();
      Minecraft mc = Minecraft.getInstance();
      if (!c.box || !INSTANCE.isEnabled() || mc.level == null) {
         return;
      }
      float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      long now = System.currentTimeMillis();
      for (Player p : mc.level.players()) {
         if (!shouldOutline(p)) {
            continue;
         }
         Vec3 pos = p.getPosition(pt);
         AABB box = p.getBoundingBox().move(pos.subtract(p.position())).inflate(0.05);
         int rgb = colourAt(now, 0.0);
         if (c.boxFill) {
            WorldBoxes.filled(ctx, box, 0x40000000 | rgb, true);
         }
         WorldBoxes.outline(ctx, box, 0xFF000000 | rgb, c.boxLineWidth, true);
      }
   }

   /** Glow outline (vanilla glowing effect) for this entity. */
   public static boolean shouldGlow(Entity e) {
      return PlayerEspConfig.get().glow && shouldOutline(e);
   }

   public static boolean shouldOutline(Entity var0) {
      try {
         if (var0 instanceof Player && INSTANCE.isEnabled()) {
            Minecraft var1 = Minecraft.getInstance();
            return var1.player != null && var0 != var1.player && var0.getUUID().version() == 4 && !var0.isSpectator() && targeted(var0.getName().getString());
         } else {
            return false;
         }
      } catch (Throwable var2) {
         return false;
      }
   }

   private static String cachedRaw;
   private static Set<String> cachedNames = Set.of();

   private static Set<String> names() {
      String raw = PlayerEspConfig.get().names;
      if (!raw.equals(cachedRaw)) {
         Set<String> set = new HashSet<>();
         for (String n : raw.split("[,\\s]+")) {
            if (!n.isEmpty()) {
               set.add(n.toLowerCase(Locale.ROOT));
            }
         }
         cachedNames = set;
         cachedRaw = raw;
      }
      return cachedNames;
   }

   /** Names typed in the settings, plus party members when Party ESP is on. With neither, every player. */
   private static boolean targeted(String name) {
      PlayerEspConfig c = PlayerEspConfig.get();
      Set<String> names = names();
      if (names.isEmpty() && !c.partyEsp) {
         return true;
      }
      if (names.contains(name.toLowerCase(Locale.ROOT))) {
         return true;
      }
      if (c.partyEsp) {
         for (String m : PartyTracker.MEMBERS) {
            if (m.equalsIgnoreCase(name)) {
               return true;
            }
         }
      }
      return false;
   }

   public static int colour() {
      return colourAt(System.currentTimeMillis(), 0.0);
   }

   public static int colourAt(long var0, double var2) {
      int fixed = PlayerEspConfig.get().color;
      if (fixed > 0) {
         return Colors.RGB[Math.min(16, fixed) - 1];
      }
      int var4 = 16;

      try {
         var4 = Math.max(0, Math.min(PALETTE.length - 1, GalaxySettings.get().style));
      } catch (Throwable var13) {
      }

      double var5 = (var0 % 4000L / 4000.0 + var2) % 1.0;
      if (var4 == 7) {
         return hsv(var5);
      } else {
         int[] var7 = PALETTE[var4];
         double var8 = var5 * var7.length;
         int var10 = (int)var8;
         double var11 = var8 - var10;
         var11 = var11 * var11 * (3.0 - 2.0 * var11);
         return lerp(var7[var10 % var7.length], var7[(var10 + 1) % var7.length], var11);
      }
   }

   private static int lerp(int var0, int var1, double var2) {
      int var4 = (int)((var0 >> 16 & 0xFF) * (1.0 - var2) + (var1 >> 16 & 0xFF) * var2);
      int var5 = (int)((var0 >> 8 & 0xFF) * (1.0 - var2) + (var1 >> 8 & 0xFF) * var2);
      int var6 = (int)((var0 & 0xFF) * (1.0 - var2) + (var1 & 0xFF) * var2);
      return var4 << 16 | var5 << 8 | var6;
   }

   private static int hsv(double var0) {
      return Color.HSBtoRGB((float)var0, 0.7F, 1.0F) & 16777215;
   }

}
