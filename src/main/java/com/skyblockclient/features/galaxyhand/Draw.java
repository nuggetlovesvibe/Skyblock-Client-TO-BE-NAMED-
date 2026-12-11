package com.skyblockclient.features.galaxyhand;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Draw {
   private Draw() {
   }

   public static String title(String text) {
      StringBuilder b = new StringBuilder(text.length());
      boolean start = true;

      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         if (c == 167 && i + 1 < text.length()) {
            b.append(c).append(text.charAt(++i));
         } else if (Character.isLetter(c)) {
            b.append(start ? Character.toUpperCase(c) : c);
            start = false;
         } else {
            b.append(c);
            start = Character.isWhitespace(c) || c == '(' || c == '-' || c == '/';
         }
      }

      return b.toString();
   }

   private static int inset(int r, int i) {
      double dy = r - i - 0.5;
      return (int)Math.round(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
   }

   public static void roundFill(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
      if ((color >>> 24 & 0xFF) != 0 && w > 0 && h > 0) {
         r = Math.min(r, Math.min(w, h) / 2);

         for (int i = 0; i < r; i++) {
            int in = inset(r, i);
            g.fill(x + in, y + i, x + w - in, y + i + 1, color);
            g.fill(x + in, y + h - 1 - i, x + w - in, y + h - i, color);
         }

         g.fill(x, y + r, x + w, y + h - r, color);
      }
   }

   public static void roundOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
      r = Math.min(r, Math.min(w, h) / 2);

      for (int i = 0; i < r; i++) {
         int in = inset(r, i);
         int next = i + 1 < r ? inset(r, i + 1) : 0;
         int len = Math.max(1, in - next);
         if (i == 0) {
            g.fill(x + in, y, x + w - in, y + 1, color);
            g.fill(x + in, y + h - 1, x + w - in, y + h, color);
         } else {
            g.fill(x + in, y + i, x + in + len, y + i + 1, color);
            g.fill(x + w - in - len, y + i, x + w - in, y + i + 1, color);
            g.fill(x + in, y + h - 1 - i, x + in + len, y + h - i, color);
            g.fill(x + w - in - len, y + h - 1 - i, x + w - in, y + h - i, color);
         }
      }

      g.fill(x, y + r, x + 1, y + h - r, color);
      g.fill(x + w - 1, y + r, x + w, y + h - r, color);
   }
}
