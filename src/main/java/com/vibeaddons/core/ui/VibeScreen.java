package com.vibeaddons.core.ui;

import com.vibeaddons.VibeAddons;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Shared look for every Vibe Addons screen: a rounded panel of rows (toggles, sliders, dropdowns, links)
 * with Reset/Done buttons at the bottom and an optional card on the right (e.g. a live preview).
 * Module settings screens extend this and add their rows in {@link #buildRows()}.
 */
public abstract class VibeScreen extends VibeBaseScreen {
   public static final int PANEL = 0xF0000000;
   public static final int BORDER = 0x40FFFFFF;
   public static final int ROW = 0x14FFFFFF;
   /** Theme-driven; updated every frame by {@link Theme#refresh()}. */
   public static int HOVER = 0x4D845EF7;
   public static int ENABLED = 0x29845EF7;
   public static final int TEXT = 0xFFEDE8F5;
   public static final int TEXT_DIM = 0xFFA89DB8;
   public static int ACCENT = 0xFFC9BCFB;
   public static final int BG = 0xFF050A0C;

   protected static final int PANEL_W = 236;
   protected static final int ROW_H = 18;
   protected static final int GAP = 3;
   protected static final int PAD = 9;
   protected static final int HEADER = 26;
   protected static final int CARD_GAP = 12;

   protected final Screen parent;
   protected final List<Row> rows = new ArrayList<>();
   private Buttons buttons;
   protected Dropdown openDropdown;
   private Dropdown closingDropdown;
   private float openAnim;
   private float closeAnim;
   private Row dragging;
   private long lastFrame = System.nanoTime();
   protected float dt;
   private double mouseX;
   private double mouseY;
   protected int px;
   protected int py;
   protected int panelH;
   protected int cardX;
   private int listTop;
   private int listH;
   private int contentH;
   private double scroll;

   protected VibeScreen(String title, Screen parent) {
      super(Component.literal(title), parent);
      this.parent = parent;
   }

   /** Add this screen's rows with {@code rows.add(...)}. The button row is added after. */
   protected abstract void buildRows();

   /** Width of the card on the right, or 0 for none. */
   protected int cardWidth() {
      return 0;
   }

   protected void drawCard(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my) {
   }

   protected String headerHint() {
      return "V" + VibeAddons.version();
   }

   /** Called when the screen closes. Save settings here. */
   protected void save() {
   }

   /** Restores defaults. Return false (the default) to hide the Reset button. */
   protected boolean reset() {
      return false;
   }

   protected boolean canReset() {
      return false;
   }

   /** Rebuilds the rows, e.g. after Reset swapped out the objects they point at. */
   protected void rebuild() {
      this.init();
   }

   /** Behind the panels: a light tint so the game stays visible around the window. */
   protected void drawScreenBackground(GuiGraphicsExtractor g) {
      Theme.dim(g, this.width, this.height);
   }

   /** Fills a panel's area with the menu background chosen in Settings. */
   protected void panelBackdrop(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      Theme.panel(g, x, y, w, h);
   }

   @Override
   protected void init() {
      this.rows.clear();
      this.openDropdown = null;
      this.closingDropdown = null;
      this.buildRows();
      this.buttons = new Buttons();
      this.contentH = this.rows.size() * (ROW_H + GAP);
      int maxList = Math.max(ROW_H + GAP, this.height - 20 - HEADER - (ROW_H + GAP + 5) - PAD - 2);
      this.listH = Math.min(this.contentH, maxList);
      this.panelH = HEADER + this.listH + (ROW_H + GAP + 5) + PAD + 2;
      int card = this.cardWidth();
      int total = PANEL_W + (card > 0 ? CARD_GAP + card : 0);
      this.px = (this.width - total) / 2;
      this.py = (this.height - this.panelH) / 2;
      this.cardX = this.px + PANEL_W + CARD_GAP;
      this.listTop = this.py + HEADER;
      this.buttons.x = this.px + PAD;
      this.buttons.y = this.listTop + this.listH + 5;
      this.buttons.w = PANEL_W - 2 * PAD;
      this.scroll = Math.max(0.0, Math.min(this.scroll, this.contentH - this.listH));
      this.layout();
   }

   private void layout() {
      int y = this.listTop - (int)Math.round(this.scroll);
      for (Row r : this.rows) {
         r.x = this.px + PAD;
         r.y = y;
         r.w = PANEL_W - 2 * PAD;
         y += ROW_H + GAP;
      }
   }

   private boolean inList(double mx, double my) {
      return my >= this.listTop && my < this.listTop + this.listH;
   }

   public static int alpha(int argb, float a) {
      int al = Math.round((argb >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, a)));
      return al << 24 | argb & 0xFFFFFF;
   }

   public static float ease(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      float u = 1.0F - t;
      return 1.0F - u * u * u;
   }

   protected void openDropdownNow(Dropdown d) {
      if (this.openDropdown != null) {
         this.closingDropdown = this.openDropdown;
         this.closeAnim = this.openAnim;
      }
      this.openDropdown = d;
      this.openAnim = 0.0F;
   }

   protected void closeDropdown() {
      if (this.openDropdown != null) {
         this.closingDropdown = this.openDropdown;
         this.closeAnim = this.openAnim;
         this.openDropdown = null;
      }
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
      long now = System.nanoTime();
      this.dt = Math.min(0.1F, (float)(now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      Theme.refresh();
      this.drawScreenBackground(g);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
      this.mouseX = mx;
      this.mouseY = my;
      super.extractRenderState(g, mx, my, partialTick);
      if (this.openDropdown != null) {
         this.openAnim = Math.min(1.0F, this.openAnim + this.dt / 0.18F);
      }
      if (this.closingDropdown != null) {
         this.closeAnim -= this.dt / 0.14F;
         if (this.closeAnim <= 0.0F) {
            this.closingDropdown = null;
         }
      }

      this.panelBackdrop(g, this.px, this.py, PANEL_W, this.panelH);
      g.text(this.font, Draw.title(this.title.getString()), this.px + PAD + 1, this.py + PAD, -1, false);
      g.fill(this.px + PAD, this.py + HEADER - 5, this.px + PANEL_W - PAD, this.py + HEADER - 4, 0x14FFFFFF);
      String hint = this.headerHint();
      g.text(this.font, hint, this.px + PANEL_W - PAD - 1 - this.font.width(hint), this.py + PAD, TEXT_DIM, false);

      boolean overList = this.openDropdown != null && this.openDropdown.hoveredItem(mx, my) >= 0;
      this.layout();
      g.enableScissor(this.px, this.listTop, this.px + PANEL_W, this.listTop + this.listH);
      for (Row r : this.rows) {
         boolean hover = this.dragging == r || this.dragging == null && !overList && this.inList(mx, my) && r.contains(mx, my);
         r.tickHover(hover);
         if (r.y + ROW_H >= this.listTop && r.y < this.listTop + this.listH) {
            r.draw(g);
         }
      }
      g.disableScissor();

      if (this.contentH > this.listH) {
         int trackX = this.px + PANEL_W - 4;
         int thumbH = Math.max(12, this.listH * this.listH / this.contentH);
         int thumbY = this.listTop + (int)Math.round((this.listH - thumbH) * (this.scroll / (this.contentH - this.listH)));
         Draw.roundFill(g, trackX, thumbY, 2, thumbH, 1, Theme.accent(0.6F));
      }

      this.buttons.tickHover(false);
      this.buttons.draw(g);

      int card = this.cardWidth();
      if (card > 0) {
         this.panelBackdrop(g, this.cardX, this.py, card, this.panelH);
         this.drawCard(g, this.cardX, this.py, card, this.panelH, mx, my);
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

   /** Keybind row waiting for a key, or null. */
   protected Keybind listening;

   /** Text row being typed into, or null. */
   protected TextInput typing;

   @Override
   public boolean charTyped(net.minecraft.client.input.CharacterEvent e) {
      if (this.typing != null) {
         this.typing.type(e.codepoint());
         return true;
      }
      return super.charTyped(e);
   }

   @Override
   public boolean keyPressed(net.minecraft.client.input.KeyEvent e) {
      if (this.typing != null) {
         int k = e.key();
         if (k == 259) {
            this.typing.backspace();
         } else if (k == 256 || k == 257 || k == 335) {
            this.typing = null;
         }
         return true;
      }
      if (this.listening != null) {
         Keybind k = this.listening;
         this.listening = null;
         k.bind(e.key() == 256 ? com.mojang.blaze3d.platform.InputConstants.UNKNOWN : com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(e.key()));
         return true;
      }
      return super.keyPressed(e);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
      double mx = e.x();
      double my = e.y();
      if (this.typing != null && !this.typing.contains(mx, my)) {
         this.typing = null;
      }
      if (this.listening != null && e.button() > 1) {
         Keybind k = this.listening;
         this.listening = null;
         k.bind(com.mojang.blaze3d.platform.InputConstants.Type.MOUSE.getOrCreate(e.button()));
         return true;
      }
      if (this.openDropdown != null) {
         Dropdown d = this.openDropdown;
         boolean handled = d.clickList(mx, my) || d.contains(mx, my);
         this.closeDropdown();
         if (handled) {
            return true;
         }
      }
      if (this.buttons.contains(mx, my)) {
         this.buttons.click(mx, my);
         return true;
      }
      if (this.inList(mx, my)) {
         for (Row r : this.rows) {
            if (r.contains(mx, my)) {
               r.click(mx, my);
               return true;
            }
         }
      }
      return super.mouseClicked(e, doubleClick);
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
      if (this.dragging != null) {
         this.dragging.drag(e.x());
         return true;
      }
      return super.mouseDragged(e, dx, dy);
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent e) {
      this.dragging = null;
      return super.mouseReleased(e);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      if (this.contentH > this.listH && this.openDropdown == null) {
         this.scroll = Math.max(0.0, Math.min(this.contentH - this.listH, this.scroll - sy * (ROW_H + GAP)));
         return true;
      }
      return super.mouseScrolled(mx, my, sx, sy);
   }

   @Override
   public void onClose() {
      this.save();
      this.minecraft.gui.setScreen(this.parent);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   // ---------------------------------------------------------------- rows

   public abstract class Row {
      protected final String label;
      public int x;
      public int y;
      public int w;
      public int h = ROW_H;
      protected float hoverAnim;

      protected Row(String label) {
         this.label = label;
      }

      public boolean contains(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }

      protected boolean enabled() {
         return false;
      }

      protected abstract String value();

      protected void click(double mx, double my) {
      }

      protected void drag(double mx) {
      }

      protected void tickHover(boolean hover) {
         float target = hover ? 1.0F : 0.0F;
         this.hoverAnim += (target - this.hoverAnim) * Theme.lerp(VibeScreen.this.dt, 18.0F);
      }

      protected void draw(GuiGraphicsExtractor g) {
         Draw.roundFill(g, this.x, this.y, this.w, this.h, Theme.radius(), ROW);
         if (this.enabled()) {
            Draw.roundFill(g, this.x, this.y, this.w, this.h, Theme.radius(), ENABLED);
         }
         if (this.hoverAnim > 0.01F) {
            Draw.roundFill(g, this.x, this.y, this.w, this.h, Theme.radius(), alpha(HOVER, this.hoverAnim));
         }
         int ty = this.y + (this.h - 8) / 2;
         g.text(VibeScreen.this.font, Draw.title(this.label), this.x + 7, ty, TEXT, false);
         String v = Draw.title(this.value());
         g.text(VibeScreen.this.font, v, this.x + this.w - 7 - VibeScreen.this.font.width(v), ty, this.hoverAnim > 0.5F ? TEXT : TEXT_DIM, false);
      }
   }

   /** Section heading inside the list. */
   public class Header extends Row {
      public Header(String label) {
         super(label);
      }

      @Override
      protected String value() {
         return "";
      }

      @Override
      protected void tickHover(boolean hover) {
      }

      @Override
      protected void draw(GuiGraphicsExtractor g) {
         int ty = this.y + this.h - 10;
         g.text(VibeScreen.this.font, Draw.title(this.label), this.x + 2, ty, ACCENT, false);
         g.fill(this.x + 4 + VibeScreen.this.font.width(Draw.title(this.label)), ty + 4, this.x + this.w, ty + 5, 0x30FFFFFF);
      }
   }

   public class Slider extends Row {
      final double min;
      final double max;
      final DoubleSupplier get;
      final DoubleConsumer set;
      final DoubleFunction<String> fmt;
      final double step;

      public Slider(String label, double min, double max, DoubleSupplier get, DoubleConsumer set, DoubleFunction<String> fmt) {
         this(label, min, max, 0.0, get, set, fmt);
      }

      /** step &gt; 0 snaps the value to multiples of step. */
      public Slider(String label, double min, double max, double step, DoubleSupplier get, DoubleConsumer set, DoubleFunction<String> fmt) {
         super(label);
         this.step = step;
         this.min = min;
         this.max = max;
         this.get = get;
         this.set = set;
         this.fmt = fmt;
      }

      @Override
      protected String value() {
         return this.fmt.apply(this.get.getAsDouble());
      }

      double frac() {
         return (this.get.getAsDouble() - this.min) / (this.max - this.min);
      }

      @Override
      protected void click(double mx, double my) {
         VibeScreen.this.dragging = this;
         this.drag(mx);
      }

      @Override
      protected void drag(double mx) {
         double f = Math.max(0.0, Math.min(1.0, (mx - this.x - 4.0) / (this.w - 8)));
         double v = this.min + (this.max - this.min) * f;
         if (this.step > 0.0) {
            v = Math.max(this.min, Math.min(this.max, Math.round(v / this.step) * this.step));
         }
         this.set.accept(v);
      }

      @Override
      protected void draw(GuiGraphicsExtractor g) {
         super.draw(g);
         int ty = this.y + this.h - 4;
         int tw = this.w - 8;
         Draw.roundFill(g, this.x + 4, ty, tw, 2, 1, 0x26FFFFFF);
         int fw = (int)Math.round(tw * this.frac());
         Draw.roundFill(g, this.x + 4, ty, Math.max(2, fw), 2, 1, this.hoverAnim > 0.5F ? ACCENT : Theme.accent());
      }
   }

   public class Toggle extends Row {
      final BooleanSupplier get;
      final Consumer<Boolean> set;
      float fillAnim;

      public Toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
         super(label);
         this.get = get;
         this.set = set;
         this.fillAnim = get.getAsBoolean() ? 1.0F : 0.0F;
      }

      @Override
      protected String value() {
         return "";
      }

      @Override
      protected boolean enabled() {
         return this.get.getAsBoolean();
      }

      @Override
      protected void click(double mx, double my) {
         this.set.accept(!this.get.getAsBoolean());
      }

      @Override
      protected void draw(GuiGraphicsExtractor g) {
         super.draw(g);
         this.drawBox(g, this.x + this.w - 7 - 10);
      }

      protected void drawBox(GuiGraphicsExtractor g, int bx) {
         this.fillAnim += ((this.get.getAsBoolean() ? 1.0F : 0.0F) - this.fillAnim) * Theme.lerp(VibeScreen.this.dt, 16.0F);
         float e = ease(this.fillAnim);
         int sw = 16;
         int sh = 9;
         int sx = bx + 10 - sw;
         int sy = this.y + (this.h - sh) / 2;
         Draw.roundFill(g, sx, sy, sw, sh, sh / 2, Theme.mix(0x33FFFFFF, Theme.accent(), e));
         int knob = sh - 2;
         int kx = sx + 1 + Math.round((sw - 2 - knob) * e);
         Draw.roundFill(g, kx, sy + 1, knob, knob, knob / 2, this.hoverAnim > 0.5F ? 0xFFFFFFFF : 0xFFE6E6EE);
      }
   }

   /** Row that rebinds a key mapping. Click, then press a key (Esc clears it). */
   public class Keybind extends Row {
      final net.minecraft.client.KeyMapping mapping;

      public Keybind(String label, net.minecraft.client.KeyMapping mapping) {
         super(label);
         this.mapping = mapping;
      }

      @Override
      protected String value() {
         if (VibeScreen.this.listening == this) {
            return "> Press A Key <";
         }
         return this.mapping.getTranslatedKeyMessage().getString();
      }

      @Override
      protected boolean enabled() {
         return VibeScreen.this.listening == this;
      }

      @Override
      protected void click(double mx, double my) {
         VibeScreen.this.listening = VibeScreen.this.listening == this ? null : this;
      }

      void bind(com.mojang.blaze3d.platform.InputConstants.Key key) {
         this.mapping.setKey(key);
         net.minecraft.client.KeyMapping.resetMapping();
         VibeScreen.this.minecraft.options.save();
      }
   }

   /** Single-line text field. Click to type, Enter/Esc or click elsewhere to finish. */
   public class TextInput extends Row {
      final Supplier<String> get;
      final Consumer<String> set;
      final String placeholder;
      final int max;

      public TextInput(String label, String placeholder, int max, Supplier<String> get, Consumer<String> set) {
         super(label);
         this.placeholder = placeholder;
         this.max = max;
         this.get = get;
         this.set = set;
      }

      boolean focused() {
         return VibeScreen.this.typing == this;
      }

      @Override
      protected String value() {
         return this.get.get();
      }

      @Override
      protected boolean enabled() {
         return this.focused();
      }

      @Override
      protected void click(double mx, double my) {
         VibeScreen.this.typing = this.focused() ? null : this;
      }

      void type(int codepoint) {
         String v = this.get.get();
         if (codepoint >= 32 && codepoint != 127 && codepoint != 0xA7 && v.length() < this.max) {
            this.set.accept(v + new String(Character.toChars(codepoint)));
         }
      }

      void backspace() {
         String v = this.get.get();
         if (!v.isEmpty()) {
            this.set.accept(v.substring(0, v.offsetByCodePoints(v.length(), -1)));
         }
      }

      @Override
      protected void draw(GuiGraphicsExtractor g) {
         Draw.roundFill(g, this.x, this.y, this.w, this.h, Theme.radius(), ROW);
         if (this.focused()) {
            Draw.roundFill(g, this.x, this.y, this.w, this.h, Theme.radius(), ENABLED);
         }
         if (this.hoverAnim > 0.01F) {
            Draw.roundFill(g, this.x, this.y, this.w, this.h, Theme.radius(), alpha(HOVER, this.hoverAnim));
         }
         int ty = this.y + (this.h - 8) / 2;
         String label = Draw.title(this.label);
         g.text(VibeScreen.this.font, label, this.x + 7, ty, TEXT, false);
         String v = this.get.get();
         boolean empty = v.isEmpty();
         String shown = empty && !this.focused() ? this.placeholder : v;
         if (this.focused() && System.currentTimeMillis() / 500L % 2L == 0L) {
            shown = shown + "_";
         }
         int room = this.w - 21 - VibeScreen.this.font.width(label);
         while (shown.length() > 1 && VibeScreen.this.font.width(shown) > room) {
            shown = shown.substring(1);
         }
         int col = empty && !this.focused() ? TEXT_DIM : TEXT;
         g.text(VibeScreen.this.font, shown, this.x + this.w - 7 - VibeScreen.this.font.width(shown), ty, col, false);
      }
   }

   /** Row that opens another screen when clicked. */
   public class Link extends Row {
      final Supplier<Screen> target;
      final Supplier<String> value;

      public Link(String label, Supplier<String> value, Supplier<Screen> target) {
         super(label);
         this.value = value;
         this.target = target;
      }

      @Override
      protected String value() {
         return this.value.get() + "  ›";
      }

      @Override
      protected void click(double mx, double my) {
         Screen s = this.target.get();
         if (s != null) {
            VibeScreen.this.save();
            VibeScreen.this.minecraft.gui.setScreen(s);
         }
      }
   }

   public class Dropdown extends Row {
      protected final Supplier<String[]> optionsSupplier;
      final IntSupplier get;
      final IntConsumer set;
      protected String[] options;
      static final int ITEM_H = 15;

      public Dropdown(String label, String[] options, IntSupplier get, IntConsumer set) {
         this(label, () -> options, get, set);
      }

      public Dropdown(String label, Supplier<String[]> options, IntSupplier get, IntConsumer set) {
         super(label);
         this.optionsSupplier = options;
         this.get = get;
         this.set = set;
         this.options = options.get();
      }

      protected String current() {
         int i = this.get.getAsInt();
         return i >= 0 && i < this.options.length ? this.options[i] : "Custom";
      }

      @Override
      protected String value() {
         this.options = this.optionsSupplier.get();
         return this.current() + (VibeScreen.this.openDropdown == this ? "  ▴" : "  ▾");
      }

      @Override
      protected boolean enabled() {
         return VibeScreen.this.openDropdown == this;
      }

      @Override
      protected void click(double mx, double my) {
         this.options = this.optionsSupplier.get();
         if (VibeScreen.this.openDropdown == this) {
            VibeScreen.this.closeDropdown();
         } else if (this.options.length > 0) {
            VibeScreen.this.openDropdownNow(this);
         }
      }

      int listY() {
         return this.y + this.h + 2;
      }

      int listH() {
         return this.options.length * ITEM_H + 4;
      }

      public int hoveredItem(double mx, double my) {
         int ly = this.listY() + 2;
         return mx >= this.x && mx < this.x + this.w && my >= ly && my < ly + this.options.length * ITEM_H ? (int)((my - ly) / ITEM_H) : -1;
      }

      void drawList(GuiGraphicsExtractor g, float anim, int mx, int my, boolean interactive) {
         float e = ease(anim);
         int vis = Math.max(1, Math.round(this.listH() * e));
         int ly = this.listY();
         int slide = Math.round((1.0F - e) * -6.0F);
         Draw.roundFill(g, this.x, ly, this.w, vis, Theme.radius(), alpha(0xF60E0E14, e));
         Draw.roundOutline(g, this.x, ly, this.w, vis, Theme.radius(), alpha(0x30FFFFFF, e));
         g.enableScissor(this.x, ly, this.x + this.w, ly + vis);
         int hov = interactive ? this.hoveredItem(mx, my) : -1;
         for (int i = 0; i < this.options.length; i++) {
            int iy = ly + 2 + i * ITEM_H + slide;
            boolean sel = i == this.get.getAsInt();
            if (sel) {
               Draw.roundFill(g, this.x + 2, iy, this.w - 4, ITEM_H, 3, alpha(ENABLED, e));
            }
            if (i == hov) {
               Draw.roundFill(g, this.x + 2, iy, this.w - 4, ITEM_H, 3, alpha(HOVER, e));
            }
            g.text(VibeScreen.this.font, Draw.title(this.options[i]), this.x + 10, iy + 4, alpha(!sel && i != hov ? TEXT_DIM : TEXT, e), false);
         }
         g.disableScissor();
      }

      boolean clickList(double mx, double my) {
         int i = this.hoveredItem(mx, my);
         if (i >= 0 && i < this.options.length) {
            this.set.accept(i);
            return true;
         }
         return false;
      }
   }

   /**
    * Colour choice from the shared {@link Palette}: a swatch and name on the row, a grid of swatches when open.
    * get/set use Palette indices. Pass chroma=false for things that can't animate.
    */
   public class ColorPicker extends Dropdown {
      static final int COLS = 8;
      static final int CELL_H = 14;
      final boolean chroma;

      public ColorPicker(String label, IntSupplier get, IntConsumer set) {
         this(label, true, get, set);
      }

      public ColorPicker(String label, boolean chroma, IntSupplier get, IntConsumer set) {
         super(label, chroma ? Palette.NAMES : java.util.Arrays.copyOf(Palette.NAMES, Palette.CHROMA), get, set);
         this.chroma = chroma;
      }

      @Override
      protected void draw(GuiGraphicsExtractor g) {
         super.draw(g);
         String v = Draw.title(this.value());
         int sx = this.x + this.w - 7 - VibeScreen.this.font.width(v) - 12;
         int sy = this.y + (this.h - 8) / 2;
         Draw.roundFill(g, sx, sy, 8, 8, 4, Palette.argb(this.get.getAsInt()));
         Draw.roundOutline(g, sx, sy, 8, 8, 4, 0x40FFFFFF);
      }

      int cellW() {
         return (this.w - 8) / COLS;
      }

      int gridRows() {
         return (this.options.length + COLS - 1) / COLS;
      }

      @Override
      int listH() {
         return this.gridRows() * CELL_H + 8 + 12;
      }

      @Override
      public int hoveredItem(double mx, double my) {
         int gx = this.x + 4;
         int gy = this.listY() + 4;
         if (mx < gx || mx >= gx + COLS * this.cellW() || my < gy || my >= gy + this.gridRows() * CELL_H) {
            return -1;
         }
         int i = (int)((my - gy) / CELL_H) * COLS + (int)((mx - gx) / this.cellW());
         return i < this.options.length ? i : -1;
      }

      @Override
      void drawList(GuiGraphicsExtractor g, float anim, int mx, int my, boolean interactive) {
         float e = ease(anim);
         int vis = Math.max(1, Math.round(this.listH() * e));
         int ly = this.listY();
         Draw.roundFill(g, this.x, ly, this.w, vis, 6, alpha(0xF60E0E14, e));
         Draw.roundOutline(g, this.x, ly, this.w, vis, 6, alpha(0x30FFFFFF, e));
         g.enableScissor(this.x, ly, this.x + this.w, ly + vis);
         int hov = interactive ? this.hoveredItem(mx, my) : -1;
         int sel = this.get.getAsInt();
         int cw = this.cellW();
         for (int i = 0; i < this.options.length; i++) {
            int cx = this.x + 4 + i % COLS * cw;
            int cy = ly + 4 + i / COLS * CELL_H;
            int sw = Math.min(cw - 4, CELL_H - 4);
            int sx = cx + (cw - sw) / 2;
            int sy = cy + 2;
            if (i == sel || i == hov) {
               Draw.roundOutline(g, sx - 2, sy - 2, sw + 4, sw + 4, (sw + 4) / 2, alpha(i == sel ? 0xFFFFFFFF : 0x90FFFFFF, e));
            }
            Draw.roundFill(g, sx, sy, sw, sw, sw / 2, alpha(Palette.argb(i, i * 0.04F), e));
         }
         int shown = hov >= 0 ? hov : sel;
         String name = Draw.title(Palette.name(shown));
         g.text(VibeScreen.this.font, name, this.x + (this.w - VibeScreen.this.font.width(name)) / 2, ly + 6 + this.gridRows() * CELL_H, alpha(TEXT, e), false);
         g.disableScissor();
      }
   }

   /** Reset / Done (or just Done) at the bottom of the panel. */
   private class Buttons extends Row {
      float lh;
      float rh;

      Buttons() {
         super("");
      }

      @Override
      protected String value() {
         return "";
      }

      private int split() {
         return VibeScreen.this.canReset() ? this.w / 2 : 0;
      }

      @Override
      protected void click(double mx, double my) {
         if (mx < this.x + this.split()) {
            VibeScreen.this.reset();
            VibeScreen.this.closeDropdown();
         } else {
            VibeScreen.this.onClose();
         }
      }

      @Override
      protected void draw(GuiGraphicsExtractor g) {
         int half = this.split();
         boolean in = this.contains(VibeScreen.this.mouseX, VibeScreen.this.mouseY)
            && VibeScreen.this.dragging == null
            && VibeScreen.this.openDropdown == null;
         float k = Theme.lerp(VibeScreen.this.dt, 18.0F);
         this.lh += ((in && VibeScreen.this.mouseX < this.x + half ? 1.0F : 0.0F) - this.lh) * k;
         this.rh += ((in && VibeScreen.this.mouseX >= this.x + half ? 1.0F : 0.0F) - this.rh) * k;
         if (half > 0) {
            this.button(g, this.x, half - 2, "Reset", this.lh);
            this.button(g, this.x + half + 2, this.w - half - 2, "Done", this.rh);
         } else {
            this.button(g, this.x, this.w, "Done", this.rh);
         }
      }

      void button(GuiGraphicsExtractor g, int bx, int bw, String text, float hv) {
         Draw.roundFill(g, bx, this.y, bw, this.h, Theme.radius(), ROW);
         if (hv > 0.01F) {
            Draw.roundFill(g, bx, this.y, bw, this.h, Theme.radius(), alpha(HOVER, hv));
         }
         g.text(VibeScreen.this.font, text, bx + (bw - VibeScreen.this.font.width(text)) / 2, this.y + (this.h - 8) / 2, TEXT, false);
      }
   }
}
