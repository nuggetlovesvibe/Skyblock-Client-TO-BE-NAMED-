package com.vibeaddons.features.storageoverlay;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.vibeaddons.core.Category;
import com.vibeaddons.core.Feature;
import com.vibeaddons.core.FeatureConfig;
import com.vibeaddons.core.JsonConfig;
import com.vibeaddons.core.ui.Draw;
import com.vibeaddons.core.ui.Fonts;
import com.vibeaddons.core.ui.Theme;
import com.vibeaddons.core.ui.VibeScreen;
import com.vibeaddons.core.util.Chat;
import com.vibeaddons.core.util.ContainerHooks;
import com.vibeaddons.core.util.Skyblock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Storage Overlay: remembers every Ender Chest page and backpack as you open them, then shows them all in one
 * scrollable panel beside the Storage menu (/storage). Hover for tooltips, click a page to open it.
 */
public final class StorageOverlay extends Feature {
   public static final StorageOverlay INSTANCE = new StorageOverlay();
   private static final Pattern ENDER = Pattern.compile("^Ender Chest \\((\\d+)/\\d+\\)");
   private static final Pattern BACKPACK = Pattern.compile("Backpack.*\\(Slot #(\\d+)\\)");
   private static final int SLOT = 18;
   private static final int HEADER = 13;
   private static final int PAGE_GAP = 6;
   private static final int PAD = 6;
   private static final Gson GSON = new Gson();

   /** Key "E01"/"B03" (sorted: ender chests first) → 9-wide rows of items. */
   private final Map<String, List<ItemStack>> pages = new TreeMap<>();
   private boolean loaded;
   private double scroll;
   private int contentH;

   private StorageOverlay() {
      super("storageoverlay", "Storage Overlay", "Replaces /storage with a full-screen view of every ender chest page and backpack", Category.MISC, false);
   }

   @Override
   public String icon() {
      return "▣";
   }

   @Override
   public int iconColor() {
      return 0xFFAA55FF;
   }

   @Override
   public Screen createSettingsScreen(Screen parent) {
      return new SettingsScreen(parent);
   }

   static Config c() {
      return Config.get();
   }

   @Override
   public void init() {
      Config.get();
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         if (this.isEnabled() && mc.player != null && mc.player.tickCount % 5 == 0 && mc.gui.screen() instanceof AbstractContainerScreen<?> s) {
            this.capture(s);
         }
      });
      ContainerHooks.SCROLLS.add((s, mx, my, amount) -> {
         if (!this.takesOver(s)) {
            return false;
         }
         this.scroll = this.clampScroll(this.scroll - amount * 30);
         return true;
      });
      ContainerHooks.CLICKS.add((s, e) -> {
         if (!this.takesOver(s)) {
            return false;
         }
         int[] b = this.vanillaBtn;
         if (e.x() >= b[0] && e.x() < b[0] + b[2] && e.y() >= b[1] && e.y() < b[1] + b[3]) {
            this.vanillaFor = new java.lang.ref.WeakReference<>(s);
            return true;
         }
         String key = this.pageAt(e.x(), e.y());
         if (key != null) {
            int n = Integer.parseInt(key.substring(1));
            Chat.command(key.charAt(0) == 'E' ? "enderchest " + n : "backpack " + n);
         }
         return true;
      });
   }

   /** Screen the user switched back to the normal Storage menu for (only that one; reopening shows the overlay again). */
   private java.lang.ref.WeakReference<net.minecraft.client.gui.screens.Screen> vanillaFor = new java.lang.ref.WeakReference<>(null);
   /** "Normal view" button bounds: x, y, w, h. */
   private final int[] vanillaBtn = new int[4];

   private static String title(AbstractContainerScreen<?> s) {
      return Skyblock.strip(s.getTitle().getString()).trim();
   }

   /** The Storage menu is replaced by the full-screen storage GUI. */
   public boolean takesOver(net.minecraft.client.gui.screens.Screen screen) {
      return this.isEnabled() && screen != this.vanillaFor.get() && screen instanceof AbstractContainerScreen<?> s && title(s).equals("Storage");
   }

   private void capture(AbstractContainerScreen<?> s) {
      String t = title(s);
      String key = null;
      Matcher m = ENDER.matcher(t);
      if (m.find()) {
         key = String.format("E%02d", Integer.parseInt(m.group(1)));
      } else {
         m = BACKPACK.matcher(t);
         if (m.find()) {
            key = String.format("B%02d", Integer.parseInt(m.group(1)));
         }
      }
      if (key == null) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      List<ItemStack> items = new ArrayList<>();
      boolean any = false;
      for (Slot slot : s.getMenu().slots) {
         if (slot.container == mc.player.getInventory()) {
            continue;
         }
         ItemStack st = slot.getItem().copy();
         items.add(st);
         any |= !st.isEmpty();
      }
      if (!any) {
         return; // contents not arrived yet
      }
      // The top row of every page is navigation (glass, arrows): drop it when it's all filler.
      if (items.size() > 9 && items.subList(0, 9).stream().allMatch(StorageOverlay::filler)) {
         items = new ArrayList<>(items.subList(9, items.size()));
      }
      items.replaceAll(st -> filler(st) ? ItemStack.EMPTY : st);
      this.load();
      List<ItemStack> old = this.pages.get(key);
      if (old == null || !same(old, items)) {
         this.pages.put(key, items);
         this.save();
      }
   }

   private static boolean same(List<ItemStack> a, List<ItemStack> b) {
      if (a.size() != b.size()) {
         return false;
      }
      for (int i = 0; i < a.size(); i++) {
         if (!ItemStack.matches(a.get(i), b.get(i))) {
            return false;
         }
      }
      return true;
   }

   private static boolean filler(ItemStack st) {
      if (st.isEmpty()) {
         return true;
      }
      String name = Skyblock.strip(st.getHoverName().getString()).trim();
      if (name.isEmpty() && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()).getPath().endsWith("glass_pane")) {
         return true;
      }
      return st.is(Items.ARROW) && (name.equals("Go Back") || name.equals("Next Page") || name.equals("Previous Page"))
         || st.is(Items.BARRIER) && name.equals("Close");
   }

   // ---------- drawing ----------

   private static String label(String key) {
      int n = Integer.parseInt(key.substring(1));
      return key.charAt(0) == 'E' ? "Ender Chest " + n : "Backpack " + n;
   }

   private static int pageHeight(List<ItemStack> items) {
      return HEADER + Math.max(1, (items.size() + 8) / 9) * SLOT;
   }

   private record Tile(String key, int x, int y, int w, int h) {
      boolean in(double mx, double my) {
         return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
      }
   }

   private final List<Tile> tiles = new ArrayList<>();
   private int viewTop;
   private int viewBottom;

   private double clampScroll(double v) {
      int max = Math.max(0, this.contentH - (this.viewBottom - this.viewTop));
      return Math.max(0, Math.min(max, v));
   }

   private String pageAt(double mx, double my) {
      if (my < this.viewTop || my > this.viewBottom) {
         return null;
      }
      for (Tile t : this.tiles) {
         if (t.in(mx, my)) {
            return t.key;
         }
      }
      return null;
   }

   /** Draws the whole storage GUI over the Storage menu: every page, {@code cols} per row (3 when they fit). */
   public void renderFull(AbstractContainerScreen<?> s, GuiGraphicsExtractor g, int mx, int my) {
      this.load();
      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      int sw = s.width;
      int sh = s.height;
      g.fill(0, 0, sw, sh, 0xC0000000);
      int tileW = 9 * SLOT;
      int gap = 10;
      int cols = Math.max(1, Math.min(c().columns, (sw - 24 + gap) / (tileW + gap)));
      int panelW = cols * tileW + (cols - 1) * gap + PAD * 2 + 4;
      int px = (sw - panelW) / 2;
      int py = 8;
      int ph = sh - 16;
      Draw.roundFill(g, px, py, panelW, ph, 8, 0xF00E0E12);
      Draw.roundOutline(g, px, py, panelW, ph, 8, 0x30FFFFFF);
      String title = "Storage";
      Fonts.text(g, font, title, px + (panelW - Fonts.width(font, title)) / 2, py + 7, Theme.accent(), true);
      String hint = "Click a page to open it  •  Scroll to see more";
      Fonts.text(g, font, hint, px + (panelW - Fonts.width(font, hint)) / 2, py + 19, 0xFF8A8A96, false);
      String nv = "Normal view";
      int nbw = Fonts.width(font, nv) + 12;
      int nbx = px + panelW - nbw - 6;
      int nby = py + 5;
      boolean bh = mx >= nbx && mx < nbx + nbw && my >= nby && my < nby + 14;
      Draw.roundFill(g, nbx, nby, nbw, 14, 4, bh ? Theme.accent(0.45F) : 0x22FFFFFF);
      Fonts.text(g, font, nv, nbx + 6, nby + 3, bh ? 0xFFFFFFFF : 0xFFC8C8D0, false);
      this.vanillaBtn[0] = nbx;
      this.vanillaBtn[1] = nby;
      this.vanillaBtn[2] = nbw;
      this.vanillaBtn[3] = 14;
      this.viewTop = py + 32;
      this.viewBottom = py + ph - PAD;
      this.tiles.clear();
      if (this.pages.isEmpty()) {
         String a = "Open each Ender Chest page and backpack once";
         String b = "(from this menu) and they will show up here.";
         Fonts.text(g, font, a, px + (panelW - Fonts.width(font, a)) / 2, this.viewTop + 20, 0xFFB0B0BA, false);
         Fonts.text(g, font, b, px + (panelW - Fonts.width(font, b)) / 2, this.viewTop + 32, 0xFFB0B0BA, false);
         return;
      }
      // Lay out rows of `cols` pages; a row is as tall as its tallest page.
      int left = px + PAD + 2;
      int y = 0;
      List<Map.Entry<String, List<ItemStack>>> list = new ArrayList<>(this.pages.entrySet());
      for (int i = 0; i < list.size(); i += cols) {
         int rowH = 0;
         for (int j = i; j < Math.min(list.size(), i + cols); j++) {
            Map.Entry<String, List<ItemStack>> e = list.get(j);
            int h = pageHeight(e.getValue());
            this.tiles.add(new Tile(e.getKey(), left + (j - i) * (tileW + gap), y, tileW, h));
            rowH = Math.max(rowH, h);
         }
         y += rowH + PAGE_GAP + 4;
      }
      this.contentH = y;
      this.scroll = this.clampScroll(this.scroll);
      int off = this.viewTop - (int)this.scroll;
      List<Tile> placed = new ArrayList<>();
      for (Tile t : this.tiles) {
         placed.add(new Tile(t.key, t.x, t.y + off, t.w, t.h));
      }
      this.tiles.clear();
      this.tiles.addAll(placed);
      g.enableScissor(px + 1, this.viewTop - 2, px + panelW - 1, this.viewBottom);
      ItemStack hovered = ItemStack.EMPTY;
      String hoveredPage = null;
      boolean inView = my >= this.viewTop && my <= this.viewBottom;
      for (Tile t : this.tiles) {
         if (t.y + t.h < this.viewTop || t.y > this.viewBottom) {
            continue;
         }
         List<ItemStack> items = this.pages.get(t.key);
         boolean over = inView && t.in(mx, my);
         Draw.roundFill(g, t.x - 3, t.y - 2, t.w + 6, t.h + 4, 5, over ? 0xFF1C1C26 : 0xFF15151C);
         if (over) {
            Draw.roundOutline(g, t.x - 3, t.y - 2, t.w + 6, t.h + 4, 5, Theme.accent());
            hoveredPage = t.key;
         }
         Fonts.text(g, font, label(t.key), t.x + 1, t.y + 2, over ? Theme.accent() : 0xFFFFFFFF, false);
         for (int i = 0; i < items.size(); i++) {
            int sx = t.x + i % 9 * SLOT;
            int sy = t.y + HEADER + i / 9 * SLOT;
            Draw.roundFill(g, sx + 1, sy + 1, SLOT - 2, SLOT - 2, 3, 0xFF23232B);
            ItemStack st = items.get(i);
            if (!st.isEmpty()) {
               g.item(st, sx + 1, sy + 1);
               g.itemDecorations(font, st, sx + 1, sy + 1);
               if (over && mx >= sx && mx < sx + SLOT && my >= sy && my < sy + SLOT) {
                  g.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0x60FFFFFF);
                  hovered = st;
               }
            }
         }
      }
      g.disableScissor();
      int track = this.viewBottom - this.viewTop;
      if (this.contentH > track) {
         int bar = Math.max(20, track * track / this.contentH);
         int by = this.viewTop + (int)((track - bar) * (this.scroll / Math.max(1, this.contentH - track)));
         Draw.roundFill(g, px + panelW - 5, by, 3, bar, 1, 0x80FFFFFF);
      }
      if (!hovered.isEmpty()) {
         g.setTooltipForNextFrame(font, hovered, mx, my);
      } else if (hoveredPage != null) {
         g.setTooltipForNextFrame(font, net.minecraft.network.chat.Component.literal("Click to open " + label(hoveredPage)), mx, my);
      }
   }

   // ---------- saving ----------

   private static Path file() {
      return FeatureConfig.dir().resolve("storage_cache.json");
   }

   private static RegistryOps<JsonElement> ops() {
      Minecraft mc = Minecraft.getInstance();
      HolderLookup.Provider reg = mc.level != null ? mc.level.registryAccess() : null;
      return reg == null ? null : RegistryOps.create(JsonOps.INSTANCE, reg);
   }

   private void load() {
      if (this.loaded) {
         return;
      }
      RegistryOps<JsonElement> ops = ops();
      if (ops == null) {
         return;
      }
      this.loaded = true;
      try {
         Path f = file();
         if (!Files.exists(f)) {
            return;
         }
         JsonObject root = GSON.fromJson(Files.readString(f), JsonObject.class);
         for (Map.Entry<String, JsonElement> e : root.entrySet()) {
            List<ItemStack> items = new ArrayList<>();
            for (JsonElement el : e.getValue().getAsJsonArray()) {
               items.add(ItemStack.OPTIONAL_CODEC.parse(ops, el).result().orElse(ItemStack.EMPTY));
            }
            this.pages.putIfAbsent(e.getKey(), items);
         }
      } catch (Exception ignored) {
      }
   }

   private void save() {
      RegistryOps<JsonElement> ops = ops();
      if (ops == null) {
         return;
      }
      JsonObject root = new JsonObject();
      for (Map.Entry<String, List<ItemStack>> e : this.pages.entrySet()) {
         JsonArray arr = new JsonArray();
         for (ItemStack st : e.getValue()) {
            arr.add(ItemStack.OPTIONAL_CODEC.encodeStart(ops, st).result().orElse(new JsonObject()));
         }
         root.add(e.getKey(), arr);
      }
      try {
         Files.createDirectories(FeatureConfig.dir());
         Files.writeString(file(), GSON.toJson(root));
      } catch (Exception ignored) {
      }
   }

   void clear() {
      this.pages.clear();
      this.loaded = true;
      try {
         Files.deleteIfExists(file());
      } catch (Exception ignored) {
      }
   }

   public static final class Config {
      private static Config instance;
      /** Pages per row (fewer when the screen is too narrow). */
      public int columns = 3;

      public static Config get() {
         if (instance == null) {
            instance = JsonConfig.load("storageoverlay", Config.class, Config::new);
         }
         return instance;
      }

      public void save() {
         JsonConfig.save("storageoverlay", this);
      }
   }

   static final class SettingsScreen extends VibeScreen {
      SettingsScreen(Screen parent) {
         super("Storage Overlay", parent);
      }

      @Override
      protected void buildRows() {
         Config c = Config.get();
         this.rows.add(new Toggle("Enabled", INSTANCE::isEnabled, INSTANCE::setEnabled));
         this.rows.add(new Slider("Pages per row", 1.0, 5.0, 1.0, () -> c.columns, v -> c.columns = (int)Math.round(v), v -> String.valueOf(Math.round(v))));
         this.rows.add(new Link("Forget saved pages", () -> "Clear", () -> {
            INSTANCE.clear();
            return null;
         }));
      }

      @Override
      protected void save() {
         Config.get().save();
      }
   }
}
