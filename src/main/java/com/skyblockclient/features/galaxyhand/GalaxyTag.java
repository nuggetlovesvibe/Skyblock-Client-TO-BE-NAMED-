package com.skyblockclient.features.galaxyhand;

public final class GalaxyTag {
   private GalaxyTag() {
   }

   public static int tag(int packedLight) {
      return packedLight & -16 | 3;
   }

   public static int untag(int packedLight) {
      return packedLight & -16;
   }
}
