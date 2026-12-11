package com.vibeaddons.features.playeresp;

import com.vibeaddons.core.JsonConfig;

public final class PlayerEspConfig {
   private static PlayerEspConfig instance;

   /** Player names to highlight, separated by commas or spaces. Empty (and Party ESP off) = every player. */
   public String names = "";
   /** Highlight everyone in your party. */
   public boolean partyEsp = false;

   /** 0 = animated Galaxy colours, 1-16 = a fixed Minecraft colour (Colors index + 1). */
   public int color = 0;
   /** Glowing outline around the player's shape. */
   public boolean glow = true;
   /** See-through coloured fill on the player model. */
   public boolean modelFill = true;
   /** 3D box around the player's hitbox. */
   public boolean box = false;
   /** Fill the inside of the box too. */
   public boolean boxFill = false;
   public float boxLineWidth = 2.0F;

   public static PlayerEspConfig get() {
      if (instance == null) {
         instance = JsonConfig.load("playeresp", PlayerEspConfig.class, PlayerEspConfig::new);
         if (instance.names == null) instance.names = "";
      }
      return instance;
   }

   public void save() {
      JsonConfig.save("playeresp", this);
   }
}
