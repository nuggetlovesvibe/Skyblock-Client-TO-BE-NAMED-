package com.vibeaddons.features.musicdisplay;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vibeaddons.VibeAddons;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lyrics from LRCLIB (lrclib.net, free, no key). Synced (timed) lyrics when available, plain text otherwise. */
public final class Lyrics {
   public enum State { NONE, LOADING, SYNCED, PLAIN, INSTRUMENTAL, NOT_FOUND, FAILED }

   public record Line(long time, String text) {
   }

   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();
   private static final Pattern STAMP = Pattern.compile("\\[(\\d+):(\\d+(?:[.:]\\d+)?)]");
   /** Bits video titles add that aren't part of the song name. */
   private static final Pattern JUNK = Pattern.compile(
      "(?i)\\s*[(\\[][^)\\]]*(official|video|audio|lyric|visuali[sz]er|\\bhd\\b|\\b4k\\b|remaster)[^)\\]]*[)\\]]");

   private static volatile State state = State.NONE;
   private static volatile List<Line> lines = List.of();
   private static volatile String forKey = "";
   private static long retryAt;

   private Lyrics() {
   }

   public static State state() {
      return state;
   }

   public static List<Line> lines() {
      return lines;
   }

   /** Called every tick with the current track; starts a lookup when the song changes. */
   static void tick(NowPlaying.Track t, boolean wanted) {
      if (!wanted || t == null) {
         return;
      }
      String key = t.key();
      boolean retry = state == State.FAILED && System.currentTimeMillis() >= retryAt;
      if (key.equals(forKey) && !retry) {
         return;
      }
      // Durations arrive a moment after the title for some apps; wait for one so the match is exact.
      if (!key.equals(forKey) && t.duration() <= 0L && System.currentTimeMillis() - t.baseAt() < 2000L) {
         return;
      }
      forKey = key;
      state = State.LOADING;
      lines = List.of();
      Thread th = new Thread(() -> fetch(t, key), "Vibe Lyrics");
      th.setDaemon(true);
      th.start();
   }

   private static String enc(String s) {
      return URLEncoder.encode(s, StandardCharsets.UTF_8);
   }

   private static String cleanTitle(String title) {
      return JUNK.matcher(title).replaceAll("").trim();
   }

   private static String cleanArtist(String artist) {
      return artist.replaceAll("(?i)\\s*-\\s*topic$", "").replaceAll("(?i)VEVO$", "").trim();
   }

   private static void fetch(NowPlaying.Track t, String key) {
      try {
         String title = cleanTitle(t.title());
         String artist = cleanArtist(t.artist());
         JsonObject hit = lookup(title, artist, t.album(), t.duration());
         // Video-style "Artist - Song" titles, where the "artist" is just the channel.
         int dash = title.indexOf(" - ");
         if (hit == null && dash > 0) {
            hit = lookup(title.substring(dash + 3).trim(), title.substring(0, dash).trim(), "", t.duration());
         }
         if (!key.equals(forKey)) {
            return;
         }
         if (hit == null) {
            state = State.NOT_FOUND;
            return;
         }
         if (hit.has("instrumental") && !hit.get("instrumental").isJsonNull() && hit.get("instrumental").getAsBoolean()) {
            state = State.INSTRUMENTAL;
            return;
         }
         String synced = str(hit, "syncedLyrics");
         String plain = str(hit, "plainLyrics");
         if (!synced.isEmpty()) {
            List<Line> parsed = parseLrc(synced);
            lines = parsed;
            state = parsed.isEmpty() ? State.NOT_FOUND : State.SYNCED;
         } else if (!plain.isEmpty()) {
            List<Line> out = new ArrayList<>();
            for (String l : plain.split("\\r?\\n")) {
               out.add(new Line(-1L, l.trim()));
            }
            lines = out;
            state = State.PLAIN;
         } else {
            state = State.NOT_FOUND;
         }
      } catch (Exception e) {
         if (key.equals(forKey)) {
            state = State.FAILED;
            retryAt = System.currentTimeMillis() + 30000L;
         }
      }
   }

   /** Exact match first (title + artist + album + length), then a search. */
   private static JsonObject lookup(String title, String artist, String album, long duration) throws Exception {
      if (title.isEmpty()) {
         return null;
      }
      if (!artist.isEmpty()) {
         StringBuilder q = new StringBuilder("https://lrclib.net/api/get?track_name=").append(enc(title)).append("&artist_name=").append(enc(artist));
         if (!album.isEmpty()) {
            q.append("&album_name=").append(enc(album));
         }
         if (duration > 0L) {
            q.append("&duration=").append(Math.round(duration / 1000.0));
         }
         JsonElement e = get(q.toString());
         if (e != null && e.isJsonObject() && e.getAsJsonObject().has("id")) {
            return e.getAsJsonObject();
         }
      }
      JsonElement e = get("https://lrclib.net/api/search?track_name=" + enc(title) + (artist.isEmpty() ? "" : "&artist_name=" + enc(artist)));
      return e != null && e.isJsonArray() ? best(e.getAsJsonArray(), duration) : null;
   }

   /** Prefers synced lyrics; skips results whose length is more than 10s off (probably a different version). */
   private static JsonObject best(JsonArray arr, long duration) {
      JsonObject best = null;
      double bestScore = Double.MAX_VALUE;
      for (JsonElement e : arr) {
         if (!e.isJsonObject()) {
            continue;
         }
         JsonObject o = e.getAsJsonObject();
         double diff = 0.0;
         if (duration > 0L && o.has("duration") && !o.get("duration").isJsonNull()) {
            diff = Math.abs(o.get("duration").getAsDouble() - duration / 1000.0);
            if (diff > 10.0) {
               continue;
            }
         }
         double score = diff + (str(o, "syncedLyrics").isEmpty() ? 100.0 : 0.0);
         if (score < bestScore) {
            bestScore = score;
            best = o;
         }
      }
      return best;
   }

   private static String str(JsonObject o, String k) {
      return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
   }

   private static JsonElement get(String url) throws Exception {
      HttpRequest req = HttpRequest.newBuilder(URI.create(url))
         .timeout(Duration.ofSeconds(10))
         .header("User-Agent", "VibeAddons/" + VibeAddons.version())
         .GET().build();
      HttpResponse<String> r = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      if (r.statusCode() == 404) {
         return null;
      }
      if (r.statusCode() != 200) {
         throw new Exception("HTTP " + r.statusCode());
      }
      return JsonParser.parseString(r.body());
   }

   static List<Line> parseLrc(String lrc) {
      List<Line> out = new ArrayList<>();
      for (String raw : lrc.split("\\r?\\n")) {
         Matcher m = STAMP.matcher(raw);
         List<Long> times = new ArrayList<>();
         int end = 0;
         while (m.find() && m.start() == end) {
            double sec = Double.parseDouble(m.group(2).replace(':', '.'));
            times.add(Long.parseLong(m.group(1)) * 60000L + Math.round(sec * 1000.0));
            end = m.end();
         }
         String text = raw.substring(end).trim();
         for (long time : times) {
            out.add(new Line(time, text));
         }
      }
      out.sort(Comparator.comparingLong(Line::time));
      return out;
   }

   /** Index of the line being sung at {@code pos} ms, or -1 before the first one. */
   public static int current(List<Line> ls, long pos) {
      int lo = 0;
      int hi = ls.size() - 1;
      int found = -1;
      while (lo <= hi) {
         int mid = (lo + hi) >>> 1;
         if (ls.get(mid).time() <= pos) {
            found = mid;
            lo = mid + 1;
         } else {
            hi = mid - 1;
         }
      }
      return found;
   }
}
