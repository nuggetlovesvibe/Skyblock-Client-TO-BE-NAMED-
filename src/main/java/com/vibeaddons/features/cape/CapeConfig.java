package com.vibeaddons.features.cape;

import com.vibeaddons.core.JsonConfig;

public final class CapeConfig {
   private static CapeConfig instance;

   /** Your cape's image or GIF link. Empty = no cape. */
   public String url = "";
   public boolean showOthers = true;
   public boolean animate = true;
   public float speed = 1.0F;
   /** 0 = crop to cape shape, 1 = stretch whole image. */
   public int fit = 0;

   public static CapeConfig get() {
      if (instance == null) {
         instance = JsonConfig.load("cape", CapeConfig.class, CapeConfig::new);
         if (instance.url == null) {
            instance.url = "";
         }
      }
      return instance;
   }

   public void save() {
      JsonConfig.save("cape", this);
   }
}
