// Alert ported from quoi! by jcnlk (https://github.com/jcnlk/quoi), GPL-3.0. Cooldown HUD is Vibe Addons' own.
package com.vibeaddons.features.abilityalert;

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
import com.vibeaddons.core.util.ItemData;
import com.vibeaddons.core.util.Skyblock;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/**
 * Mining Ability Alert: a big title and a sound when your pickaxe ability is ready again, plus an optional
 * cooldown HUD. The cooldown starts when chat says you used the ability, its length comes from your pickaxe /
 * drill lore ("Cooldown: 120s"), and Hypixel's "on cooldown for Ns" message re-syncs it.
 */
public final class MiningAbilityAlert extends Feature {
   public static final MiningAbilityAlert INSTANCE = new MiningAbilityAlert();
   private static final Pattern USED = Pattern.compile("You used your (.+?) Pickaxe Ability!");
   private static final Pattern ON_COOLDOWN = Pattern.compile("on cooldown for (\\d+)s");
   private static final Pattern LORE_ABILITY = Pattern.compile("Ability: (.+?)(?:\\s{2,}|\\s+RIGHT CLICK|$)");
   private static final Pattern LORE_COOLDOWN = Pattern.compile("Cooldown: (\\d+)s");

   private String ability = "";
   private int cooldownSec;
   /** System time the ability is ready again; 0 = ready / unknown. */
   private long readyAt;

   private MiningAbilityAlert() {
      super("abilityalert", "Mining Ability Alert", "Title, sound and an optional cooldown HUD for your mining ability", Category.MINING, false);
   }

   @Override
   public String icon() {
      return "⛏";
   }

   @Override
   public int iconColor() {
      return 0xFFFFAA00;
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
      HudLayout.register(new PosElement("Ability Cooldown", () -> c().pos, def, () -> this.size()[0], () -> this.size()[1],
         g -> this.draw(g, true), () -> c().save(), () -> this.isEnabled() && c().hud));
      HudElementRegistry.attachElementAfter(VanillaHudElements.OVERLAY_MESSAGE, VibeAddons.id("ability_cooldown"), (g, delta) -> {
         Minecraft mc = Minecraft.getInstance();
         if (!this.isEnabled() || !c().hud || mc.player == null || mc.gui.screen() instanceof HudEditorScreen || !this.shouldShow()) {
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
         if (this.isEnabled() && mc.player != null && mc.player.tickCount % 20 == 0) {
            this.readTool(mc.player);
         }
      });
      ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
         if (!overlay && this.isEnabled()) {
            this.onChat(message);
         }
      });
   }

   private void onChat(Component message) {
      String plain = Skyblock.strip(message.getString());
      Matcher used = USED.matcher(plain);
      if (used.find()) {
         this.ability = used.group(1);
         int secs = this.cooldownSec > 0 ? this.cooldownSec : 120;
         this.readyAt = System.currentTimeMillis() + secs * 1000L;
         return;
      }
      Matcher cd = ON_COOLDOWN.matcher(plain);
      if (cd.find()) {
         this.readyAt = System.currentTimeMillis() + Integer.parseInt(cd.group(1)) * 1000L;
         return;
      }
      String formatted = ItemData.formatted(message);
      if (formatted.startsWith("§6") && formatted.endsWith("§ais now available!")) {
         String name = plain.replace(" is now available!", "").trim();
         if (name.isEmpty()) {
            return;
         }
         this.ability = name;
         this.readyAt = 0L;
         if (c().title) {
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
               mc.gui.hud.setTimes(0, 50, 10);
               mc.gui.hud.setTitle(Component.literal("§6" + name.toUpperCase(Locale.ROOT) + "!"));
               if (c().sound) {
                  mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5F, 1.0F));
               }
            });
         }
      }
   }

   /** Ability name and cooldown from the held tool, or any mining tool on the hotbar. */
   private void readTool(LocalPlayer p) {
      if (this.scan(p.getMainHandItem())) {
         return;
      }
      for (int i = 0; i < 9; i++) {
         if (this.scan(p.getInventory().getItem(i))) {
            return;
         }
      }
   }

   private boolean scan(ItemStack st) {
      if (st.isEmpty()) {
         return false;
      }
      String name = null;
      int cd = -1;
      for (String line : ItemData.lore(st)) {
         String l = Skyblock.strip(line).trim();
         Matcher a = LORE_ABILITY.matcher(l);
         if (name == null && a.find()) {
            name = a.group(1).trim();
         }
         Matcher m = LORE_COOLDOWN.matcher(l);
         if (cd < 0 && m.find()) {
            cd = Integer.parseInt(m.group(1));
         }
      }
      if (name == null || cd < 0) {
         return false;
      }
      if (this.ability.isEmpty() || this.readyAt == 0L) {
         this.ability = name;
      }
      this.cooldownSec = cd;
      return true;
   }

   private int remaining() {
      long left = this.readyAt - System.currentTimeMillis();
      return left <= 0 ? 0 : (int)Math.ceil(left / 1000.0);
   }

   private boolean shouldShow() {
      Config c = c();
      if (c.miningOnly && !inMiningArea()) {
         return false;
      }
      if (this.ability.isEmpty()) {
         return false;
      }
      return !(c.hideWhenReady && this.remaining() == 0);
   }

   private static boolean inMiningArea() {
      String a = Skyblock.area().toLowerCase(Locale.ROOT);
      return a.contains("mines") || a.contains("crystal") || a.contains("deep caverns") || a.contains("glacite")
         || a.contains("mineshaft") || a.contains("gold mine") || a.contains("dwarven");
   }

   private String[] parts(boolean preview) {
      String name = this.ability.isEmpty() && preview ? "Mining Speed Boost" : this.ability;
      int left = preview && this.ability.isEmpty() ? 42 : this.remaining();
      return new String[]{c().showName ? name + ": " : "", left == 0 ? "READY" : left + "s"};
   }

   private int[] size() {
      Font f = Minecraft.getInstance().font;
      String[] p = this.parts(true);
      return new int[]{Fonts.width(f, p[0] + p[1]) + HudStyle.padX() * 2, HudStyle.lineBoxH()};
   }

   private void draw(GuiGraphicsExtractor g, boolean preview) {
      Config c = c();
      Font f = Minecraft.getInstance().font;
      String[] p = this.parts(preview);
      int w = Fonts.width(f, p[0] + p[1]) + HudStyle.padX() * 2;
      int h = HudStyle.lineBoxH();
      if (c.background || HudStyle.wabi()) {
         HudStyle.box(g, w, h, c.background ? c.opacity : 0, c.outline);
      }
      int x = HudStyle.padX();
      int y = HudStyle.textY(h);
      boolean ready = p[1].equals("READY");
      if (!p[0].isEmpty()) {
         text(g, f, p[0], x, y, Colors.argb(c.nameColor), c.textShadow);
         x += Fonts.width(f, p[0]);
      }
      text(g, f, p[1], x, y, Colors.argb(ready ? c.readyColor : c.cooldownColor), c.textShadow);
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
      public boolean title = true;
      public boolean sound = true;
      public boolean hud = true;
      public boolean showName = true;
      public boolean hideWhenReady = false;
      public boolean miningOnly = true;
      public int nameColor = 6;
      public int cooldownColor = 12;
      public int readyColor = 10;
      public boolean background = true;
      public int opacity = 60;
      public boolean outline = true;
      public boolean textShadow = true;
      public HudPos pos = new HudPos(0.45F, 0.62F);

      public static Config get() {
         if (instance == null) {
            instance = JsonConfig.load("abilityalert", Config.class, Config::new);
            if (instance.pos == null) instance.pos = new Config().pos;
         }
         return instance;
      }

      public void save() {
         JsonConfig.save("abilityalert", this);
      }
   }

   static final class SettingsScreen extends VibeScreen {
      SettingsScreen(Screen parent) {
         super("Mining Ability Alert", parent);
      }

      @Override
      protected void buildRows() {
         Config c = Config.get();
         this.rows.add(new Toggle("Enabled", INSTANCE::isEnabled, INSTANCE::setEnabled));
         this.rows.add(new Header("Alert"));
         this.rows.add(new Toggle("Title when ready", () -> c.title, v -> c.title = v));
         this.rows.add(new Toggle("Sound", () -> c.sound, v -> c.sound = v));
         this.rows.add(new Header("Cooldown HUD"));
         this.rows.add(new Toggle("Show cooldown HUD", () -> c.hud, v -> c.hud = v));
         this.rows.add(new Link("Move / resize", () -> "Edit GUI", () -> new HudEditorScreen(this)));
         this.rows.add(new Toggle("Show ability name", () -> c.showName, v -> c.showName = v));
         this.rows.add(new Toggle("Hide when ready", () -> c.hideWhenReady, v -> c.hideWhenReady = v));
         this.rows.add(new Toggle("Only in mining areas", () -> c.miningOnly, v -> c.miningOnly = v));
         this.rows.add(new ColorPicker("Name colour", () -> c.nameColor, v -> c.nameColor = v));
         this.rows.add(new ColorPicker("Cooldown colour", () -> c.cooldownColor, v -> c.cooldownColor = v));
         this.rows.add(new ColorPicker("Ready colour", () -> c.readyColor, v -> c.readyColor = v));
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
