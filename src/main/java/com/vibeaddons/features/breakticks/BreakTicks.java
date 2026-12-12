package com.vibeaddons.features.breakticks;

import com.vibeaddons.VibeAddons;
import com.vibeaddons.core.Category;
import com.vibeaddons.core.Feature;
import com.vibeaddons.core.JsonConfig;
import com.vibeaddons.core.hud.HudEditorScreen;
import com.vibeaddons.core.hud.HudLayout;
import com.vibeaddons.core.hud.HudPos;
import com.vibeaddons.core.hud.HudStyle;
import com.vibeaddons.core.hud.PosElement;
import com.vibeaddons.core.ui.Colors;
import com.vibeaddons.core.ui.Fonts;
import com.vibeaddons.core.ui.VibeScreen;
import com.vibeaddons.core.util.ServerStats;
import com.vibeaddons.core.util.Skyblock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Break Ticks: how many ticks the block you're looking at takes to break with your SkyBlock mining speed
 * (ticks = 30 × strength ÷ speed, at least 4, or 1 when speed ≥ 60 × strength), with a ping-adjusted number for ping gliding.
 */
public final class BreakTicks extends Feature {
   public static final BreakTicks INSTANCE = new BreakTicks();
   private static final Pattern TAB_SPEED = Pattern.compile("Mining Speed:\\s*\\S?\\s*([\\d,]+)");

   private record Hard(String name, int strength) {
   }

   private static final Map<String, Hard> BLOCKS = new HashMap<>();
   private static final String[] GEM_COLORS = {"red", "orange", "purple", "lime", "light_blue", "yellow", "magenta", "white", "black", "blue", "brown", "green"};
   private static final String[] GEM_NAMES = {"Ruby", "Amber", "Amethyst", "Jade", "Sapphire", "Topaz", "Jasper", "Opal", "Onyx", "Aquamarine", "Citrine", "Peridot"};
   private static final int[] GEM_STRENGTH = {2300, 3000, 3000, 3000, 3000, 3800, 4800, 3000, 5200, 5200, 5200, 5200};

   static {
      put("Gray Mithril", 500, "gray_wool", "cyan_terracotta");
      put("Green Mithril", 800, "prismarine", "prismarine_bricks", "dark_prismarine");
      put("Blue Mithril", 1500, "light_blue_wool");
      put("Titanium", 2000, "polished_diorite");
      put("Glacite", 6000, "packed_ice");
      put("Umber", 5600, "terracotta", "brown_terracotta", "smooth_red_sandstone");
      put("Tungsten", 5600, "clay");
      put("Obsidian", 500, "obsidian");
      put("End Stone", 30, "end_stone");
      put("Netherrack", 4, "netherrack");
      put("Diamond Block", 50, "diamond_block");
      for (int i = 0; i < GEM_COLORS.length; i++) {
         put(GEM_NAMES[i] + " Gemstone", GEM_STRENGTH[i], GEM_COLORS[i] + "_stained_glass", GEM_COLORS[i] + "_stained_glass_pane");
      }
   }

   private static void put(String name, int strength, String... ids) {
      for (String id : ids) {
         BLOCKS.put(id, new Hard(name, strength));
      }
   }

   private int tabSpeed = -1;
   private String blockName;
   private int strength;
   private BlockPos lastPos;

   private BreakTicks() {
      super("breakticks", "Break Ticks", "How many ticks the block you look at takes to break, for ping gliding", Category.MINING, false);
   }

   @Override
   public String icon() {
      return "⏱";
   }

   @Override
   public int iconColor() {
      return 0xFF55FFFF;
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
      HudPos def = new HudPos();
      def.copy(new Config().pos);
      HudLayout.register(new PosElement("Break Ticks", () -> c().pos, def, () -> this.size(true)[0], () -> this.size(true)[1],
         g -> this.draw(g, true), () -> c().save(), this::isEnabled));
      HudElementRegistry.attachElementAfter(VanillaHudElements.OVERLAY_MESSAGE, VibeAddons.id("break_ticks"), (g, delta) -> {
         Minecraft mc = Minecraft.getInstance();
         if (!this.isEnabled() || mc.player == null || mc.gui.screen() instanceof HudEditorScreen || this.blockName == null) {
            return;
         }
         Config c = c();
         int w = mc.getWindow().getGuiScaledWidth();
         int h = mc.getWindow().getGuiScaledHeight();
         g.pose().pushMatrix();
         g.pose().translate(c.pos.x(w), c.pos.y(h));
         g.pose().scale(c.pos.scale, c.pos.scale);
         this.draw(g, false);
         g.pose().popMatrix();
      });
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         if (!this.isEnabled() || mc.player == null || mc.level == null) {
            this.blockName = null;
            return;
         }
         if (mc.player.tickCount % 20 == 0) {
            this.readTab(mc);
         }
         this.blockName = null;
         HitResult hit = mc.hitResult;
         if (hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK) {
            BlockState st = mc.level.getBlockState(bh.getBlockPos());
            Hard hd = hardness(st);
            if (hd != null) {
               this.blockName = hd.name;
               this.strength = hd.strength;
               this.lastPos = bh.getBlockPos();
            } else if (c().showUnknown) {
               this.blockName = st.getBlock().getName().getString();
               this.strength = 0;
            }
         }
      });
   }

   private static boolean miningIsland() {
      String a = Skyblock.area().toLowerCase(Locale.ROOT);
      return a.contains("mines") || a.contains("crystal") || a.contains("glacite") || a.contains("mineshaft") || a.contains("dwarven")
         || a.contains("jungle") || a.contains("goblin") || a.contains("precursor") || a.contains("magma") || a.contains("nucleus")
         || a.contains("fairy grotto") || a.contains("divan") || a.contains("lava springs") || a.contains("royal") || a.contains("cliffside")
         || a.contains("rampart") || a.contains("upper") || a.contains("forge") || a.contains("far reserve") || a.contains("great ice wall")
         || a.contains("tunnels") || a.contains("basecamp");
   }

   private static Hard hardness(BlockState st) {
      String id = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
      Hard h = BLOCKS.get(id);
      if (h != null) {
         return h;
      }
      boolean mines = miningIsland();
      String area = Skyblock.area().toLowerCase(Locale.ROOT);
      boolean glacite = area.contains("glacite") || area.contains("mineshaft") || area.contains("tunnels") || area.contains("basecamp");
      switch (id) {
         case "stone", "stone_bricks", "infested_stone" -> {
            return mines ? new Hard("Hard Stone", 50) : new Hard("Stone", 15);
         }
         case "cobblestone" -> {
            return glacite ? new Hard("Tungsten", 5600) : new Hard("Cobblestone", 20);
         }
         case "coal_ore", "iron_ore", "gold_ore", "lapis_ore", "redstone_ore", "emerald_ore", "diamond_ore", "nether_quartz_ore",
            "coal_block", "iron_block", "gold_block", "lapis_block", "redstone_block", "emerald_block", "quartz_block" -> {
            String name = st.getBlock().getName().getString();
            return mines ? new Hard(name, 600) : id.endsWith("_block") ? null : new Hard(name, 30);
         }
         default -> {
            return null;
         }
      }
   }

   private void readTab(Minecraft mc) {
      if (mc.getConnection() == null) {
         return;
      }
      int found = -1;
      for (PlayerInfo info : new ArrayList<>(mc.getConnection().getListedOnlinePlayers())) {
         Component name = info.getTabListDisplayName();
         if (name == null) {
            continue;
         }
         Matcher m = TAB_SPEED.matcher(Skyblock.strip(name.getString()));
         if (m.find()) {
            try {
               found = Integer.parseInt(m.group(1).replace(",", ""));
            } catch (NumberFormatException ignored) {
            }
            break;
         }
      }
      this.tabSpeed = found;
   }

   private int speed() {
      Config c = c();
      if (c.manualSpeed > 0 && (c.alwaysManual || this.tabSpeed <= 0)) {
         return c.manualSpeed;
      }
      return this.tabSpeed;
   }

   /** Ticks to break, or -1 if unknown. */
   static int ticks(int strength, int speed) {
      if (strength <= 0 || speed <= 0) {
         return -1;
      }
      if (speed >= strength * 60) {
         return 1;
      }
      return Math.max(4, Math.round(30.0F * strength / speed));
   }

   private List<String[]> lines(boolean preview) {
      Config c = c();
      String name = this.blockName;
      int str = this.strength;
      int speed = this.speed();
      if (preview && name == null) {
         name = "Ruby Gemstone";
         str = 2300;
         if (speed <= 0) {
            speed = 3450;
         }
      }
      List<String[]> out = new ArrayList<>();
      int t = ticks(str, speed);
      String top = c.showBlock ? name + ": " : "";
      if (t < 0) {
         out.add(new String[]{top, speed <= 0 ? "no mining speed" : "unknown"});
         if (speed <= 0) {
            out.add(new String[]{"", "§7add Stats to your tab list, or set it in settings"});
         }
         return out;
      }
      out.add(new String[]{top, t + " ticks" + (c.showMs ? " §7(" + t * 50 + "ms)" : "")});
      if (c.showPing) {
         int ping = Math.max(0, ServerStats.ping());
         int pingTicks = Math.round(ping / 50.0F);
         out.add(new String[]{"Glide: ", Math.max(1, t - pingTicks) + " ticks §7(-" + pingTicks + " for " + ping + "ms)"});
      }
      if (c.showDetails) {
         out.add(new String[]{"", "§7" + String.format(Locale.ROOT, "%,d", str) + " strength · " + String.format(Locale.ROOT, "%,d", speed) + " speed"});
      }
      return out;
   }

   private int[] size(boolean preview) {
      return size(this.lines(preview));
   }

   private static int[] size(List<String[]> ls) {
      Font f = Minecraft.getInstance().font;
      int w = 0;
      for (String[] l : ls) {
         w = Math.max(w, Fonts.width(f, l[0] + l[1]));
      }
      return new int[]{w + HudStyle.padX() * 2, HudStyle.lineBoxH() + (ls.size() - 1) * 10};
   }

   private void draw(GuiGraphicsExtractor g, boolean preview) {
      Config c = c();
      Font f = Minecraft.getInstance().font;
      // Lines are built once per draw, not once for the size and again to draw.
      List<String[]> ls = this.lines(preview);
      int[] sz = size(ls);
      if (c.background || HudStyle.wabi()) {
         HudStyle.box(g, sz[0], sz[1], c.background ? c.opacity : 0, c.outline);
      }
      int y = HudStyle.textY(HudStyle.lineBoxH());
      for (String[] l : ls) {
         int x = HudStyle.padX();
         if (!l[0].isEmpty()) {
            text(g, f, l[0], x, y, Colors.argb(c.nameColor), c.textShadow);
            x += Fonts.width(f, l[0]);
         }
         text(g, f, l[1], x, y, Colors.argb(c.valueColor), c.textShadow);
         y += 10;
      }
   }

   private static void text(GuiGraphicsExtractor g, Font f, String s, int x, int y, int color, boolean shadow) {
      if (HudStyle.wabi()) {
         HudStyle.text(g, f, s, x, y, color);
      } else {
         Fonts.text(g, f, s, x, y, color, shadow);
      }
   }

   public static final class Config {
      private static Config instance;
      public int manualSpeed = 0;
      public boolean alwaysManual = false;
      public boolean showBlock = true;
      public boolean showMs = true;
      public boolean showPing = true;
      public boolean showDetails = false;
      public boolean showUnknown = false;
      public int nameColor = 11;
      public int valueColor = 15;
      public boolean background = true;
      public int opacity = 60;
      public boolean outline = true;
      public boolean textShadow = true;
      public HudPos pos = new HudPos(0.52F, 0.55F);

      public static Config get() {
         if (instance == null) {
            instance = JsonConfig.load("breakticks", Config.class, Config::new);
            if (instance.pos == null) instance.pos = new Config().pos;
         }
         return instance;
      }

      public void save() {
         JsonConfig.save("breakticks", this);
      }
   }

   static final class SettingsScreen extends VibeScreen {
      SettingsScreen(Screen parent) {
         super("Break Ticks", parent);
      }

      @Override
      protected void buildRows() {
         Config c = Config.get();
         this.rows.add(new Toggle("Enabled", INSTANCE::isEnabled, INSTANCE::setEnabled));
         this.rows.add(new Link("Move / resize", () -> "Edit GUI", () -> new HudEditorScreen(this)));
         this.rows.add(new Header("Mining speed"));
         this.rows.add(new Link("From tab list", () -> INSTANCE.tabSpeed > 0 ? String.format(Locale.ROOT, "%,d", INSTANCE.tabSpeed) : "not found", () -> null));
         this.rows.add(new Slider("Manual speed (0 = off)", 0.0, 15000.0, 50.0, () -> c.manualSpeed, v -> c.manualSpeed = (int)Math.round(v), v -> v <= 0 ? "Off" : String.format(Locale.ROOT, "%,d", Math.round(v))));
         this.rows.add(new Toggle("Always use manual speed", () -> c.alwaysManual, v -> c.alwaysManual = v));
         this.rows.add(new Header("Show"));
         this.rows.add(new Toggle("Block name", () -> c.showBlock, v -> c.showBlock = v));
         this.rows.add(new Toggle("Milliseconds", () -> c.showMs, v -> c.showMs = v));
         this.rows.add(new Toggle("Ping-adjusted (glide) ticks", () -> c.showPing, v -> c.showPing = v));
         this.rows.add(new Toggle("Strength and speed", () -> c.showDetails, v -> c.showDetails = v));
         this.rows.add(new Toggle("Unknown blocks too", () -> c.showUnknown, v -> c.showUnknown = v));
         this.rows.add(new Header("Look"));
         this.rows.add(new ColorPicker("Label colour", () -> c.nameColor, v -> c.nameColor = v));
         this.rows.add(new ColorPicker("Value colour", () -> c.valueColor, v -> c.valueColor = v));
         this.rows.add(new Toggle("Background", () -> c.background, v -> c.background = v));
         this.rows.add(new Slider("Background opacity", 0.0, 100.0, 5.0, () -> c.opacity, v -> c.opacity = (int)Math.round(v), v -> Math.round(v) + "%"));
         this.rows.add(new Toggle("Outline", () -> c.outline, v -> c.outline = v));
         this.rows.add(new Toggle("Text shadow", () -> c.textShadow, v -> c.textShadow = v));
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
