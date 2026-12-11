package com.vibeaddons.core.hud;

/** A saved HUD position as a fraction of the screen (so it survives resizing) plus a scale. */
public final class HudPos {
   public float fx;
   public float fy;
   public float scale = 1.0F;

   public HudPos() {
   }

   public HudPos(float fx, float fy) {
      this.fx = fx;
      this.fy = fy;
   }

   public int x(int w) {
      return Math.round(this.fx * w);
   }

   public int y(int h) {
      return Math.round(this.fy * h);
   }

   public void set(int x, int y, float scale, int w, int h) {
      this.fx = w <= 0 ? 0.0F : (float)x / w;
      this.fy = h <= 0 ? 0.0F : (float)y / h;
      this.scale = scale;
   }

   public void copy(HudPos o) {
      this.fx = o.fx;
      this.fy = o.fy;
      this.scale = o.scale;
   }
}
