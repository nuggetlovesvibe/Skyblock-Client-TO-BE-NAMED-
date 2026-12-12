package com.vibeaddons.features.itemvalue;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.vibeaddons.core.Category;
import com.vibeaddons.core.Feature;
import com.vibeaddons.core.JsonConfig;
import com.vibeaddons.core.ui.VibeScreen;
import com.vibeaddons.core.util.ItemData;
import com.vibeaddons.core.util.Skyblock;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Item Value: adds the item's price to the bottom of its tooltip. Bazaar items show instant buy / sell from
 * Hypixel's Bazaar API (refreshed every minute); everything else shows the lowest BIN on the Auction House from
 * public lowest-BIN trackers (refreshed every 5 minutes). Pets and enchanted books are looked up by tier / level.
 */
public final class ItemValue extends Feature {
   public static final ItemValue INSTANCE = new ItemValue();
   private static final String BAZAAR = "https://api.hypixel.net/v2/skyblock/bazaar";
   private static final String[] BIN_SOURCES = {"https://lb.tricked.dev/lowestbins", "https://sky.coflnet.com/api/prices/neu"};
   private static final String[] TIERS = {"COMMON", "UNCOMMON", "RARE", "EPIC", "LEGENDARY", "MYTHIC"};
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
   private static final Gson GSON = new Gson();

   /** id → {instant buy, instant sell}. */
   private static volatile Map<String, double[]> bazaar = Map.of();
   private static volatile Map<String, Double> bins = Map.of();
   private static long bazaarAt;
   private static long binsAt;
   private static boolean bazaarBusy;
   private static boolean binsBusy;

   private ItemValue() {
      super("itemvalue", "Item Value", "Adds Bazaar prices or the lowest Auction House BIN to the bottom of item tooltips", Category.MISC, false);
   }

   @Override
   public String icon() {
      return "$";
   }

   @Override
   public int iconColor() {
      return 0xFFFFD700;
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
         if (this.isEnabled() && mc.player != null) {
            refresh(false);
         }
      });
      ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
         if (this.isEnabled() && Skyblock.inSkyblock()) {
            try {
               append(stack, lines);
            } catch (Throwable ignored) {
            }
         }
      });
   }

   /**
    * Price of one item by its price-list key (see {@link #key}): Bazaar instant-sell (or sell-offer) price, else lowest BIN,
    * else 0. Keeps the price lists loaded even when the tooltip module is off.
    */
   public static double unitPrice(String key, boolean sellOffer) {
      refresh(false);
      if (key == null) {
         return 0.0;
      }
      double[] bz = bazaar.get(key);
      if (bz == null && key.contains(";")) {
         String[] parts = key.split(";");
         bz = bazaar.get("ENCHANTMENT_" + parts[0] + "_" + parts[1]);
      }
      if (bz != null) {
         return sellOffer ? bz[0] : bz[1];
      }
      Double bin = bins.get(key);
      return bin == null ? 0.0 : bin;
   }

   /** Price-list key of a stack, or null. */
   public static String priceKey(ItemStack stack) {
      try {
         return key(stack);
      } catch (Exception e) {
         return null;
      }
   }

   static void refresh(boolean force) {
      long now = System.currentTimeMillis();
      if (!bazaarBusy && (force || now - bazaarAt > 60_000L)) {
         bazaarBusy = true;
         bazaarAt = now;
         CompletableFuture.runAsync(ItemValue::loadBazaar).whenComplete((v, t) -> bazaarBusy = false);
      }
      if (!binsBusy && (force || now - binsAt > 300_000L)) {
         binsBusy = true;
         binsAt = now;
         CompletableFuture.runAsync(ItemValue::loadBins).whenComplete((v, t) -> binsBusy = false);
      }
   }

   private static String get(String url) throws Exception {
      HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
         .header("User-Agent", "VibeAddons").GET().build(), HttpResponse.BodyHandlers.ofString());
      return r.statusCode() == 200 ? r.body() : null;
   }

   private static void loadBazaar() {
      try {
         String body = get(BAZAAR);
         if (body == null) {
            return;
         }
         JsonObject products = GSON.fromJson(body, JsonObject.class).getAsJsonObject("products");
         Map<String, double[]> out = new HashMap<>();
         for (Map.Entry<String, JsonElement> e : products.entrySet()) {
            JsonObject q = e.getValue().getAsJsonObject().getAsJsonObject("quick_status");
            if (q != null) {
               out.put(e.getKey(), new double[]{q.get("buyPrice").getAsDouble(), q.get("sellPrice").getAsDouble()});
            }
         }
         bazaar = out;
      } catch (Exception ignored) {
         bazaarAt = System.currentTimeMillis() - 45_000L; // retry soon
      }
   }

   private static void loadBins() {
      Map<String, Double> out = new HashMap<>();
      for (String src : BIN_SOURCES) {
         try {
            String body = get(src);
            if (body == null) {
               continue;
            }
            JsonObject o = GSON.fromJson(body, JsonObject.class);
            for (Map.Entry<String, JsonElement> e : o.entrySet()) {
               if (e.getValue().isJsonPrimitive()) {
                  out.putIfAbsent(e.getKey(), e.getValue().getAsDouble());
               }
            }
         } catch (Exception ignored) {
         }
      }
      if (!out.isEmpty()) {
         bins = out;
      } else {
         binsAt = System.currentTimeMillis() - 240_000L;
      }
   }

   /** The price-list name of an item: its SkyBlock id, or NAME;tier for pets and NAME;level for single-enchant books. */
   static String key(ItemStack stack) {
      String id = ItemData.id(stack);
      if (id.isEmpty()) {
         return null;
      }
      CompoundTag tag = ItemData.tag(stack);
      if (id.equals("PET") && tag != null) {
         String info = tag.getStringOr("petInfo", "");
         if (!info.isEmpty()) {
            JsonObject p = GSON.fromJson(info, JsonObject.class);
            String type = p.has("type") ? p.get("type").getAsString() : "";
            String tier = p.has("tier") ? p.get("tier").getAsString() : "";
            for (int i = 0; i < TIERS.length; i++) {
               if (TIERS[i].equals(tier)) {
                  return type + ";" + i;
               }
            }
         }
      }
      if (id.equals("ENCHANTED_BOOK") && tag != null) {
         CompoundTag ench = tag.getCompoundOrEmpty("enchantments");
         if (ench.size() == 1) {
            String name = ench.keySet().iterator().next();
            return name.toUpperCase(Locale.ROOT) + ";" + ench.getIntOr(name, 1);
         }
      }
      return id;
   }

   private static void append(ItemStack stack, List<Component> lines) {
      String key = key(stack);
      if (key == null) {
         return;
      }
      Config c = c();
      int count = Math.max(1, stack.getCount());
      boolean multiply = c.multiplyStack && count > 1;
      double[] bz = bazaar.get(key);
      if (bz == null && key.contains(";")) {
         // Books on the Bazaar: ENCHANTMENT_ULTIMATE_WISE_5.
         String[] parts = key.split(";");
         bz = bazaar.get("ENCHANTMENT_" + parts[0] + "_" + parts[1]);
      }
      Double bin = bins.get(key);
      if (bz == null && bin == null) {
         return;
      }
      if (c.blankLine) {
         lines.add(Component.empty());
      }
      String suffix = multiply ? " §8(x" + count + ")" : "";
      if (bz != null) {
         double buy = bz[0] * (multiply ? count : 1);
         double sell = bz[1] * (multiply ? count : 1);
         if (c.showBuy) {
            lines.add(Component.literal("§6Bazaar Buy: §e" + coins(buy) + suffix));
         }
         if (c.showSell) {
            lines.add(Component.literal("§6Bazaar Sell: §e" + coins(sell) + suffix));
         }
      } else {
         lines.add(Component.literal("§6Lowest BIN: §e" + coins(bin * (multiply ? count : 1)) + suffix));
      }
   }

   static String coins(double v) {
      if (!c().shortNumbers) {
         return String.format(Locale.ROOT, "%,.0f coins", v);
      }
      if (v >= 1e9) return String.format(Locale.ROOT, "%.2fB", v / 1e9);
      if (v >= 1e6) return String.format(Locale.ROOT, "%.2fM", v / 1e6);
      if (v >= 1e3) return String.format(Locale.ROOT, "%.1fk", v / 1e3);
      return String.format(Locale.ROOT, "%.1f", v);
   }

   public static final class Config {
      private static Config instance;
      public boolean showBuy = true;
      public boolean showSell = true;
      public boolean multiplyStack = true;
      public boolean shortNumbers = true;
      public boolean blankLine = true;

      public static Config get() {
         if (instance == null) {
            instance = JsonConfig.load("itemvalue", Config.class, Config::new);
         }
         return instance;
      }

      public void save() {
         JsonConfig.save("itemvalue", this);
      }
   }

   static final class SettingsScreen extends VibeScreen {
      SettingsScreen(Screen parent) {
         super("Item Value", parent);
      }

      @Override
      protected void buildRows() {
         Config c = Config.get();
         this.rows.add(new Toggle("Enabled", INSTANCE::isEnabled, INSTANCE::setEnabled));
         this.rows.add(new Toggle("Bazaar instant buy price", () -> c.showBuy, v -> c.showBuy = v));
         this.rows.add(new Toggle("Bazaar instant sell price", () -> c.showSell, v -> c.showSell = v));
         this.rows.add(new Toggle("Price for the whole stack", () -> c.multiplyStack, v -> c.multiplyStack = v));
         this.rows.add(new Toggle("Short numbers (1.2M)", () -> c.shortNumbers, v -> c.shortNumbers = v));
         this.rows.add(new Toggle("Empty line above price", () -> c.blankLine, v -> c.blankLine = v));
         this.rows.add(new Link("Refresh prices now", () -> bazaar.size() + " bz / " + bins.size() + " ah", () -> {
            refresh(true);
            return null;
         }));
      }

      @Override
      protected boolean canReset() {
         return true;
      }

      @Override
      protected boolean reset() {
         JsonConfig.assign(Config.get(), new Config());
         this.rebuild();
         return true;
      }

      @Override
      protected void save() {
         Config.get().save();
      }
   }
}
