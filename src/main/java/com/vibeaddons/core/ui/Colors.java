package com.vibeaddons.core.ui;

/** The 16 Minecraft text colours, for colour dropdowns. */
public final class Colors {
   public static final String[] NAMES = {
      "Black", "Dark Blue", "Dark Green", "Dark Aqua", "Dark Red", "Dark Purple", "Gold", "Gray",
      "Dark Gray", "Blue", "Green", "Aqua", "Red", "Light Purple", "Yellow", "White"
   };
   public static final int[] RGB = {
      0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
      0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
   };
   public static final int DARK_GREEN = 2;
   public static final int GOLD = 6;
   public static final int GRAY = 7;
   public static final int BLUE = 9;
   public static final int DARK_AQUA = 3;
   public static final int DARK_RED = 4;
   public static final int GREEN = 10;
   public static final int AQUA = 11;
   public static final int RED = 12;
   public static final int WHITE = 15;

   private Colors() {
   }

   public static int argb(int index) {
      return 0xFF000000 | RGB[Math.max(0, Math.min(15, index))];
   }
}
