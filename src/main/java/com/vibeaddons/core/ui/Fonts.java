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
   public static final String[] NAMES = {"Match style", "Minecraft", "Inter"};
   public static final int MATCH = 0;
   public static final int MINECRAFT = 1;
   public static final int INTER = 2;
   private static final String[] IDS = {null, null, "inter"};
   private static final FontDescription[] DESC = new FontDescription[IDS.length];
   /** Styled text and widths are cached per font + string, so menus don't rebuild them every frame. */
   private static final java.util.Map<String, Component> COMPONENTS = new java.util.HashMap<>();
   private static final java.util.Map<String, Integer> WIDTHS = new java.util.HashMap<>();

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
      if (d == null) {
         return Component.literal(s);
      }
      if (COMPONENTS.size() > 2048) {
         COMPONENTS.clear();
      }
      return COMPONENTS.computeIfAbsent(active() + "|" + s, k -> Component.literal(s).withStyle(st -> st.withFont(d)));
   }

   public static void text(GuiGraphicsExtractor g, Font f, String s, int x, int y, int color, boolean shadow) {
      if (desc() == null) {
         g.text(f, s, x, y, color, shadow);
      } else {
         g.text(f, of(s), x, y, color, shadow);
      }
   }

   public static int width(Font f, String s) {
      if (desc() == null) {
         return f.width(s);
      }
      if (WIDTHS.size() > 2048) {
         WIDTHS.clear();
      }
      return WIDTHS.computeIfAbsent(active() + "|" + s, k -> f.width(of(s)));
   }

   /** The font to use for all game text, or null when "Use font everywhere" is off or the font is Minecraft's. */
   public static FontDescription everywhereFont() {
      Theme.Config c = Theme.get();
      return c.fontEverywhere ? desc() : null;
   }

   public static boolean isDefault(FontDescription d) {
      return d instanceof FontDescription.Resource r && "minecraft".equals(r.id().getNamespace()) && "default".equals(r.id().getPath());
   }
}
