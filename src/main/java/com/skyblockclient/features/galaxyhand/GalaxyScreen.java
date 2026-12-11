package com.skyblockclient.features.galaxyhand;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import com.skyblockclient.SkyblockClient;

public class GalaxyScreen extends Screen {
   private static final int PANEL = -268435456;
   private static final int BORDER = 1090519039;
   private static final int ROW = -15987952;
   private static final int HOVER_RGB = 11553984;
   private static final int ENABLED = 620756991;
   private static final int TEXT = -1185547;
   private static final int TEXT_DIM = -5727048;
   private static final int R_PANEL = 6;
   private static final int R_ROW = 4;
   private static final Identifier BG_ID = Identifier.fromNamespaceAndPath(SkyblockClient.MOD_ID, "galaxyhand/dynamic/background");
   private static final Identifier HAND_ID = Identifier.fromNamespaceAndPath(SkyblockClient.MOD_ID, "galaxyhand/dynamic/hand");
   private static DynamicTexture bgTex;
   private static DynamicTexture handTex;
   private final Screen parent;
   private final GalaxySettings s = GalaxySettings.get();
   private PreviewWorker worker;
   private boolean haveFrame;
   private final List<GalaxyScreen.Row> rows = new ArrayList<>();
   private GalaxyScreen.Dropdown colourDropdown;
   private GalaxyScreen.Dropdown openDropdown;
   private GalaxyScreen.Dropdown closingDropdown;
   private float openAnim;
   private float closeAnim;
   private GalaxyScreen.Row dragging;
   private long lastFrame = System.nanoTime();
   private float dt;
   private double mouseX;
   private double mouseY;
   private static final int PANEL_W = 236;
   private static final int ROW_H = 18;
   private static final int GAP = 3;
   private static final int PAD = 9;
   private static final int HEADER = 26;
   private static final int CARD_W = 150;
   private int px;
   private int py;
   private int panelH;
   private int cardX;

   public GalaxyScreen(Screen parent) {
      super(Component.literal("Galaxy Hand"));
      this.parent = parent;
   }

   private static int alpha(int argb, float a) {
      int al = Math.round((argb >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, a)));
      return al << 24 | argb & 16777215;
   }

   private static int inset(int r, int i) {
      double dy = r - i - 0.5;
      return (int)Math.round(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
   }

   private static void roundFill(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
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

   private static void roundOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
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

   private static float ease(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      float u = 1.0F - t;
      return 1.0F - u * u * u;
   }

   private void openDropdownNow(GalaxyScreen.Dropdown d) {
      if (this.openDropdown != null) {
         this.closingDropdown = this.openDropdown;
         this.closeAnim = this.openAnim;
      }

      this.openDropdown = d;
      this.openAnim = 0.0F;
   }

   private void closeDropdown() {
      if (this.openDropdown != null) {
         this.closingDropdown = this.openDropdown;
         this.closeAnim = this.openAnim;
         this.openDropdown = null;
      }
   }

   protected void init() {
      if (bgTex == null) {
         TextureManager tm = Minecraft.getInstance().getTextureManager();
         bgTex = new DynamicTexture(() -> "galaxyhand background", 160, 90, false);
         handTex = new DynamicTexture(() -> "galaxyhand hand", 140, 180, false);
         tm.register(BG_ID, bgTex);
         tm.register(HAND_ID, handTex);
      }

      if (this.worker == null) {
         this.worker = new PreviewWorker(this.s);
         this.worker.start();
      }

      this.rows.clear();
      this.rows.add(new GalaxyScreen.Toggle("Enabled", GalaxyHandFeature.INSTANCE::isEnabled, GalaxyHandFeature.INSTANCE::setEnabled));
      this.colourDropdown = new GalaxyScreen.Dropdown("Colour", GalaxySettings.STYLE_NAMES, () -> this.s.style, v -> this.s.style = v);
      this.rows.add(this.colourDropdown);
      this.rows
         .add(new GalaxyScreen.Dropdown("Background Direction", GalaxySettings.BACKGROUND_MODES, () -> this.s.backgroundMode, v -> this.s.backgroundMode = v));
      this.rows
         .add(new GalaxyScreen.Dropdown("Vapour direction", GalaxySettings.VAPOR_DIRECTIONS, () -> this.s.vaporDirection, v -> this.s.vaporDirection = v));
      this.rows.add(new GalaxyScreen.Dropdown("Star drift", GalaxySettings.STAR_DRIFT, () -> this.s.starDrift, v -> this.s.starDrift = v));
      this.rows.add(new GalaxyScreen.Toggle("Outline", () -> this.s.outline, v -> this.s.outline = v));
      this.rows.add(new GalaxyScreen.Toggle("Star twinkle", () -> this.s.twinkle, v -> this.s.twinkle = v));
      this.rows
         .add(new GalaxyScreen.Slider("Brightness", 0.2, 3.0, () -> this.s.brightness, v -> this.s.brightness = (float)v, v -> Math.round(v * 100.0) + "%"));
      this.rows
         .add(
            new GalaxyScreen.Slider(
               "Twinkle brightness", 0.0, 1.0, () -> this.s.twinkleBrightness, v -> this.s.twinkleBrightness = (float)v, v -> Math.round(v * 100.0) + "%"
            )
         );
      this.rows
         .add(new GalaxyScreen.Slider("Star density", 0.0, 0.5, () -> this.s.starDensity, v -> this.s.starDensity = (float)v, v -> Math.round(v * 200.0) + "%"));
      this.rows
         .add(new GalaxyScreen.Slider("Vapour speed", 0.0, 3.0, () -> this.s.vaporSpeed, v -> this.s.vaporSpeed = (float)v, v -> String.format("%.2fx", v)));
      this.rows
         .add(
            new GalaxyScreen.Slider(
               "Vapour opacity", 0.0, 1.0, () -> this.s.vaporOpacity, v -> this.s.vaporOpacity = (float)v, v -> Math.round(v * 100.0) + "%"
            )
         );
      this.rows
         .add(
            new GalaxyScreen.Slider(
               "Galaxy opacity", 0.0, 1.0, () -> this.s.galaxyOpacity, v -> this.s.galaxyOpacity = (float)v, v -> Math.round(v * 100.0) + "%"
            )
         );
      this.rows.add(new GalaxyScreen.WhitelistRow());
      this.rows.add(new GalaxyScreen.Buttons());
      this.panelH = 26 + this.rows.size() * 21 + 9 + 2;
      int total = 398;
      this.px = (this.width - total) / 2;
      this.py = (this.height - this.panelH) / 2;
      this.cardX = this.px + 236 + 12;
      int y = this.py + 26;

      for (GalaxyScreen.Row r : this.rows) {
         r.x = this.px + 9;
         r.y = y;
         r.w = 218;
         if (r instanceof GalaxyScreen.Buttons) {
            r.y += 5;
         }

         y += 21;
      }
   }

   public void removed() {
      if (this.worker != null) {
         this.worker.stop();
         this.worker = null;
      }

      super.removed();
   }

   private static void upload(DynamicTexture tex, int[] px, int w, int h) {
      NativeImage img = tex.getPixels();
      if (img != null) {
         for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
               img.setPixelABGR(x, y, px[y * w + x]);
            }
         }

         tex.upload();
      }
   }

   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
      long now = System.nanoTime();
      this.dt = Math.min(0.1F, (float)(now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      if (this.worker != null && this.worker.takeFrame((bg, hand) -> {
         upload(bgTex, bg, 160, 90);
         upload(handTex, hand, 140, 180);
      })) {
         this.haveFrame = true;
      }

      if (this.haveFrame) {
         g.blit(RenderPipelines.GUI_TEXTURED, BG_ID, 0, 0, 0.0F, 0.0F, this.width, this.height, 160, 90, 160, 90);
      } else {
         g.fill(0, 0, this.width, this.height, -16448500);
      }
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
      this.mouseX = mx;
      this.mouseY = my;
      super.extractRenderState(g, mx, my, partialTick);
      if (this.openDropdown != null) {
         this.openAnim = Math.min(1.0F, this.openAnim + this.dt / 0.18F);
      }

      if (this.closingDropdown != null) {
         this.closeAnim = this.closeAnim - this.dt / 0.14F;
         if (this.closeAnim <= 0.0F) {
            this.closingDropdown = null;
         }
      }

      roundFill(g, this.px, this.py, 236, this.panelH, 6, -268435456);
      roundOutline(g, this.px, this.py, 236, this.panelH, 6, 1090519039);
      g.text(this.font, "Galaxy Hand", this.px + 9 + 1, this.py + 9, -1, false);
      String hint = "V" + SkyblockClient.version();
      g.text(this.font, hint, this.px + 236 - 9 - 1 - this.font.width(hint), this.py + 9, -5727048, false);
      if (this.worker != null) {
         this.worker.styleOverride = this.openDropdown == this.colourDropdown && this.colourDropdown != null ? this.colourDropdown.hoveredItem(mx, my) : -1;
      }

      boolean overList = this.openDropdown != null && this.openDropdown.hoveredItem(mx, my) >= 0;

      for (GalaxyScreen.Row r : this.rows) {
         boolean hover = this.dragging == r || this.dragging == null && !overList && r.contains(mx, my);
         r.tickHover(hover);
         r.draw(g);
      }

      roundFill(g, this.cardX, this.py, 150, this.panelH, 6, -268435456);
      roundOutline(g, this.cardX, this.py, 150, this.panelH, 6, 1090519039);
      g.text(this.font, "Preview", this.cardX + 9 + 1, this.py + 9, -1, false);
      if (this.haveFrame) {
         int hw = 140;
         int hh = hw * 180 / 140;
         int hx = this.cardX + 5;
         int hy = this.py + this.panelH - hh - 2;
         g.enableScissor(this.cardX + 2, this.py + 26, this.cardX + 150 - 2, this.py + this.panelH - 6);
         g.blit(RenderPipelines.GUI_TEXTURED, HAND_ID, hx, hy, 0.0F, 0.0F, hw, hh, 140, 180, 140, 180);
         g.disableScissor();
      }

      if (this.closingDropdown != null || this.openDropdown != null) {
         g.nextStratum();
      }

      if (this.closingDropdown != null) {
         this.closingDropdown.drawList(g, this.closeAnim, mx, my, false);
      }

      if (this.openDropdown != null) {
         this.openDropdown.drawList(g, this.openAnim, mx, my, true);
      }
   }

   public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
      double mx = e.x();
      double my = e.y();
      if (this.openDropdown != null) {
         GalaxyScreen.Dropdown d = this.openDropdown;
         if (d.clickList(mx, my)) {
            this.closeDropdown();
            return true;
         }

         if (d.contains(mx, my)) {
            this.closeDropdown();
            return true;
         }

         this.closeDropdown();
      }

      for (GalaxyScreen.Row r : this.rows) {
         if (r.contains(mx, my)) {
            r.click(mx, my);
            return true;
         }
      }

      return super.mouseClicked(e, doubleClick);
   }

   public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
      if (this.dragging != null) {
         this.dragging.drag(e.x());
         return true;
      } else {
         return super.mouseDragged(e, dx, dy);
      }
   }

   public boolean mouseReleased(MouseButtonEvent e) {
      this.dragging = null;
      return super.mouseReleased(e);
   }

   public void onClose() {
      this.s.save();
      this.minecraft.gui.setScreen(this.parent);
   }

   public boolean isPauseScreen() {
      return false;
   }

   private class Buttons extends GalaxyScreen.Row {
      float lh;
      float rh;

      Buttons() {
         super("");
      }

      @Override
      String value() {
         return "";
      }

      @Override
      void click(double mx, double my) {
         if (mx < this.x + this.w / 2) {
            GalaxyScreen.this.s.copyFrom(new GalaxySettings());
            GalaxyScreen.this.closeDropdown();
         } else {
            GalaxyScreen.this.onClose();
         }
      }

      @Override
      void draw(GuiGraphicsExtractor g) {
         int half = this.w / 2;
         boolean in = this.contains(GalaxyScreen.this.mouseX, GalaxyScreen.this.mouseY)
            && GalaxyScreen.this.dragging == null
            && GalaxyScreen.this.openDropdown == null;
         this.lh = this.lh + ((in && GalaxyScreen.this.mouseX < this.x + half ? 1.0F : 0.0F) - this.lh) * Math.min(1.0F, GalaxyScreen.this.dt * 18.0F);
         this.rh = this.rh + ((in && GalaxyScreen.this.mouseX >= this.x + half ? 1.0F : 0.0F) - this.rh) * Math.min(1.0F, GalaxyScreen.this.dt * 18.0F);
         this.button(g, this.x, this.y, half - 2, "Reset", this.lh);
         this.button(g, this.x + half + 2, this.y, this.w - half - 2, "Done", this.rh);
      }

      void button(GuiGraphicsExtractor g, int bx, int by, int bw, String text, float hv) {
         GalaxyScreen.roundFill(g, bx, by, bw, this.h, 4, -15987952);
         if (hv > 0.01F) {
            GalaxyScreen.roundFill(g, bx, by, bw, this.h, 4, GalaxyScreen.alpha(-1062187840, hv));
         }

         g.text(GalaxyScreen.this.font, text, bx + (bw - GalaxyScreen.this.font.width(text)) / 2, by + (this.h - 8) / 2, -1185547, false);
      }
   }

   private class Dropdown extends GalaxyScreen.Row {
      final Supplier<String[]> optionsSupplier;
      final IntSupplier get;
      final IntConsumer set;
      String[] options;
      static final int ITEM_H = 15;

      Dropdown(String label, String[] options, IntSupplier get, IntConsumer set) {
         this(label, () -> options, get, set);
      }

      Dropdown(String label, Supplier<String[]> options, IntSupplier get, IntConsumer set) {
         super(label);
         this.optionsSupplier = options;
         this.get = get;
         this.set = set;
         this.options = options.get();
      }

      String current() {
         return this.options[this.get.getAsInt()];
      }

      @Override
      String value() {
         this.options = this.optionsSupplier.get();
         return this.current() + (GalaxyScreen.this.openDropdown == this ? "  ▴" : "  ▾");
      }

      @Override
      boolean enabled() {
         return GalaxyScreen.this.openDropdown == this;
      }

      @Override
      void click(double mx, double my) {
         this.options = this.optionsSupplier.get();
         if (GalaxyScreen.this.openDropdown == this) {
            GalaxyScreen.this.closeDropdown();
         } else if (this.options.length > 0) {
            GalaxyScreen.this.openDropdownNow(this);
         }
      }

      int listY() {
         return this.y + this.h + 2;
      }

      int listH() {
         return this.options.length * 15 + 4;
      }

      int hoveredItem(double mx, double my) {
         int ly = this.listY() + 2;
         return !(mx < this.x) && !(mx >= this.x + this.w) && !(my < ly) && !(my >= ly + this.options.length * 15) ? (int)((my - ly) / 15.0) : -1;
      }

      void drawList(GuiGraphicsExtractor g, float anim, int mx, int my, boolean interactive) {
         float e = GalaxyScreen.ease(anim);
         int fullH = this.listH();
         int vis = Math.max(1, Math.round(fullH * e));
         int ly = this.listY();
         int slide = Math.round((1.0F - e) * -6.0F);
         GalaxyScreen.roundFill(g, this.x, ly, this.w, vis, 4, GalaxyScreen.alpha(-100663296, e));
         GalaxyScreen.roundOutline(g, this.x, ly, this.w, vis, 4, GalaxyScreen.alpha(1355837664, e));
         g.enableScissor(this.x, ly, this.x + this.w, ly + vis);
         int hov = interactive ? this.hoveredItem(mx, my) : -1;

         for (int i = 0; i < this.options.length; i++) {
            int iy = ly + 2 + i * 15 + slide;
            boolean sel = i == this.get.getAsInt();
            if (sel) {
               GalaxyScreen.roundFill(g, this.x + 2, iy, this.w - 4, 15, 3, GalaxyScreen.alpha(620756991, e));
            }

            if (i == hov) {
               GalaxyScreen.roundFill(g, this.x + 2, iy, this.w - 4, 15, 3, GalaxyScreen.alpha(-1062187840, e));
            }

            g.text(
               GalaxyScreen.this.font, Draw.title(this.options[i]), this.x + 10, iy + 4, GalaxyScreen.alpha(!sel && i != hov ? -5727048 : -1185547, e), false
            );
         }

         g.disableScissor();
      }

      boolean clickList(double mx, double my) {
         int i = this.hoveredItem(mx, my);
         if (i >= 0 && i < this.options.length) {
            this.set.accept(i);
            return true;
         } else {
            return false;
         }
      }
   }

   private abstract class Row {
      final String label;
      int x;
      int y;
      int w;
      int h;
      float hoverAnim;

      Row(String label) {
         super();
         this.h = 18;
         this.label = label;
      }

      boolean contains(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }

      boolean enabled() {
         return false;
      }

      abstract String value();

      void click(double mx, double my) {
      }

      void drag(double mx) {
      }

      void tickHover(boolean hover) {
         float target = hover ? 1.0F : 0.0F;
         this.hoverAnim = this.hoverAnim + (target - this.hoverAnim) * Math.min(1.0F, GalaxyScreen.this.dt * 18.0F);
      }

      void draw(GuiGraphicsExtractor g) {
         GalaxyScreen.roundFill(g, this.x, this.y, this.w, this.h, 4, -15987952);
         if (this.enabled()) {
            GalaxyScreen.roundFill(g, this.x, this.y, this.w, this.h, 4, 620756991);
         }

         if (this.hoverAnim > 0.01F) {
            GalaxyScreen.roundFill(g, this.x, this.y, this.w, this.h, 4, GalaxyScreen.alpha(-1062187840, this.hoverAnim));
         }

         int ty = this.y + (this.h - 8) / 2;
         g.text(GalaxyScreen.this.font, Draw.title(this.label), this.x + 7, ty, -1185547, false);
         String v = Draw.title(this.value());
         g.text(GalaxyScreen.this.font, v, this.x + this.w - 7 - GalaxyScreen.this.font.width(v), ty, this.hoverAnim > 0.5F ? -1185547 : -5727048, false);
      }
   }

   private class Slider extends GalaxyScreen.Row {
      final double min;
      final double max;
      final DoubleSupplier get;
      final DoubleConsumer set;
      final DoubleFunction<String> fmt;

      Slider(String label, double min, double max, DoubleSupplier get, DoubleConsumer set, DoubleFunction<String> fmt) {
         super(label);
         this.min = min;
         this.max = max;
         this.get = get;
         this.set = set;
         this.fmt = fmt;
      }

      @Override
      String value() {
         return this.fmt.apply(this.get.getAsDouble());
      }

      double frac() {
         return (this.get.getAsDouble() - this.min) / (this.max - this.min);
      }

      @Override
      void click(double mx, double my) {
         GalaxyScreen.this.dragging = this;
         this.drag(mx);
      }

      @Override
      void drag(double mx) {
         double f = Math.max(0.0, Math.min(1.0, (mx - this.x - 4.0) / (this.w - 8)));
         this.set.accept(this.min + (this.max - this.min) * f);
      }

      @Override
      void draw(GuiGraphicsExtractor g) {
         super.draw(g);
         int ty = this.y + this.h - 4;
         int tw = this.w - 8;
         GalaxyScreen.roundFill(g, this.x + 4, ty, tw, 2, 1, -14014925);
         int fw = (int)Math.round(tw * this.frac());
         GalaxyScreen.roundFill(g, this.x + 4, ty, Math.max(2, fw), 2, 1, this.hoverAnim > 0.5F ? -600326 : -2567960);
      }
   }

   private class Toggle extends GalaxyScreen.Row {
      final Supplier<Boolean> get;
      final Consumer<Boolean> set;
      float fillAnim;

      Toggle(String label, Supplier<Boolean> get, Consumer<Boolean> set) {
         super(label);
         this.get = get;
         this.set = set;
         this.fillAnim = get.get() ? 1.0F : 0.0F;
      }

      @Override
      String value() {
         return "";
      }

      @Override
      boolean enabled() {
         return this.get.get();
      }

      @Override
      void click(double mx, double my) {
         this.set.accept(!this.get.get());
      }

      @Override
      void draw(GuiGraphicsExtractor g) {
         super.draw(g);
         this.fillAnim = this.fillAnim + ((this.get.get() ? 1.0F : 0.0F) - this.fillAnim) * Math.min(1.0F, GalaxyScreen.this.dt * 16.0F);
         int box = 10;
         int bx = this.x + this.w - 7 - box;
         int by = this.y + (this.h - box) / 2;
         GalaxyScreen.roundOutline(g, bx, by, box, box, 2, this.hoverAnim > 0.5F ? -600326 : -3160356);
         int inner = box - 4;
         int size = Math.round(inner * this.fillAnim);
         if (size > 0) {
            int off = (inner - size) / 2;
            GalaxyScreen.roundFill(g, bx + 2 + off, by + 2 + off, size, size, 1, GalaxyScreen.alpha(-725254, Math.min(1.0F, this.fillAnim * 1.5F)));
         }
      }
   }

   private class WhitelistRow extends GalaxyScreen.Dropdown {
      WhitelistRow() {
         super("Whitelist", () -> GalaxyScreen.this.s.whitelistNames.stream().map(n -> "✕  " + n).toArray(String[]::new), () -> -1, GalaxyWhitelist::remove);
      }

      @Override
      String current() {
         return "";
      }

      @Override
      String value() {
         this.options = this.optionsSupplier.get();
         int n = this.options.length;
         return n == 0 ? "empty (set key in Controls)" : n + (n == 1 ? " item" : " items") + (GalaxyScreen.this.openDropdown == this ? "  ▴" : "  ▾");
      }
   }
}
