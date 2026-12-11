package com.vibeaddons.features.etherwarp;

import com.vibeaddons.core.JsonConfig;
import com.vibeaddons.core.ui.Colors;
import com.vibeaddons.core.ui.VibeScreen;
import net.minecraft.client.gui.screens.Screen;

public class EtherwarpScreen extends VibeScreen {
   public EtherwarpScreen(Screen parent) {
      super("Etherwarp Overlay", parent);
   }

   private static String color(double v) {
      int i = (int)Math.round(v);
      return "§" + Integer.toHexString(i) + Colors.NAMES[i];
   }

   @Override
   protected void buildRows() {
      EtherwarpConfig c = EtherwarpConfig.get();
      this.rows.add(new Toggle("Enabled", EtherwarpOverlay.INSTANCE::isEnabled, EtherwarpOverlay.INSTANCE::setEnabled));
      this.rows.add(new Header("Box"));
      this.rows.add(new Toggle("Show guess", () -> c.showGuess, v -> c.showGuess = v));
      this.rows.add(new Toggle("Show when it fails", () -> c.showFailed, v -> c.showFailed = v));
      this.rows.add(new Slider("Success color", 0.0, 15.0, 1.0, () -> c.successColor, v -> c.successColor = (int)Math.round(v), EtherwarpScreen::color));
      this.rows.add(new Slider("Fail color", 0.0, 15.0, 1.0, () -> c.failColor, v -> c.failColor = (int)Math.round(v), EtherwarpScreen::color));
      this.rows.add(new Dropdown("Box style", EtherwarpOverlay.STYLES, () -> c.style, v -> c.style = v));
      this.rows.add(new Slider("Fill opacity", 0.0, 100.0, 1.0, () -> c.fillOpacity, v -> c.fillOpacity = (int)Math.round(v), v -> Math.round(v) + "%"));
      this.rows.add(new Slider("Outline width", 0.5, 8.0, 0.5, () -> c.lineWidth, v -> c.lineWidth = (float)v, v -> String.format("%.1f", v)));
      this.rows.add(new Toggle("Full block", () -> c.fullBlock, v -> c.fullBlock = v));
      this.rows.add(new Toggle("Show through walls", () -> c.throughWalls, v -> c.throughWalls = v));
      this.rows.add(new Toggle("Use server position", () -> c.serverPosition, v -> c.serverPosition = v));
      this.rows.add(new Header("Sound"));
      this.rows.add(new Toggle("Custom sound", () -> c.customSound, v -> c.customSound = v));
      this.rows.add(new Dropdown("Sound", EtherwarpOverlay.SOUND_NAMES, () -> c.sound, v -> c.sound = v));
      this.rows.add(new Slider("Volume", 0.1, 1.0, 0.05, () -> c.soundVolume, v -> c.soundVolume = (float)v, v -> Math.round(v * 100) + "%"));
      this.rows.add(new Slider("Pitch", 0.1, 2.0, 0.05, () -> c.soundPitch, v -> c.soundPitch = (float)v, v -> String.format("%.2f", v)));
      this.rows.add(new Link("Play sound", () -> "Test", () -> {
         EtherwarpOverlay.playSound();
         return null;
      }));
   }

   @Override
   protected boolean canReset() {
      return true;
   }

   @Override
   protected boolean reset() {
      JsonConfig.assign(EtherwarpConfig.get(), new EtherwarpConfig());
      return true;
   }

   @Override
   protected void save() {
      EtherwarpConfig.get().save();
   }
}
