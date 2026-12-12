package com.vibeaddons.features.galaxyhand;

public final class GalaxyTag {
   private GalaxyTag() {
   }

   public static int tag(int packedLight) {
      return packedLight & -16 | 3;
   }

   /** Whole-body tag: same shader, but uses the body outline setting. */
   public static int tagBody(int packedLight) {
      return packedLight & -16 | 2;
   }

   public static int untag(int packedLight) {
      return packedLight & -16;
   }
}
