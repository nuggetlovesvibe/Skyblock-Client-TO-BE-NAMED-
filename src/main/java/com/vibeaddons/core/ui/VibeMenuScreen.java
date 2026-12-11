package com.vibeaddons.core.ui;

import com.vibeaddons.VibeAddons;
import com.vibeaddons.core.Category;
import com.vibeaddons.core.Feature;
import com.vibeaddons.core.FeatureManager;
import com.vibeaddons.core.update.Updater;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Main menu (/vibe). A window over the game: sidebar with categories on the left, header with search,
 * and module cards in a grid grouped by category. Click a card to turn the module on or off,
 * click its gear for settings. The animated galaxy only fills the window.
 */
public class VibeMenuScreen extends VibeBaseScreen {
   private static final int SIDEBAR_W = 112;
   private static final int HEADER_H = 30;
   private static final int CARD_MIN_W = 150;
   private static final int CARD_H = 46;
   private static final int GAP = 8;
   private static final int SECTION_H = 20;

   private final Screen parent;
   private int wx;
   private int wy;
   private int ww;
   private int wh;
   private int cx;
   private int cy;
   private int cw;
   private int ch;
   private EditBox search;
   private String query = "";
   private double scroll;
   private int contentH;
   private long lastFrame = System.nanoTime();
   private float dt;
   private final List<Card> cards = new ArrayList<>();
   private final List<Section> sections = new ArrayList<>();

   public VibeMenuScreen(Screen parent) {
      super(Component.literal(VibeAddons.NAME), parent);
      this.parent = parent;
   }

   @Override
   protected void init() {
      this.ww = Math.min(this.width - 30, 560);
      this.wh = Math.min(this.height - 30, 330);
      this.wx = (this.width - this.ww) / 2;
      this.wy = (this.height - this.wh) / 2;
      this.cx = this.wx + SIDEBAR_W + 10;
      this.cy = this.wy + HEADER_H + 8;
      this.cw = this.ww - SIDEBAR_W - 20;
      this.ch = this.wh - HEADER_H - 14;

      int sw = Math.min(140, this.cw / 2);
      this.search = new EditBox(this.font, this.wx + this.ww - sw - 12, this.wy + 9, sw, 12, Component.literal("Search"));
      this.search.setHint(Component.literal("§8Search Modules..."));
      this.search.setBordered(false);
      this.search.setValue(this.query);
      this.search.setResponder(v -> {
         this.query = v;
         this.scroll = 0.0;
         this.layout();
      });
      this.addRenderableWidget(this.search);
      this.layout();
   }

   private boolean matches(Feature f) {
      if (this.query.isBlank()) {
         return true;
      }
      String q = this.query.toLowerCase(Locale.ROOT).trim();
      return f.name.toLowerCase(Locale.ROOT).contains(q) || f.description.toLowerCase(Locale.ROOT).contains(q)
         || f.category.displayName.toLowerCase(Locale.ROOT).contains(q);
   }

   /** Positions in content space (0,0 = top-left of the scroll area). */
   private void layout() {
      this.cards.clear();
      this.sections.clear();
      int cols = Math.max(1, (this.cw + GAP) / (CARD_MIN_W + GAP));
      int cardW = (this.cw - (cols - 1) * GAP) / cols;
      int y = 0;
      for (Category c : Category.values()) {
         List<Feature> fs = FeatureManager.in(c).stream().filter(this::matches).toList();
         if (fs.isEmpty()) {
            continue;
         }
         this.sections.add(new Section(c, y));
         y += SECTION_H;
         for (int i = 0; i < fs.size(); i++) {
            int col = i % cols;
            if (i > 0 && col == 0) {
               y += CARD_H + GAP;
            }
            this.cards.add(new Card(fs.get(i), col * (cardW + GAP), y, cardW));
         }
         y += CARD_H + GAP + 4;
      }
      this.contentH = y;
      this.clampScroll();
   }

   private void clampScroll() {
      this.scroll = Math.max(0.0, Math.min(this.scroll, Math.max(0, this.contentH - this.ch)));
   }

   private int sy(int contentY) {
      return this.cy + contentY - (int)Math.round(this.scroll);
   }

   private boolean inContent(double mx, double my) {
      return mx >= this.cx && mx < this.cx + this.cw && my >= this.cy && my < this.cy + this.ch;
   }

   // ---------------------------------------------------------------- drawing

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
      long now = System.nanoTime();
      this.dt = Math.min(0.1F, (now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      g.fill(0, 0, this.width, this.height, 0x50000000);
      // Window: galaxy inside, darker sidebar, header strip.
      AnimatedBackground.drawIn(g, this.wx, this.wy, this.ww, this.wh, 0xB8000000);
      g.fill(this.wx, this.wy, this.wx + SIDEBAR_W, this.wy + this.wh, 0x70000000);
      g.fill(this.wx + SIDEBAR_W, this.wy, this.wx + SIDEBAR_W + 1, this.wy + this.wh, 0x30FFFFFF);
      g.fill(this.wx + SIDEBAR_W + 1, this.wy + HEADER_H, this.wx + this.ww, this.wy + HEADER_H + 1, 0x30FFFFFF);
      Draw.roundOutline(g, this.wx, this.wy, this.ww, this.wh, 3, VibeScreen.BORDER);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
      this.drawSidebar(g, mx, my);
      this.drawHeader(g);
      super.extractRenderState(g, mx, my, partialTick);
      this.drawContent(g, mx, my);
   }

   private void drawSidebar(GuiGraphicsExtractor g, int mx, int my) {
      Font f = this.font;
      int x = this.wx + 10;
      int y = this.wy + 11;
      g.text(f, "§d✦ §fVibe Addons", x, y, -1, true);
      y += 22;
      g.text(f, "MAIN", x, y, 0xFF6E6680, false);
      y += 12;
      Draw.roundFill(g, this.wx + 5, y - 4, SIDEBAR_W - 10, 16, 3, 0x40B04CC0);
      g.text(f, "▦ Modules", x + 2, y, VibeScreen.ACCENT, false);
      y += 18;
      for (Section s : this.sections) {
         boolean hover = mx >= this.wx + 5 && mx < this.wx + SIDEBAR_W - 5 && my >= y - 3 && my < y + 10;
         boolean current = this.currentSection() == s;
         g.text(f, (current ? "§d• " : "  ") + Draw.title(s.category.displayName), x + 6, y, hover || current ? VibeScreen.TEXT : VibeScreen.TEXT_DIM, false);
         s.navY = y;
         y += 13;
      }
      y += 8;
      g.text(f, "CONFIGURATION", x, y, 0xFF6E6680, false);
      y += 12;
      String upd = switch (Updater.state()) {
         case AVAILABLE -> "§d⟳ Update to V" + Updater.latestVersion();
         case DOWNLOADING -> "§7⟳ Downloading...";
         case READY -> "§d⟳ Restart to update";
         case CHECKING -> "§7⟳ Checking...";
         case UP_TO_DATE -> "§7⟳ Up to date";
         case FAILED -> "§c⟳ Check failed, retry";
         default -> "§7⟳ Check for updates";
      };
      this.updateY = y;
      boolean hu = mx >= this.wx + 5 && mx < this.wx + SIDEBAR_W - 5 && my >= y - 3 && my < y + 10;
      g.text(f, Draw.title(upd), x + 2, y, hu ? VibeScreen.TEXT : VibeScreen.TEXT_DIM, false);
      // Edit GUI button, above the version.
      int by = this.wy + this.wh - 38;
      boolean he = this.overEditGui(mx, my);
      Draw.roundFill(g, this.wx + 6, by, SIDEBAR_W - 12, 18, 3, he ? 0x60B04CC0 : 0x50000000);
      Draw.roundOutline(g, this.wx + 6, by, SIDEBAR_W - 12, 18, 3, he ? 0xC0F6D6FA : 0x40FFFFFF);
      drawEditIcon(g, this.wx + 11, by + 4, he);
      g.text(f, "Edit GUI", this.wx + 27, by + 5, he ? VibeScreen.TEXT : VibeScreen.TEXT_DIM, false);
      String v = "V" + VibeAddons.version();
      g.text(f, v, x, this.wy + this.wh - 14, 0xFF6E6680, false);
   }

   private boolean overEditGui(double mx, double my) {
      int by = this.wy + this.wh - 38;
      return mx >= this.wx + 6 && mx < this.wx + SIDEBAR_W - 6 && my >= by && my < by + 18;
   }

   /** 11x11 blueprint grid with a pencil drawing across it. */
   private void drawEditIcon(GuiGraphicsExtractor g, int x, int y, boolean hover) {
      int grid = hover ? 0xFF6FA8DC : 0xFF4A78A8;
      g.fill(x, y, x + 11, y + 11, hover ? 0xFF1C3A5E : 0xFF14283F);
      for (int i = 0; i <= 10; i += 5) {
         g.fill(x + i, y, x + i + 1, y + 11, grid);
         g.fill(x, y + i, x + 11, y + i + 1, grid);
      }
      // Pencil: diagonal body from bottom-left to top-right, pink eraser at the end, dark tip.
      int body = hover ? 0xFFFFD866 : 0xFFE8C14F;
      for (int i = 0; i < 7; i++) {
         g.fill(x + 2 + i, y + 8 - i, x + 4 + i, y + 9 - i, body);
      }
      g.fill(x + 9, y + 1, x + 11, y + 2, 0xFFF08CB4);
      g.fill(x + 1, y + 9, x + 2, y + 10, 0xFF202020);
   }

   private int updateY;

   private Section currentSection() {
      Section cur = null;
      for (Section s : this.sections) {
         if (s.y <= this.scroll + 4) {
            cur = s;
         }
      }
      return cur != null ? cur : (this.sections.isEmpty() ? null : this.sections.get(0));
   }

   private void drawHeader(GuiGraphicsExtractor g) {
      int x = this.wx + SIDEBAR_W + 12;
      int y = this.wy + 11;
      g.text(this.font, "Modules", x, y, -1, true);
      int sep = x + this.font.width("Modules") + 8;
      g.fill(sep, y - 1, sep + 1, y + 9, 0x40FFFFFF);
      g.text(this.font, "Manage Modules", sep + 8, y, VibeScreen.TEXT_DIM, false);
      int bx = this.search.getX() - 6;
      Draw.roundFill(g, bx - 10, this.wy + 6, this.search.getWidth() + 18, 16, 3, 0x90000000);
      Draw.roundOutline(g, bx - 10, this.wy + 6, this.search.getWidth() + 18, 16, 3, this.search.isFocused() ? 0xA0F6D6FA : 0x40FFFFFF);
      g.text(this.font, "⌕", bx - 6, this.wy + 10, VibeScreen.TEXT_DIM, false);
   }

   private void drawContent(GuiGraphicsExtractor g, int mx, int my) {
      Font f = this.font;
      g.enableScissor(this.cx - 2, this.cy, this.cx + this.cw + 2, this.cy + this.ch);
      for (Section s : this.sections) {
         int y = this.sy(s.y);
         g.text(f, Draw.title(s.category.displayName), this.cx, y + 4, -1, true);
         int lx = this.cx + f.width(Draw.title(s.category.displayName)) + 8;
         g.fill(lx, y + 8, this.cx + this.cw, y + 9, 0x30FFFFFF);
      }
      boolean inside = this.inContent(mx, my);
      for (Card c : this.cards) {
         int x = this.cx + c.x;
         int y = this.sy(c.y);
         if (y + CARD_H < this.cy || y > this.cy + this.ch) {
            continue;
         }
         boolean hover = inside && mx >= x && mx < x + c.w && my >= y && my < y + CARD_H;
         boolean gearHover = hover && c.hasSettings && mx >= x + c.w - 18 && my < y + 18;
         c.hover += ((hover ? 1.0F : 0.0F) - c.hover) * Math.min(1.0F, this.dt * 18.0F);
         boolean on = c.feature.isEnabled();
         Draw.roundFill(g, x, y, c.w, CARD_H, 4, 0xB00C0C10);
         if (on) {
            Draw.roundFill(g, x, y, c.w, CARD_H, 4, VibeScreen.ENABLED);
         }
         if (c.hover > 0.01F) {
            Draw.roundFill(g, x, y, c.w, CARD_H, 4, VibeScreen.alpha(0x60B04CC0, c.hover));
         }
         Draw.roundOutline(g, x, y, c.w, CARD_H, 4, on ? 0x90F6D6FA : 0x30FFFFFF);
         g.text(f, c.feature.icon(), x + 8, y + 7, c.feature.iconColor(), true);
         g.text(f, Draw.title(c.feature.name), x + 20, y + 7, VibeScreen.TEXT, true);
         if (c.hasSettings) {
            g.text(f, "⚙", x + c.w - 14, y + 7, gearHover ? VibeScreen.ACCENT : 0xFF8A8296, false);
         }
         List<String> desc = wrap(Draw.title(c.feature.description), c.w - 16, 2);
         for (int i = 0; i < desc.size(); i++) {
            g.text(f, desc.get(i), x + 8, y + 21 + i * 10, VibeScreen.TEXT_DIM, false);
         }
         String pill = on ? "§aOn" : "§8Off";
         g.text(f, pill, x + c.w - 8 - f.width(on ? "On" : "Off"), y + CARD_H - 11, -1, false);
      }
      if (this.cards.isEmpty()) {
         String none = "No Modules Match \"" + this.query + "\"";
         g.text(f, none, this.cx + (this.cw - f.width(none)) / 2, this.cy + 20, VibeScreen.TEXT_DIM, false);
      }
      g.disableScissor();
      if (this.contentH > this.ch) {
         int thumbH = Math.max(14, this.ch * this.ch / this.contentH);
         int thumbY = this.cy + (int)Math.round((this.ch - thumbH) * (this.scroll / (this.contentH - this.ch)));
         Draw.roundFill(g, this.wx + this.ww - 5, thumbY, 2, thumbH, 1, 0x60FFFFFF);
      }
   }

   /** Word-wraps to at most maxLines, ending with "..." if cut. */
   private List<String> wrap(String text, int width, int maxLines) {
      List<String> out = new ArrayList<>();
      StringBuilder line = new StringBuilder();
      String[] words = text.split(" ");
      for (int i = 0; i < words.length; i++) {
         String next = line.isEmpty() ? words[i] : line + " " + words[i];
         if (this.font.width(next) <= width) {
            line.setLength(0);
            line.append(next);
            continue;
         }
         if (out.size() == maxLines - 1) {
            String cut = line + " " + words[i];
            while (!cut.isEmpty() && this.font.width(cut + "...") > width) {
               cut = cut.substring(0, cut.length() - 1);
            }
            out.add(cut.trim() + "...");
            return out;
         }
         out.add(line.toString());
         line.setLength(0);
         line.append(words[i]);
      }
      if (!line.isEmpty() && out.size() < maxLines) {
         out.add(line.toString());
      }
      return out;
   }

   // ---------------------------------------------------------------- input

   @Override
   public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
      double mx = e.x();
      double my = e.y();
      if (super.mouseClicked(e, doubleClick)) {
         return true;
      }
      this.search.setFocused(false);
      if (this.overEditGui(mx, my)) {
         this.minecraft.gui.setScreen(new com.vibeaddons.core.hud.HudEditorScreen(this));
         return true;
      }
      if (mx >= this.wx + 5 && mx < this.wx + SIDEBAR_W - 5) {
         for (Section s : this.sections) {
            if (my >= s.navY - 3 && my < s.navY + 10) {
               this.scroll = s.y;
               this.clampScroll();
               return true;
            }
         }
         if (my >= this.updateY - 3 && my < this.updateY + 10) {
            switch (Updater.state()) {
               case AVAILABLE -> Updater.downloadAndInstallAsync();
               case READY -> Updater.restartNow();
               case CHECKING, DOWNLOADING -> {
               }
               default -> Updater.checkAsync();
            }
            return true;
         }
      }
      if (this.inContent(mx, my)) {
         for (Card c : this.cards) {
            int x = this.cx + c.x;
            int y = this.sy(c.y);
            if (mx >= x && mx < x + c.w && my >= y && my < y + CARD_H) {
               Screen settings = c.feature.createSettingsScreen(this);
               boolean gear = settings != null && mx >= x + c.w - 18 && my < y + 18;
               if (gear || (e.button() == 1 && settings != null)) {
                  this.minecraft.gui.setScreen(settings);
               } else {
                  c.feature.setEnabled(!c.feature.isEnabled());
               }
               return true;
            }
         }
      }
      return false;
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      if (this.inContent(mx, my)) {
         this.scroll -= sy * 24.0;
         this.clampScroll();
         return true;
      }
      return super.mouseScrolled(mx, my, sx, sy);
   }

   @Override
   public void onClose() {
      this.minecraft.gui.setScreen(this.parent);
   }

   private static final class Section {
      final Category category;
      final int y;
      int navY;

      Section(Category category, int y) {
         this.category = category;
         this.y = y;
      }
   }

   private static final class Card {
      final Feature feature;
      final int x;
      final int y;
      final int w;
      final boolean hasSettings;
      float hover;

      Card(Feature feature, int x, int y, int w) {
         this.feature = feature;
         this.hasSettings = feature.createSettingsScreen(null) != null;
         this.x = x;
         this.y = y;
         this.w = w;
      }
   }
}
