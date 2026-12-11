package com.vibeaddons.features.cape;

import com.vibeaddons.core.JsonConfig;

public final class CapeConfig {
   private static CapeConfig instance;

   /** Your cape's image or GIF link. Empty = no cape. */
   public String url = "";
   public boolean showOthers = true;
   public boolean animate = true;
   public float speed = 1.0F;
   /** Part of the image on the cape (see CapeCrop). cropW <= 0 means the default centred fill. */
   public float cropX = 0.5F;
   public float cropY = 0.5F;
   public float cropW = 0.0F;
   public float cropH = 0.0F;

   public CapeCrop crop() {
      return this.cropW > 0.0F ? new CapeCrop(this.cropX, this.cropY, this.cropW, this.cropH) : null;
   }

   public void setCrop(CapeCrop c) {
      this.cropX = c == null ? 0.5F : c.cx();
      this.cropY = c == null ? 0.5F : c.cy();
      this.cropW = c == null ? 0.0F : c.w();
      this.cropH = c == null ? 0.0F : c.h();
   }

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
