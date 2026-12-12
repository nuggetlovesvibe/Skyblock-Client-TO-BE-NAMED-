package com.vibeaddons.features.galaxyhand;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vibeaddons.core.License;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shares whether your Galaxy is on (held items / whole body) so other Vibe Addons users see it. */
public final class GalaxySync {
   public static final int HAND = 1;
   public static final int BODY = 2;
   private static final Logger LOG = LoggerFactory.getLogger("vibeaddons");
   private static final String API = "https://api.vibeaddons.workers.dev/v1/galaxy";
   private static final long REFRESH_MS = 60000L;
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

   private static volatile Map<UUID, Integer> synced = Map.of();
   private static volatile boolean fetching;
   private static long nextFetch;
   /** Upload once per session, then on every change. */
   private static boolean pending = true;
   private static Integer lastSent;
   public static volatile String syncStatus = "";

   private GalaxySync() {
   }

   public static void init() {
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         if (mc.player == null || !License.allowed()) {
            return;
         }
         long now = System.currentTimeMillis();
         if (now >= nextFetch && GalaxySettings.get().showOthers) {
            nextFetch = now + REFRESH_MS;
            fetchAll();
         }
         if (pending) {
            pending = false;
            upload();
         }
      });
   }

   public static void share() {
      pending = true;
   }

   /** Your mode as others should see it. */
   private static int own() {
      if (!GalaxyHandFeature.INSTANCE.isEnabled()) {
         return 0;
      }
      return HAND | (GalaxySettings.get().wholeBody ? BODY : 0);
   }

   /** Mode bits for another player (0 if none or hidden). */
   public static int modeOf(int entityId) {
      Minecraft mc = Minecraft.getInstance();
      if (synced.isEmpty() || mc.level == null || mc.player == null || entityId == mc.player.getId()
         || !GalaxySettings.get().showOthers || !License.allowed()) {
         return 0;
      }
      Entity e = mc.level.getEntity(entityId);
      Integer m = e == null ? null : synced.get(e.getUUID());
      return m == null ? 0 : m;
   }

   /** True when someone else's galaxy may be drawn, so the shader data must stay updated. */
   public static boolean anyOthers() {
      return !synced.isEmpty() && GalaxySettings.get().showOthers;
   }

   private static void fetchAll() {
      if (fetching) {
         return;
      }
      fetching = true;
      HttpRequest req = HttpRequest.newBuilder(URI.create(API)).timeout(Duration.ofSeconds(10)).GET().build();
      HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).whenComplete((res, err) -> {
         fetching = false;
         if (err != null || res.statusCode() != 200) {
            LOG.warn("Galaxy sync: fetch failed ({})", err != null ? err.toString() : res.statusCode());
            return;
         }
         try {
            Map<UUID, Integer> map = new HashMap<>();
            JsonObject all = JsonParser.parseString(res.body()).getAsJsonObject().getAsJsonObject("galaxy");
            if (all != null) {
               for (Map.Entry<String, JsonElement> e : all.entrySet()) {
                  try {
                     int m = e.getValue().getAsInt() & 3;
                     if (m != 0) {
                        map.put(UUID.fromString(e.getKey()), m);
                     }
                  } catch (Exception ignored) {
                  }
               }
            }
            synced = map;
         } catch (Exception e) {
            LOG.warn("Galaxy sync: bad response", e);
         }
      });
   }

   private static void upload() {
      Minecraft mc = Minecraft.getInstance();
      String key = License.key();
      if (mc.player == null || key.isEmpty()) {
         syncStatus = "Not synced (no license key)";
         return;
      }
      int mode = own();
      if (lastSent != null && lastSent == mode) {
         return;
      }
      syncStatus = "Syncing...";
      JsonObject body = new JsonObject();
      body.addProperty("key", key);
      body.addProperty("uuid", mc.player.getUUID().toString());
      body.addProperty("mode", mode);
      HttpRequest req = HttpRequest.newBuilder(URI.create(API)).timeout(Duration.ofSeconds(10))
         .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
      HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).whenComplete((res, err) -> {
         if (err != null) {
            syncStatus = "Sync failed (offline)";
            return;
         }
         String error = "";
         try {
            JsonObject o = JsonParser.parseString(res.body()).getAsJsonObject();
            if (o.has("error")) {
               error = o.get("error").getAsString().replace('_', ' ');
            }
         } catch (Exception e) {
            error = "HTTP " + res.statusCode();
         }
         if (res.statusCode() == 200 && error.isEmpty()) {
            lastSent = mode;
            syncStatus = mode == 0 ? "Off for everyone" : "Synced, others see it within a minute";
         } else {
            syncStatus = "Sync failed: " + error;
         }
      });
   }
}
