package com.vibeaddons.features.darkmode;

import com.vibeaddons.core.JsonConfig;

public final class DarkModeConfig {
   private static DarkModeConfig instance;

   public int opacity = 25;
   public boolean tintHud = false;

   public static DarkModeConfig get() {
      if (instance == null) {
         instance = JsonConfig.load("darkmode", DarkModeConfig.class, DarkModeConfig::new);
      }
      return instance;
   }

   public void save() {
      JsonConfig.save("darkmode", this);
   }
}
