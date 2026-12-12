package com.vibeaddons.features.breaksounds;

import com.vibeaddons.core.Category;
import com.vibeaddons.core.Feature;
import com.vibeaddons.core.JsonConfig;
import com.vibeaddons.core.ui.VibeScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * Custom Block Break Sounds: swaps the sound blocks make when they break for one you pick (a preset or any sound id,
 * resource pack sounds included), or mutes it.
 */
public final class BreakSounds extends Feature {
   public static final BreakSounds INSTANCE = new BreakSounds();
   static final String[] NAMES = {
      "Orb Pickup", "Pling", "Bell", "Chime", "Amethyst Chime", "Bit", "Cow Bell", "Xylophone", "Banjo", "Harp", "Glass Break",
      "Item Pickup", "Level Up", "Anvil Land", "Arrow Hit", "Copper Bulb", "Custom ID..."
   };
   private static final String[] IDS = {
      "entity.experience_orb.pickup", "block.note_block.pling", "block.note_block.bell", "block.note_block.chime",
      "block.amethyst_block.chime", "block.note_block.bit", "block.note_block.cow_bell", "block.note_block.xylophone",
      "block.note_block.banjo", "block.note_block.harp", "block.glass.break", "entity.item.pickup", "entity.player.levelup",
      "block.anvil.land", "entity.arrow.hit_player", "block.copper_bulb.turn_on", null
   };
   static final String[] MODES = {"Replace", "Mute"};
   private static final RandomSource RANDOM = RandomSource.create();
   private static boolean playing;

   private BreakSounds() {
      super("breaksounds", "Custom Break Sounds", "Change (or mute) the sound blocks make when they break", Category.MINING, false);
   }

   @Override
   public String icon() {
      return "♫";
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
   }

   private static boolean isBreak(Identifier id) {
      String p = id.getPath();
      return "minecraft".equals(id.getNamespace()) && p.startsWith("block.") && p.endsWith(".break") && !p.equals("block.glass.break") ;
   }

   /** Called for every sound about to play; true = the original is dropped. */
   public static boolean intercept(SoundInstance sound) {
      if (playing || !INSTANCE.isEnabled() || sound == null) {
         return false;
      }
      Identifier id = sound.getIdentifier();
      if (id == null || !isBreak(id) && !(c().includeGlass && "minecraft".equals(id.getNamespace()) && id.getPath().equals("block.glass.break"))) {
         return false;
      }
      Config c = c();
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer p = mc.player;
      if (c.nearbyOnly && p != null && !sound.isRelative()) {
         double dx = sound.getX() - p.getX();
         double dy = sound.getY() - p.getEyeY();
         double dz = sound.getZ() - p.getZ();
         if (dx * dx + dy * dy + dz * dz > c.radius * c.radius) {
            return false;
         }
      }
      if (c.mode == 1) {
         return true;
      }
      Identifier target = target();
      if (target == null) {
         return false;
      }
      float pitch = c.pitch;
      if (c.randomPitch) {
         pitch *= 0.9F + RANDOM.nextFloat() * 0.2F;
      }
      SoundEvent ev = SoundEvent.createVariableRangeEvent(target);
      SimpleSoundInstance inst = new SimpleSoundInstance(ev, SoundSource.BLOCKS, c.volume, pitch, RANDOM, sound.getX(), sound.getY(), sound.getZ());
      playing = true;
      try {
         mc.getSoundManager().play(inst);
      } finally {
         playing = false;
      }
      return true;
   }

   private static Identifier target() {
      Config c = c();
      int i = Math.max(0, Math.min(IDS.length - 1, c.sound));
      String id = IDS[i] != null ? IDS[i] : c.customId.trim();
      if (id.isEmpty()) {
         return null;
      }
      return Identifier.tryParse(id.contains(":") ? id : "minecraft:" + id);
   }

   static void preview() {
      Identifier t = target();
      if (t == null) {
         return;
      }
      Config c = c();
      Minecraft mc = Minecraft.getInstance();
      playing = true;
      try {
         mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(t), c.pitch, c.volume));
      } finally {
         playing = false;
      }
   }

   public static final class Config {
      private static Config instance;
      public int mode = 0;
      public int sound = 0;
      public String customId = "";
      public float volume = 1.0F;
      public float pitch = 1.0F;
      public boolean randomPitch = true;
      public boolean nearbyOnly = true;
      public int radius = 6;
      public boolean includeGlass = false;

      public static Config get() {
         if (instance == null) {
            instance = JsonConfig.load("breaksounds", Config.class, Config::new);
            if (instance.customId == null) instance.customId = "";
         }
         return instance;
      }

      public void save() {
         JsonConfig.save("breaksounds", this);
      }
   }

   static final class SettingsScreen extends VibeScreen {
      SettingsScreen(Screen parent) {
         super("Custom Break Sounds", parent);
      }

      @Override
      protected void buildRows() {
         Config c = Config.get();
         this.rows.add(new Toggle("Enabled", INSTANCE::isEnabled, INSTANCE::setEnabled));
         this.rows.add(new Dropdown("Mode", MODES, () -> c.mode, v -> c.mode = v));
         this.rows.add(new Header("Sound"));
         this.rows.add(new Dropdown("Sound", NAMES, () -> c.sound, v -> c.sound = v));
         this.rows.add(new TextInput("Custom sound ID", "block.note_block.pling", 120, () -> c.customId, v -> c.customId = v.trim()));
         this.rows.add(new Slider("Volume", 0.05, 1.0, 0.05, () -> c.volume, v -> c.volume = (float)v, v -> Math.round(v * 100) + "%"));
         this.rows.add(new Slider("Pitch", 0.5, 2.0, 0.05, () -> c.pitch, v -> c.pitch = (float)v, v -> String.format("%.2f", v)));
         this.rows.add(new Toggle("Slight random pitch", () -> c.randomPitch, v -> c.randomPitch = v));
         this.rows.add(new Link("Play sound", () -> "Test", () -> {
            BreakSounds.preview();
            return null;
         }));
         this.rows.add(new Header("Which breaks"));
         this.rows.add(new Toggle("Only nearby (your own breaks)", () -> c.nearbyOnly, v -> c.nearbyOnly = v));
         this.rows.add(new Slider("Nearby radius", 2.0, 16.0, 1.0, () -> c.radius, v -> c.radius = (int)Math.round(v), v -> Math.round(v) + " blocks"));
         this.rows.add(new Toggle("Include glass", () -> c.includeGlass, v -> c.includeGlass = v));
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
