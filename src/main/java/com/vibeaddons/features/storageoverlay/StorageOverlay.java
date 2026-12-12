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
   private int[] box;

   private StorageOverlay() {
      super("storageoverlay", "Storage Overlay", "All your ender chest pages and backpacks in one scrollable panel beside /storage", Category.MISC, false);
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
      ContainerHooks.OVERLAYS.add(this::draw);
      ContainerHooks.SCROLLS.add((s, mx, my, amount) -> {
         if (this.box == null || !this.shownOn(s) || !this.inBox(mx, my)) {
            return false;
         }
         this.scroll = clampScroll(this.scroll - amount * 24);
         return true;
      });
      ContainerHooks.CLICKS.add((s, e) -> {
         if (this.box == null || !this.shownOn(s) || !this.inBox(e.x(), e.y())) {
            return false;
         }
         String key = this.pageAt(e.y());
         if (key != null) {
            int n = Integer.parseInt(key.substring(1));
            Chat.command(key.charAt(0) == 'E' ? "enderchest " + n : "backpack " + n);
         }
         return true;
      });
   }

   private static String title(AbstractContainerScreen<?> s) {
      return Skyblock.strip(s.getTitle().getString()).trim();
   }

   private boolean shownOn(AbstractContainerScreen<?> s) {
      String t = title(s);
      return t.equals("Storage") || (c().showOnPages && (ENDER.matcher(t).find() || BACKPACK.matcher(t).find()));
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
      return HEADER + (items.size() + 8) / 9 * SLOT + PAGE_GAP;
   }

   private boolean inBox(double x, double y) {
      return this.box != null && x >= this.box[0] && x < this.box[0] + this.box[2] && y >= this.box[1] && y < this.box[1] + this.box[3];
   }

   private double clampScroll(double v) {
      int max = this.box == null ? 0 : Math.max(0, this.contentH - (this.box[3] - PAD * 2));
      return Math.max(0, Math.min(max, v));
   }

   private String pageAt(double my) {
      int y = this.box[1] + PAD - (int)this.scroll;
      for (Map.Entry<String, List<ItemStack>> e : this.pages.entrySet()) {
         int h = pageHeight(e.getValue());
         if (my >= y && my < y + h - PAGE_GAP) {
            return e.getKey();
         }
         y += h;
      }
      return null;
   }

   private void draw(AbstractContainerScreen<?> s, GuiGraphicsExtractor g, int mx, int my) {
      if (!this.isEnabled() || !this.shownOn(s)) {
         this.box = null;
         return;
      }
      this.load();
      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      int w = 9 * SLOT + PAD * 2;
      int x = s.leftPos + s.imageWidth + 6;
      if (x + w > s.width - 2) {
         x = Math.max(2, s.leftPos - w - 6); // no room on the right: go left
      }
      int y = Math.max(4, s.topPos - 20);
      int h = Math.min(s.height - y - 4, Math.max(s.imageHeight + 40, 120));
      this.box = new int[]{x, y, w, h};
      Draw.roundFill(g, x, y, w, h, 6, 0xF00E0E12);
      Draw.roundOutline(g, x, y, w, h, 6, 0x30FFFFFF);
      this.contentH = 0;
      for (List<ItemStack> p : this.pages.values()) {
         this.contentH += pageHeight(p);
      }
      this.scroll = this.clampScroll(this.scroll);
      if (this.pages.isEmpty()) {
         Fonts.text(g, font, "Open each Ender Chest page", x + PAD, y + PAD, 0xFFB0B0BA, false);
         Fonts.text(g, font, "and backpack once to fill", x + PAD, y + PAD + 11, 0xFFB0B0BA, false);
         Fonts.text(g, font, "this overlay.", x + PAD, y + PAD + 22, 0xFFB0B0BA, false);
         return;
      }
      g.enableScissor(x + 1, y + PAD - 2, x + w - 1, y + h - PAD + 2);
      int py = y + PAD - (int)this.scroll;
      ItemStack hovered = ItemStack.EMPTY;
      String hoveredPage = null;
      for (Map.Entry<String, List<ItemStack>> e : this.pages.entrySet()) {
         List<ItemStack> items = e.getValue();
         int ph = pageHeight(items);
         if (py + ph >= y && py <= y + h) {
            boolean headHover = this.inBox(mx, my) && my >= py && my < py + HEADER;
            Fonts.text(g, font, label(e.getKey()), x + PAD, py + 2, headHover ? Theme.accent() : 0xFFFFFFFF, false);
            if (headHover) {
               hoveredPage = e.getKey();
            }
            for (int i = 0; i < items.size(); i++) {
               int sx = x + PAD + i % 9 * SLOT;
               int sy = py + HEADER + i / 9 * SLOT;
               Draw.roundFill(g, sx + 1, sy + 1, SLOT - 2, SLOT - 2, 3, 0xFF23232B);
               ItemStack st = items.get(i);
               if (!st.isEmpty()) {
                  g.item(st, sx + 1, sy + 1);
                  g.itemDecorations(font, st, sx + 1, sy + 1);
                  if (this.inBox(mx, my) && mx >= sx && mx < sx + SLOT && my >= sy && my < sy + SLOT) {
                     g.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0x60FFFFFF);
                     hovered = st;
                  }
               }
            }
         }
         py += ph;
      }
      g.disableScissor();
      if (this.contentH > h - PAD * 2) {
         int track = h - PAD * 2;
         int bar = Math.max(16, track * track / this.contentH);
         int by = y + PAD + (int)((track - bar) * (this.scroll / Math.max(1, this.contentH - track)));
         Draw.roundFill(g, x + w - 4, by, 2, bar, 1, 0x80FFFFFF);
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
      public boolean showOnPages = false;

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
         this.rows.add(new Toggle("Also show on ender chest / backpack pages", () -> c.showOnPages, v -> c.showOnPages = v));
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
