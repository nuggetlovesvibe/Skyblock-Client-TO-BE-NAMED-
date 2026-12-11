package com.vibeaddons.features.playeresp;

import com.vibeaddons.core.JsonConfig;

public final class PlayerEspConfig {
   private static PlayerEspConfig instance;

   /** Player names to highlight, separated by commas or spaces. Empty (and Party ESP off) = every player. */
   public String names = "";
   /** Highlight everyone in your party. */
   public boolean partyEsp = false;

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
