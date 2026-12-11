package com.vibeaddons.core.ui;

import com.vibeaddons.VibeAddons;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;

/**
 * Menu fonts. Bundled TTFs (SIL Open Font License, see assets/vibeaddons/font/OFL-*.txt) live in
 * assets/vibeaddons/font; each falls back to the Minecraft font for symbols it lacks.
 */
public final class Fonts {
   public static final String[] NAMES = {"Match style", "Minecraft", "Nunito", "Poppins", "JetBrains Mono", "Orbitron", "Comfortaa"};
   public static final int MATCH = 0;
   public static final int MINECRAFT = 1;
   public static final int NUNITO = 2;
   public static final int POPPINS = 3;
   public static final int MONO = 4;
   public static final int ORBITRON = 5;
   public static final int COMFORTAA = 6;
   private static final String[] IDS = {null, null, "nunito", "poppins", "mono", "orbitron", "comfortaa"};
   private static final FontDescription[] DESC = new FontDescription[IDS.length];

   private Fonts() {
   }

   /** The font in use: the Font setting, or the style's own font when set to Match style. */
   public static int active() {
      int f = Theme.get().font;
      if (f <= MATCH || f >= NAMES.length) {
         f = Theme.styleDef().font();
      }
      return f;
   }

   private static FontDescription desc() {
      int f = active();
      if (IDS[f] == null) {
         return null;
      }
      if (DESC[f] == null) {
         DESC[f] = new FontDescription.Resource(VibeAddons.id(IDS[f]));
      }
      return DESC[f];
   }

   public static Component of(String s) {
      FontDescription d = desc();
      return d == null ? Component.literal(s) : Component.literal(s).withStyle(st -> st.withFont(d));
   }

   public static void text(GuiGraphicsExtractor g, Font f, String s, int x, int y, int color, boolean shadow) {
      if (desc() == null) {
         g.text(f, s, x, y, color, shadow);
      } else {
         g.text(f, of(s), x, y, color, shadow);
      }
   }

   public static int width(Font f, String s) {
      return desc() == null ? f.width(s) : f.width(of(s));
   }
}
