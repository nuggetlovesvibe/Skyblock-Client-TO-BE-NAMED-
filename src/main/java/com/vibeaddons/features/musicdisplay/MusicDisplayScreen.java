package com.vibeaddons.features.musicdisplay;

import com.vibeaddons.core.JsonConfig;
import com.vibeaddons.core.hud.HudEditorScreen;
import com.vibeaddons.core.ui.Colors;
import com.vibeaddons.core.ui.VibeScreen;
import net.minecraft.client.gui.screens.Screen;

public class MusicDisplayScreen extends VibeScreen {
   public MusicDisplayScreen(Screen parent) {
      super("Music Display", parent);
   }

   private static String color(double v) {
      int i = (int)Math.round(v);
      return "§" + Integer.toHexString(i) + Colors.NAMES[i];
   }

   @Override
   protected void buildRows() {
      MusicDisplayConfig c = MusicDisplayConfig.get();
      this.rows.add(new Toggle("Enabled", MusicDisplay.INSTANCE::isEnabled, MusicDisplay.INSTANCE::setEnabled));
      this.rows.add(new Link("Status", NowPlaying::status, () -> null));
      this.rows.add(new Link("Move / resize HUDs", () -> "Edit GUI", () -> new HudEditorScreen(this)));
      this.rows.add(new Header("Music Display"));
      this.rows.add(new Toggle("Show album cover", () -> c.showCover, v -> c.showCover = v));
      this.rows.add(new Toggle("Show artist", () -> c.showArtist, v -> c.showArtist = v));
      this.rows.add(new Toggle("Show album", () -> c.showAlbum, v -> c.showAlbum = v));
      this.rows.add(new Toggle("Scroll long artist / album", () -> c.scrollText, v -> c.scrollText = v));
      this.rows.add(new Toggle("Show progress bar", () -> c.showBar, v -> c.showBar = v));
      this.rows.add(new Toggle("Show time played / left", () -> c.showTimes, v -> c.showTimes = v));
      this.rows.add(new Toggle("Hide when paused", () -> c.hideWhenPaused, v -> c.hideWhenPaused = v));
      this.rows.add(new Toggle("Hide when nothing is playing", () -> c.hideWhenNothing, v -> c.hideWhenNothing = v));
      this.rows.add(new Slider("Background", 0.0, 100.0, 5.0, () -> c.background, v -> c.background = (int)Math.round(v), v -> Math.round(v) + "%"));
      this.rows.add(new Slider("Bar color", 0.0, 15.0, 1.0, () -> c.barColor, v -> c.barColor = (int)Math.round(v), MusicDisplayScreen::color));
      this.rows.add(new Header("Lyrics"));
      this.rows.add(new Toggle("Show lyrics", () -> c.showLyrics, v -> c.showLyrics = v));
      this.rows.add(new Toggle("Karaoke style", () -> c.karaoke, v -> c.karaoke = v));
      this.rows.add(new Slider("Lines around current", 0.0, 3.0, 1.0, () -> c.lyricsAround, v -> c.lyricsAround = (int)Math.round(v), v -> Long.toString(Math.round(v))));
      this.rows.add(new Slider("Lyrics timing", -3.0, 3.0, 0.1, () -> c.lyricsOffset, v -> c.lyricsOffset = (float)(Math.round(v * 10.0) / 10.0),
         v -> (v > 0.0 ? "+" : "") + String.format("%.1fs", v)));
      this.rows.add(new Toggle("Center lyrics", () -> c.lyricsCentered, v -> c.lyricsCentered = v));
      this.rows.add(new Slider("Lyrics background", 0.0, 100.0, 5.0, () -> c.lyricsBackground, v -> c.lyricsBackground = (int)Math.round(v), v -> Math.round(v) + "%"));
      this.rows.add(new Slider("Current line color", 0.0, 15.0, 1.0, () -> c.lyricsColor, v -> c.lyricsColor = (int)Math.round(v), MusicDisplayScreen::color));
   }

   @Override
   protected boolean canReset() {
      return true;
   }

   @Override
   protected boolean reset() {
      JsonConfig.assign(MusicDisplayConfig.get(), new MusicDisplayConfig());
      this.rebuild();
      return true;
   }

   @Override
   protected void save() {
      MusicDisplayConfig.get().save();
   }
}
