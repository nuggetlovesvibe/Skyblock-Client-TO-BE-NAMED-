package com.vibeaddons.features.musicdisplay;

import com.vibeaddons.VibeAddons;
import com.vibeaddons.core.Category;
import com.vibeaddons.core.Feature;
import com.vibeaddons.core.hud.HudEditorScreen;
import com.vibeaddons.core.hud.HudLayout;
import com.vibeaddons.core.hud.HudPos;
import com.vibeaddons.core.hud.PosElement;
import com.vibeaddons.core.ui.Colors;
import com.vibeaddons.core.ui.Draw;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;

/**
 * Music Display: shows what's playing on the PC (cover, song, artist, time played / left) as a movable HUD,
 * plus an optional separate Lyrics HUD. Reads from Windows' media controls, so any player works.
 */
public final class MusicDisplay extends Feature {
   public static final MusicDisplay INSTANCE = new MusicDisplay();

   static final int WIDTH = 180;
   static final int COVER = 40;
   static final int PAD = 4;
   static final int LYRICS_WIDTH = 220;
   static final int LINE = 11;

   private static final NowPlaying.Track SAMPLE = new NowPlaying.Track("", "Song Name", "Artist", "Album", false, 200000L, 80000L, 0L);

   private MusicDisplay() {
      super("musicdisplay", "Music Display", "Shows the song playing on your PC (Spotify, Apple Music, YouTube, etc.) with cover art, time and lyrics", Category.MISC, false);
   }

   @Override
   public String icon() {
      return "♫";
   }

   @Override
   public int iconColor() {
      return 0xFF1ED760;
   }

   @Override
   public Screen createSettingsScreen(Screen parent) {
      return new MusicDisplayScreen(parent);
   }

   static MusicDisplayConfig c() {
      return MusicDisplayConfig.get();
   }

   @Override
   protected void onToggle(boolean enabled) {
      if (!enabled) {
         NowPlaying.stop();
      }
   }

   @Override
   public void init() {
      MusicDisplayConfig.get();
      Runtime.getRuntime().addShutdownHook(new Thread(NowPlaying::stop, "Vibe Music Display shutdown"));
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         boolean on = this.isEnabled();
         NowPlaying.tick(on);
         Lyrics.tick(NowPlaying.track(), on && c().showLyrics);
      });
      HudPos defMain = new HudPos();
      defMain.copy(new MusicDisplayConfig().pos);
      HudLayout.register(new PosElement(
         "Music Display", () -> c().pos, defMain,
         () -> WIDTH, () -> height(c()),
         g -> drawMain(g, NowPlaying.track() != null ? NowPlaying.track() : SAMPLE),
         () -> c().save(),
         this::isEnabled
      ));
      HudPos defLyrics = new HudPos();
      defLyrics.copy(new MusicDisplayConfig().lyricsPos);
      HudLayout.register(new PosElement(
         "Lyrics", () -> c().lyricsPos, defLyrics,
         () -> LYRICS_WIDTH, () -> lyricsHeight(c()),
         MusicDisplay::drawLyricsPreview,
         () -> c().save(),
         () -> this.isEnabled() && c().showLyrics
      ));
      HudElementRegistry.attachElementAfter(VanillaHudElements.OVERLAY_MESSAGE, VibeAddons.id("music_display"), (g, delta) -> {
         if (!this.isEnabled()) {
            return;
         }
         Minecraft mc = Minecraft.getInstance();
         if (mc.gui.screen() instanceof HudEditorScreen) {
            return; // the editor draws its own previews
         }
         MusicDisplayConfig c = c();
         NowPlaying.Track t = NowPlaying.track();
         if (t == null && c.hideWhenNothing || t != null && !t.playing() && c.hideWhenPaused) {
            return;
         }
         int w = mc.getWindow().getGuiScaledWidth();
         int h = mc.getWindow().getGuiScaledHeight();
         place(g, c.pos, w, h, () -> drawMain(g, t));
         if (c.showLyrics && t != null) {
            place(g, c.lyricsPos, w, h, () -> drawLyrics(g, t));
         }
      });
   }

   private static void place(GuiGraphicsExtractor g, HudPos pos, int w, int h, Runnable draw) {
      g.pose().pushMatrix();
      g.pose().translate(pos.x(w), pos.y(h));
      g.pose().scale(pos.scale, pos.scale);
      draw.run();
      g.pose().popMatrix();
   }

   // ------------------------------------------------------------------ helpers

   private static Font font() {
      return Minecraft.getInstance().font;
   }

   /** Cuts text to fit {@code max} pixels, adding "..." when it had to cut. */
   static String fit(String s, int max) {
      Font f = font();
      if (f.width(s) <= max) {
         return s;
      }
      int end = s.length();
      while (end > 0 && f.width(s.substring(0, end) + "...") > max) {
         end--;
      }
      return s.substring(0, end).trim() + "...";
   }

   static String time(long ms) {
      long s = Math.max(0L, ms / 1000L);
      long h = s / 3600L;
      return h > 0 ? String.format("%d:%02d:%02d", h, s / 60L % 60L, s % 60L) : String.format("%d:%02d", s / 60L, s % 60L);
   }

   private static int textLines(MusicDisplayConfig c) {
      return 1 + (c.showArtist ? 1 : 0) + (c.showAlbum ? 1 : 0);
   }

   static int height(MusicDisplayConfig c) {
      int content = textLines(c) * 10 + (c.showBar ? 6 : 0) + (c.showTimes ? 10 : 0);
      return Math.max(c.showCover ? COVER : 0, content) + PAD * 2;
   }

   static int lyricsHeight(MusicDisplayConfig c) {
      return (c.lyricsAround * 2 + 1) * LINE + PAD * 2 - 2;
   }

   // ------------------------------------------------------------------ music HUD

   static void drawMain(GuiGraphicsExtractor g, NowPlaying.Track t) {
      MusicDisplayConfig c = c();
      Font f = font();
      int h = height(c);
      Draw.roundFill(g, 0, 0, WIDTH, h, 4, Math.round(c.background * 2.55F) << 24);
      int x = PAD;
      if (c.showCover) {
         int cy = (h - COVER) / 2;
         if (t != null && t != SAMPLE && NowPlaying.hasCover()) {
            g.blit(RenderPipelines.GUI_TEXTURED, NowPlaying.COVER, x, cy, 0.0F, 0.0F, COVER, COVER,
               NowPlaying.COVER_SIZE, NowPlaying.COVER_SIZE, NowPlaying.COVER_SIZE, NowPlaying.COVER_SIZE);
         } else {
            Draw.roundFill(g, x, cy, COVER, COVER, 3, 0xFF2A2433);
            g.text(f, "♫", x + (COVER - f.width("♫")) / 2, cy + (COVER - 8) / 2, Colors.argb(c.barColor), true);
         }
         x += COVER + 6;
      }
      int tw = WIDTH - x - PAD - 1;
      if (t == null) {
         g.text(f, "§7" + NowPlaying.status(), x, (h - 8) / 2, -1, true);
         return;
      }
      int content = textLines(c) * 10 + (c.showBar ? 6 : 0) + (c.showTimes ? 10 : 0);
      int y = (h - content) / 2 + 1;
      String title = t.playing() ? t.title() : "❚❚ " + t.title();
      g.text(f, fit(title, tw), x, y, t.playing() ? 0xFFFFFFFF : 0xFFBBBBBB, true);
      y += 10;
      if (c.showArtist) {
         scrolling(g, c, t.artist().isEmpty() ? "Unknown artist" : t.artist(), x, y, tw, 0xFFAAAAAA);
         y += 10;
      }
      if (c.showAlbum) {
         scrolling(g, c, t.album(), x, y, tw, 0xFF777777);
         y += 10;
      }
      long pos = t.position();
      long dur = t.duration();
      if (c.showBar) {
         y += 1;
         Draw.roundFill(g, x, y, tw, 3, 1, 0x60FFFFFF);
         if (dur > 0L) {
            int fill = (int)Math.round(tw * Math.min(1.0, pos / (double)dur));
            Draw.roundFill(g, x, y, Math.max(2, fill), 3, 1, Colors.argb(c.barColor));
         }
         y += 5;
      }
      if (c.showTimes) {
         g.text(f, time(pos), x, y, 0xFFCCCCCC, true);
         if (dur > 0L) {
            String left = "-" + time(dur - pos);
            g.text(f, left, x + tw - f.width(left), y, 0xFFCCCCCC, true);
         }
      }
   }

   private static final float SCROLL_SPEED = 25.0F; // px per second
   private static final long SCROLL_PAUSE = 1500L;   // ms to rest at the start of each loop
   private static final int SCROLL_GAP = 30;

   /** Draws text that fits as-is; longer text slides right-to-left in a seamless loop (or gets "..." if scrolling is off). */
   private static void scrolling(GuiGraphicsExtractor g, MusicDisplayConfig c, String s, int x, int y, int w, int color) {
      Font f = font();
      int sw = f.width(s);
      if (sw <= w || !c.scrollText) {
         g.text(f, fit(s, w), x, y, color, true);
         return;
      }
      int loop = sw + SCROLL_GAP;
      long cycle = SCROLL_PAUSE + (long)(loop * 1000.0F / SCROLL_SPEED);
      long tInCycle = System.currentTimeMillis() % cycle;
      int off = tInCycle < SCROLL_PAUSE ? 0 : (int)((tInCycle - SCROLL_PAUSE) * SCROLL_SPEED / 1000.0F);
      g.enableScissor(x, y - 1, x + w, y + 9);
      g.text(f, s, x - off, y, color, true);
      g.text(f, s, x - off + loop, y, color, true);
      g.disableScissor();
   }

   // ------------------------------------------------------------------ lyrics HUD

   private static void lyricsBox(GuiGraphicsExtractor g, MusicDisplayConfig c) {
      Draw.roundFill(g, 0, 0, LYRICS_WIDTH, lyricsHeight(c), 4, Math.round(c.lyricsBackground * 2.55F) << 24);
   }

   private static void lyricLine(GuiGraphicsExtractor g, MusicDisplayConfig c, int row, String text, int color) {
      lyricLine(g, c, row, text, color, color, 1.0F);
   }

   /** Draws a line; the first {@code done} fraction (by width) in {@code sung}, the rest in {@code rest}. */
   private static void lyricLine(GuiGraphicsExtractor g, MusicDisplayConfig c, int row, String text, int sung, int rest, float done) {
      Font f = font();
      String s = fit(text.isEmpty() ? "♪" : text, LYRICS_WIDTH - PAD * 2);
      int sw = f.width(s);
      int x = c.lyricsCentered ? (LYRICS_WIDTH - sw) / 2 : PAD;
      int y = PAD + row * LINE;
      if (done >= 1.0F) {
         g.text(f, s, x, y, sung, true);
         return;
      }
      int split = x + Math.round(sw * Math.max(0.0F, done));
      g.text(f, s, x, y, rest, true);
      if (split > x) {
         // Paint the sung part over it, clipped so the colour sweeps smoothly across letters.
         g.enableScissor(x - 1, y - 1, split, y + 9);
         g.text(f, s, x, y, sung, true);
         g.disableScissor();
      }
   }

   private static void message(GuiGraphicsExtractor g, MusicDisplayConfig c, String text) {
      lyricLine(g, c, c.lyricsAround, text, 0xFFAAAAAA);
   }

   static void drawLyrics(GuiGraphicsExtractor g, NowPlaying.Track t) {
      MusicDisplayConfig c = c();
      lyricsBox(g, c);
      switch (Lyrics.state()) {
         case LOADING, NONE -> message(g, c, "Loading lyrics...");
         case NOT_FOUND -> message(g, c, "No lyrics found");
         case INSTRUMENTAL -> message(g, c, "♪ Instrumental ♪");
         case FAILED -> message(g, c, "Couldn't load lyrics");
         case SYNCED, PLAIN -> {
            List<Lyrics.Line> ls = Lyrics.lines();
            if (ls.isEmpty()) {
               message(g, c, "No lyrics found");
               return;
            }
            int idx;
            if (Lyrics.state() == Lyrics.State.SYNCED) {
               idx = Lyrics.current(ls, t.position() + Math.round(c.lyricsOffset * 1000.0F));
            } else {
               // Not timed: estimate from how far into the song we are.
               idx = t.duration() > 0L ? (int)(ls.size() * (t.position() / (double)t.duration())) : 0;
               idx = Math.max(0, Math.min(ls.size() - 1, idx));
            }
            float done = 1.0F;
            if (c.karaoke && Lyrics.state() == Lyrics.State.SYNCED && idx >= 0) {
               done = karaoke(ls, idx, t.position() + Math.round(c.lyricsOffset * 1000.0F));
            }
            drawLines(g, c, ls, idx, done);
         }
      }
   }

   /**
    * How far through line {@code idx} the singer is (0..1). LRC only times whole lines, so the line is filled
    * evenly until the next one starts, capped by a rough singing speed so long instrumental gaps don't drag it out.
    */
   static float karaoke(List<Lyrics.Line> ls, int idx, long pos) {
      Lyrics.Line l = ls.get(idx);
      long start = l.time();
      long next = idx + 1 < ls.size() ? ls.get(idx + 1).time() : start + 4000L;
      long len = Math.min(next - start, Math.max(800L, l.text().length() * 110L));
      return len <= 0L ? 1.0F : Math.max(0.0F, Math.min(1.0F, (pos - start) / (float)len));
   }

   private static void drawLines(GuiGraphicsExtractor g, MusicDisplayConfig c, List<Lyrics.Line> ls, int idx) {
      drawLines(g, c, ls, idx, 1.0F);
   }

   private static void drawLines(GuiGraphicsExtractor g, MusicDisplayConfig c, List<Lyrics.Line> ls, int idx, float done) {
      int n = c.lyricsAround;
      for (int r = -n; r <= n; r++) {
         int i = idx + r;
         if (i < 0 || i >= ls.size()) {
            continue;
         }
         int color;
         if (r == 0) {
            if (done < 1.0F) {
               lyricLine(g, c, r + n, ls.get(i).text(), Colors.argb(c.lyricsColor), 0xFFFFFFFF, done);
               continue;
            }
            color = Colors.argb(c.lyricsColor);
         } else {
            int a = Math.max(0x50, 0xC0 - (Math.abs(r) - 1) * 0x40);
            color = a << 24 | 0xAAAAAA;
         }
         lyricLine(g, c, r + n, ls.get(i).text(), color);
      }
   }

   private static final List<Lyrics.Line> SAMPLE_LYRICS = List.of(
      new Lyrics.Line(0L, "Previous line of the song"),
      new Lyrics.Line(1L, "Line being sung right now"),
      new Lyrics.Line(2L, "Next line of the song"),
      new Lyrics.Line(3L, "And the one after that")
   );

   static void drawLyricsPreview(GuiGraphicsExtractor g) {
      MusicDisplayConfig c = c();
      NowPlaying.Track t = NowPlaying.track();
      if (t != null && (Lyrics.state() == Lyrics.State.SYNCED || Lyrics.state() == Lyrics.State.PLAIN)) {
         drawLyrics(g, t);
         return;
      }
      lyricsBox(g, c);
      drawLines(g, c, SAMPLE_LYRICS, 1, c.karaoke ? 0.55F : 1.0F);
   }
}
