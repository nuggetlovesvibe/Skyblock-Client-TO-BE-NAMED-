package com.vibeaddons.features.cape;

import java.util.Locale;

/**
 * Which part of the image goes on the cape: centre (cx, cy) and width (w), all as fractions of the image.
 * The height follows from the cape's 10:16 shape. Shared with other players as a "#vibecrop=cx,cy,w" link suffix.
 */
public record CapeCrop(float cx, float cy, float w) {
   public static final float RATIO = 10.0F / 16.0F;
   private static final String TAG = "#vibecrop=";

   /** Link without any crop suffix (what actually gets downloaded). */
   public static String base(String url) {
      int i = url.indexOf(TAG);
      return i < 0 ? url : url.substring(0, i);
   }

   /** Crop stored in a shared link, or null for the default. */
   public static CapeCrop parse(String url) {
      int i = url.indexOf(TAG);
      if (i < 0) {
         return null;
      }
      try {
         String[] p = url.substring(i + TAG.length()).split(",");
         return new CapeCrop(Float.parseFloat(p[0]), Float.parseFloat(p[1]), Float.parseFloat(p[2]));
      } catch (Exception e) {
         return null;
      }
   }

   public String suffix() {
      return String.format(Locale.ROOT, "%s%.4f,%.4f,%.4f", TAG, this.cx, this.cy, this.w);
   }

   /** Crop height as a fraction of the image height. */
   public float h(int imgW, int imgH) {
      return this.w * imgW / RATIO / imgH;
   }

   /** Biggest centred crop that fits inside the image. */
   public static CapeCrop fill(int imgW, int imgH) {
      float ratio = (float)imgW / imgH;
      return new CapeCrop(0.5F, 0.5F, ratio > RATIO ? RATIO / ratio : 1.0F);
   }

   /** Keeps the crop inside the image so the whole cape is always covered. */
   public CapeCrop clamp(int imgW, int imgH) {
      float maxW = fill(imgW, imgH).w;
      float w = Math.max(0.03F, Math.min(maxW, this.w));
      float h = w * imgW / RATIO / imgH;
      float x = Math.max(w / 2.0F, Math.min(1.0F - w / 2.0F, this.cx));
      float y = Math.max(h / 2.0F, Math.min(1.0F - h / 2.0F, this.cy));
      return new CapeCrop(x, y, w);
   }

   /** {u0, u1, v0, v1} texture coordinates. */
   public float[] uv(int imgW, int imgH) {
      float h = this.h(imgW, imgH);
      return new float[]{this.cx - this.w / 2.0F, this.cx + this.w / 2.0F, this.cy - h / 2.0F, this.cy + h / 2.0F};
   }
}
